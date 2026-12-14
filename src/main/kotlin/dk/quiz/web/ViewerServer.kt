package dk.quiz.web

import dk.quiz.engine.QuizEngine
import dk.quiz.model.ErrorResponse
import dk.quiz.model.ImageCreditDto
import dk.quiz.questions.ImageCredits
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.sse.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

/**
 * Read-only viewer / screen-share server (default port 8060).
 * Exposes live quiz state, question assets, and credits without any participant interactions.
 */
fun Application.configureViewerServer(engine: QuizEngine) {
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
        staticResources("/static", "static/viewer")

        get("/") {
            val html = call.application.environment.classLoader
                .getResourceAsStream("static/viewer/index.html")
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@get call.respond(HttpStatusCode.NotFound, "Viewer UI not found")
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

        get("/api/state") {
            call.respond(engine.participantState(nickname = null))
        }

        sse("/api/events") {
            coroutineScope {
                val keepAlive = launch {
                    while (isActive) {
                        delay(15_000L)
                        send(ServerSentEvent(comments = "keepalive"))
                    }
                }
                try {
                    engine.version.collect {
                        val snapshot = engine.participantState(nickname = null)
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
