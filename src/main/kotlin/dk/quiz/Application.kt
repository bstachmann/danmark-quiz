package dk.quiz

import dk.quiz.engine.QuizEngine
import dk.quiz.questions.QuizRegistry
import dk.quiz.web.configureAdminServer
import dk.quiz.web.configureParticipantServer
import dk.quiz.web.configureViewerServer
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("dk.quiz.Application")

fun main() {
    val participantPort = System.getenv("PARTICIPANT_PORT")?.toIntOrNull() ?: 8080
    val viewerPort = System.getenv("VIEWER_PORT")?.toIntOrNull() ?: 8060
    val adminPort = System.getenv("ADMIN_PORT")?.toIntOrNull() ?: 8040

    val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val engine = QuizEngine(
        questions = QuizRegistry.allQuestions,
        scope = engineScope,
    )

    val adminServer = embeddedServer(Netty, port = adminPort, host = "0.0.0.0") {
        configureAdminServer(engine)
    }
    val viewerServer = embeddedServer(Netty, port = viewerPort, host = "0.0.0.0") {
        configureViewerServer(engine)
    }
    val participantServer = embeddedServer(Netty, port = participantPort, host = "0.0.0.0") {
        configureParticipantServer(engine)
    }

    Runtime.getRuntime().addShutdownHook(
        Thread {
            logger.info("Shutting down Danmark Quiz servers...")
            adminServer.stop(1000, 2000)
            viewerServer.stop(1000, 2000)
            participantServer.stop(1000, 2000)
            engineScope.cancel()
        },
    )

    logger.info("Starting Danmark Quiz Admin UI on http://localhost:$adminPort")
    adminServer.start(wait = false)

    logger.info("Starting Danmark Quiz Viewer UI on http://localhost:$viewerPort")
    viewerServer.start(wait = false)

    logger.info("Starting Danmark Quiz Participant UI on http://localhost:$participantPort")
    participantServer.start(wait = true)
}
