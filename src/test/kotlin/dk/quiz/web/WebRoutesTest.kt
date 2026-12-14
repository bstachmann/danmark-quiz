package dk.quiz.web

import dk.quiz.engine.QuizEngine
import dk.quiz.model.*
import dk.quiz.questions.QuizRegistry
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebRoutesTest {

    @Test
    fun `participant join sets cookie and supports Danish characters`() = testApplication {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val engine = QuizEngine(QuizRegistry.allQuestions, scope)
        application { configureParticipantServer(engine) }

        val client = createClient {
            install(ContentNegotiation) { json(quizJson) }
        }

        try {
            // Serve HTML UI and static assets
            val htmlRes = client.get("/")
            assertEquals(HttpStatusCode.OK, htmlRes.status)
            val htmlBody = htmlRes.bodyAsText()
            assertTrue(htmlBody.contains("Danmark Quiz"))
            assertTrue(htmlBody.contains("""href="/credits""""))

            // Serve image credits HTML page and JSON API
            val creditsHtmlRes = client.get("/credits")
            assertEquals(HttpStatusCode.OK, creditsHtmlRes.status)
            assertTrue(creditsHtmlRes.bodyAsText().contains("Image Credits"))

            val creditsApiRes = client.get("/api/credits")
            assertEquals(HttpStatusCode.OK, creditsApiRes.status)
            val credits = creditsApiRes.body<List<ImageCreditDto>>()
            assertTrue(credits.size >= 20, "Expected credits for all quiz images")
            assertTrue(credits.any { it.questionId == "hotdog" && it.fileName == "danish_hotdog.jpg" })

            val cssRes = client.get("/shared/styles.css")
            assertEquals(HttpStatusCode.OK, cssRes.status)
            assertTrue(cssRes.bodyAsText().contains("--primary"))

            val jsRes = client.get("/static/app.js")
            assertEquals(HttpStatusCode.OK, jsRes.status)
            assertTrue(jsRes.bodyAsText().contains("/api/events"))

            // Serve per-question image assets and reject traversal
            val jpgRes = client.get("/api/questions/capital/assets/copenhagen.jpg")
            assertEquals(HttpStatusCode.OK, jpgRes.status)
            assertEquals(ContentType.Image.JPEG, jpgRes.contentType()?.withoutParameters())

            val svgRes = client.get("/api/questions/flag/assets/dannebrog.svg")
            assertEquals(HttpStatusCode.OK, svgRes.status)
            assertEquals(ContentType.Image.SVG, svgRes.contentType()?.withoutParameters())

            val traversalRes = client.get("/api/questions/capital/assets/../flag/dannebrog.svg")
            assertEquals(HttpStatusCode.NotFound, traversalRes.status)

            // Initially no nickname cookie
            val meBefore = client.get("/api/me").body<MeResponse>()
            assertNull(meBefore.nickname)

            // Cannot submit answer without cookie
            val unauth = client.post("/api/answer") {
                contentType(ContentType.Application.Json)
                setBody(SubmitAnswerRequest(optionIndex = 0))
            }
            assertEquals(HttpStatusCode.Unauthorized, unauth.status)

            // Join with Danish nickname
            val joinRes = client.post("/api/join") {
                contentType(ContentType.Application.Json)
                setBody(JoinRequest(nickname = "Søren Østergård"))
            }
            assertEquals(HttpStatusCode.OK, joinRes.status)
            val joinBody = joinRes.body<JoinResponse>()
            assertEquals("Søren Østergård", joinBody.nickname)

            val setCookie = joinRes.headers[HttpHeaders.SetCookie]
            assertNotNull(setCookie)
            assertTrue(setCookie.contains("$NICKNAME_COOKIE="))

            // Extract cookie pair and call /api/me
            val cookiePair = setCookie.substringBefore(";")
            val meAfter = client.get("/api/me") {
                header(HttpHeaders.Cookie, cookiePair)
            }.body<MeResponse>()
            assertEquals("Søren Østergård", meAfter.nickname)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `admin routes control question selection, start, and cancel`() = testApplication {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val engine = QuizEngine(QuizRegistry.allQuestions, scope)
        application { configureAdminServer(engine) }

        val client = createClient {
            install(ContentNegotiation) { json(quizJson) }
        }

        try {
            val htmlRes = client.get("/")
            assertEquals(HttpStatusCode.OK, htmlRes.status)
            assertTrue(htmlRes.bodyAsText().contains("Admin"))

            val cssRes = client.get("/shared/styles.css")
            assertEquals(HttpStatusCode.OK, cssRes.status)
            val jsRes = client.get("/static/app.js")
            assertEquals(HttpStatusCode.OK, jsRes.status)
            val adminJs = jsRes.bodyAsText()
            assertTrue(adminJs.contains("/api/admin/events"))
            assertTrue(adminJs.contains("/api/admin/show"))

            // Select Q3
            val q3Id = QuizRegistry.allQuestions[2].id
            val selectRes = client.post("/api/admin/select") {
                contentType(ContentType.Application.Json)
                setBody(SelectQuestionRequest(questionId = q3Id))
            }
            assertEquals(HttpStatusCode.OK, selectRes.status)
            val selectedState = selectRes.body<AdminStateDto>()
            assertEquals(q3Id, selectedState.selectedQuestionId)
            assertFalse(selectedState.isRunning)
            assertFalse(selectedState.showingQuestion)

            // Show Q3 prompt (before starting)
            val showRes = client.post("/api/admin/show")
            assertEquals(HttpStatusCode.OK, showRes.status)
            val shownState = showRes.body<AdminStateDto>()
            assertTrue(shownState.showingQuestion)
            assertFalse(shownState.isRunning)
            assertEquals(q3Id, shownState.selectedQuestionId)

            // Start Q3
            val startRes = client.post("/api/admin/start")
            assertEquals(HttpStatusCode.OK, startRes.status)
            val runningState = startRes.body<AdminStateDto>()
            assertTrue(runningState.isRunning)
            assertFalse(runningState.showingQuestion)

            // Showing while running returns 409 Conflict
            assertEquals(HttpStatusCode.Conflict, client.post("/api/admin/show").status)

            // Switching while running returns 409 Conflict
            val blockedSelect = client.post("/api/admin/select") {
                contentType(ContentType.Application.Json)
                setBody(SelectQuestionRequest(questionId = QuizRegistry.allQuestions[0].id))
            }
            assertEquals(HttpStatusCode.Conflict, blockedSelect.status)

            // Cancel running question
            val cancelRes = client.post("/api/admin/cancel")
            assertEquals(HttpStatusCode.OK, cancelRes.status)
            val afterCancel = cancelRes.body<AdminStateDto>()
            assertFalse(afterCancel.isRunning)
            assertEquals(q3Id, afterCancel.selectedQuestionId)

            // Complete Q3 -> shows explanation until POST /api/admin/show advances to Q4 and reveals prompt
            val runId = engine.startCurrentQuestion()
            assertTrue(engine.finishRun(runId))
            val completedState = client.get("/api/admin/state").body<AdminStateDto>()
            assertTrue(completedState.showingExplanation)
            assertFalse(completedState.showingQuestion)
            assertEquals(q3Id, completedState.selectedQuestionId)

            val showNextRes = client.post("/api/admin/show")
            assertEquals(HttpStatusCode.OK, showNextRes.status)
            val showNextState = showNextRes.body<AdminStateDto>()
            assertFalse(showNextState.showingExplanation)
            assertTrue(showNextState.showingQuestion)
            assertEquals(QuizRegistry.allQuestions[3].id, showNextState.selectedQuestionId)

            // POST /api/admin/next remains available (e.g. for dismissing final question explanation)
            val nextRes = client.post("/api/admin/next")
            assertEquals(HttpStatusCode.OK, nextRes.status)
            val nextState = nextRes.body<AdminStateDto>()
            assertFalse(nextState.showingExplanation)
            assertFalse(nextState.showingQuestion)
            assertEquals(QuizRegistry.allQuestions[4].id, nextState.selectedQuestionId)

            // Update question duration slider
            val durationRes = client.post("/api/admin/duration") {
                contentType(ContentType.Application.Json)
                setBody(SetDurationRequest(durationSeconds = 45))
            }
            assertEquals(HttpStatusCode.OK, durationRes.status)
            assertEquals(45, durationRes.body<AdminStateDto>().questionDurationSeconds)

            // Reset quiz keeps active participants
            engine.registerParticipant("Emil")
            val resetRes = client.post("/api/admin/reset")
            assertEquals(HttpStatusCode.OK, resetRes.status)
            val afterReset = resetRes.body<AdminStateDto>()
            assertEquals(QuizRegistry.allQuestions[0].id, afterReset.selectedQuestionId)
            assertEquals(listOf("Emil"), afterReset.participants.map { it.nickname })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `viewer routes expose read-only state without interactive endpoints`() = testApplication {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val engine = QuizEngine(QuizRegistry.allQuestions.take(1), scope)
        application { configureViewerServer(engine) }

        val client = createClient {
            install(ContentNegotiation) { json(quizJson) }
        }

        try {
            // Serve read-only HTML UI, static assets, credits, and question images
            val htmlRes = client.get("/")
            assertEquals(HttpStatusCode.OK, htmlRes.status)
            val htmlBody = htmlRes.bodyAsText()
            assertTrue(htmlBody.contains("Live View"))
            assertFalse(htmlBody.contains("join-form"))

            val jsRes = client.get("/static/app.js")
            assertEquals(HttpStatusCode.OK, jsRes.status)
            assertTrue(jsRes.bodyAsText().contains("option-readonly"))

            assertEquals(HttpStatusCode.OK, client.get("/shared/styles.css").status)
            assertEquals(HttpStatusCode.OK, client.get("/credits").status)
            assertEquals(HttpStatusCode.OK, client.get("/api/credits").status)
            assertEquals(
                HttpStatusCode.OK,
                client.get("/api/questions/${QuizRegistry.allQuestions[0].id}/assets/copenhagen.jpg").status,
            )

            // Interactive endpoints must not exist on viewer server
            assertEquals(HttpStatusCode.NotFound, client.post("/api/join").status)
            assertEquals(HttpStatusCode.NotFound, client.post("/api/answer").status)

            // Idle state before start
            engine.registerParticipant("Freja")
            val idleState = client.get("/api/state").body<ParticipantStateDto>()
            assertNull(idleState.nickname)
            assertNull(idleState.lastQuestionResult)
            assertFalse(idleState.isRunning)
            assertFalse(idleState.showingQuestion)
            assertFalse(idleState.allQuestionsCompleted)
            assertEquals(1, idleState.ranking.size)

            // Showing-question state exposes prompt without options
            engine.showQuestion()
            val promptOnlyState = client.get("/api/state").body<ParticipantStateDto>()
            assertFalse(promptOnlyState.isRunning)
            assertTrue(promptOnlyState.showingQuestion)
            assertNotNull(promptOnlyState.activeQuestion)
            assertTrue(promptOnlyState.activeQuestion.promptHtml.isNotBlank())
            assertTrue(promptOnlyState.activeQuestion.options.isEmpty())

            // Running state exposes question & options without selection or personal result
            val runId = engine.startCurrentQuestion()
            val runningState = client.get("/api/state").body<ParticipantStateDto>()
            assertTrue(runningState.isRunning)
            assertFalse(runningState.showingQuestion)
            assertNotNull(runningState.activeQuestion)
            assertNull(runningState.activeQuestion.selectedOptionIndex)
            assertTrue(runningState.activeQuestion.options.isNotEmpty())

            // After last question finishes: shows explanation + final ranking, then final-only after nextQuestion()
            assertTrue(engine.finishRun(runId))
            val finishedExplain = client.get("/api/state").body<ParticipantStateDto>()
            assertFalse(finishedExplain.isRunning)
            assertTrue(finishedExplain.allQuestionsCompleted)
            assertTrue(finishedExplain.showingExplanation)
            assertEquals("Final Results", finishedExplain.rankingTitle)
            assertNotNull(finishedExplain.lastQuestionExplanation)
            assertNull(finishedExplain.lastQuestionResult)

            engine.nextQuestion()
            val finalOnly = client.get("/api/state").body<ParticipantStateDto>()
            assertTrue(finalOnly.allQuestionsCompleted)
            assertFalse(finalOnly.showingExplanation)
        } finally {
            scope.cancel()
        }
    }
}
