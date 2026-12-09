package dk.quiz.web

import dk.quiz.engine.QuizEngine
import dk.quiz.model.*
import dk.quiz.questions.ImageCredits
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.sse.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

const val NICKNAME_COOKIE = "quiz_nickname"

internal val quizJson = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun Application.configureParticipantServer(engine: QuizEngine) {
    install(CallLogging)
    install(ContentNegotiation) {
        json(quizJson)
    }
    install(SSE)
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Invalid request"))
        }
        exception<IllegalStateException> { call, cause ->
            call.respond(HttpStatusCode.Conflict, ErrorResponse(cause.message ?: "Invalid state"))
        }
    }

    routing {
        staticResources("/shared", "static/shared")
        staticResources("/static", "static/participant")

        get("/") {
            val html = call.application.environment.classLoader
                .getResourceAsStream("static/participant/index.html")
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@get call.respond(HttpStatusCode.NotFound, "Participant UI not found")
            call.respondText(html, ContentType.Text.Html.withCharset(Charsets.UTF_8))
        }

        get("/credits") {
            val html = call.application.environment.classLoader
                .getResourceAsStream("static/participant/credits.html")
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@get call.respond(HttpStatusCode.NotFound, "Credits page not found")
            call.respondText(html, ContentType.Text.Html.withCharset(Charsets.UTF_8))
        }

        get("/api/credits") {
            val titleById = engine.questions.associate { it.id to it.title }
            val dtos = ImageCredits.all.map { credit ->
                ImageCreditDto(
                    questionId = credit.questionId,
                    questionTitle = titleById[credit.questionId] ?: credit.questionId,
                    fileName = credit.fileName,
                    imageUrl = MarkdownRenderer.resolveAssetUrl(credit.questionId, credit.fileName),
                    title = credit.title,
                    author = credit.author,
                    license = credit.license,
                    licenseUrl = credit.licenseUrl,
                    sourceName = credit.sourceName,
                    sourceUrl = credit.sourceUrl,
                )
            }
            call.respond(dtos)
        }

        get("/api/questions/{questionId}/assets/{path...}") {
            val questionId = call.parameters["questionId"]
                ?: return@get call.respond(HttpStatusCode.BadRequest)
            val path = call.parameters.getAll("path")?.joinToString("/") ?: ""
            val question = engine.findQuestion(questionId)
                ?: return@get call.respond(HttpStatusCode.NotFound)
            val (bytes, contentType) = MarkdownRenderer.loadQuestionAsset(
                question = question,
                relativePath = path,
                classLoader = call.application.environment.classLoader,
            ) ?: return@get call.respond(HttpStatusCode.NotFound)
            call.response.header(HttpHeaders.CacheControl, "public, max-age=3600")
            call.respondBytes(bytes, contentType)
        }

        get("/api/me") {
            val nickname = call.resolveRegisteredNickname(engine)
            call.respond(MeResponse(nickname = nickname))
        }

        post("/api/join") {
            val request = call.receive<JoinRequest>()
            val nickname = engine.registerParticipant(request.nickname)
            call.response.cookies.append(
                Cookie(
                    name = NICKNAME_COOKIE,
                    value = nickname,
                    encoding = CookieEncoding.URI_ENCODING,
                    maxAge = 60 * 60 * 24 * 30,
                    path = "/",
                    httpOnly = false,
                    extensions = mapOf("SameSite" to "Lax"),
                ),
            )
            call.respond(JoinResponse(nickname = nickname))
        }

        get("/api/state") {
            val nickname = call.resolveRegisteredNickname(engine)
            call.respond(engine.participantState(nickname))
        }

        post("/api/answer") {
            val nickname = call.resolveRegisteredNickname(engine)
                ?: return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse("Please choose a nickname before answering"),
                )
            val request = call.receive<SubmitAnswerRequest>()
            val answer = when (request.type) {
                MultipleChoiceQuestion.TYPE -> {
                    val idx = request.optionIndex
                        ?: throw IllegalArgumentException("optionIndex is required for multiple choice answers")
                    Answer.MultipleChoice(optionIndex = idx)
                }
                else -> throw IllegalArgumentException("Unsupported answer type: ${request.type}")
            }
            engine.submitAnswer(nickname, answer)
            call.respond(engine.participantState(nickname))
        }

        sse("/api/events") {
            val nickname = call.resolveRegisteredNickname(engine)
            coroutineScope {
                val keepAlive = launch {
                    while (isActive) {
                        delay(15_000L)
                        send(ServerSentEvent(comments = "keepalive"))
                    }
                }
                try {
                    engine.version.collect {
                        val snapshot = engine.participantState(nickname)
                        send(
                            ServerSentEvent(
                                data = quizJson.encodeToString(snapshot),
                                event = "state",
                            ),
                        )
                    }
                } finally {
                    keepAlive.cancel()
                }
            }
        }
    }
}

private fun ApplicationCall.resolveRegisteredNickname(engine: QuizEngine): String? {
    val raw = request.cookies[NICKNAME_COOKIE, CookieEncoding.URI_ENCODING] ?: return null
    return runCatching { engine.registerParticipant(raw) }.getOrNull()
}
