package dk.quiz.web

import dk.quiz.engine.QuizEngine
import dk.quiz.model.ErrorResponse
import dk.quiz.model.SelectQuestionRequest
import dk.quiz.model.SetDurationRequest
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

fun Application.configureAdminServer(engine: QuizEngine) {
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
        staticResources("/static", "static/admin")

        get("/") {
            val html = call.application.environment.classLoader
                .getResourceAsStream("static/admin/index.html")
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@get call.respond(HttpStatusCode.NotFound, "Admin UI not found")
            call.respondText(html, ContentType.Text.Html.withCharset(Charsets.UTF_8))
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

        get("/api/admin/state") {
            call.respond(engine.adminState())
        }

        post("/api/admin/select") {
            val request = call.receive<SelectQuestionRequest>()
            engine.selectQuestion(request.questionId)
            call.respond(engine.adminState())
        }

        post("/api/admin/duration") {
            val request = call.receive<SetDurationRequest>()
            engine.setQuestionDurationSeconds(request.durationSeconds)
            call.respond(engine.adminState())
        }

        post("/api/admin/show") {
            engine.showQuestion()
            call.respond(engine.adminState())
        }

        post("/api/admin/start") {
            engine.startCurrentQuestion()
            call.respond(engine.adminState())
        }

        post("/api/admin/cancel") {
            engine.cancelCurrentQuestion()
            call.respond(engine.adminState())
        }

        post("/api/admin/next") {
            engine.nextQuestion()
            call.respond(engine.adminState())
        }

        post("/api/admin/reset") {
            engine.resetQuiz()
            call.respond(engine.adminState())
        }

        sse("/api/admin/events") {
            coroutineScope {
                val keepAlive = launch {
                    while (isActive) {
                        delay(15_000L)
                        send(ServerSentEvent(comments = "keepalive"))
                    }
                }
                try {
                    engine.version.collect {
                        val snapshot = engine.adminState()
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
