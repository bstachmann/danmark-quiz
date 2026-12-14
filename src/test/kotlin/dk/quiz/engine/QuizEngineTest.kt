package dk.quiz.engine

import dk.quiz.model.Answer
import dk.quiz.model.MultipleChoiceQuestion
import dk.quiz.questions.QuizRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuizEngineTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    private fun correctIndexOf(questionIndex: Int): Int {
        val q = QuizRegistry.allQuestions[questionIndex] as MultipleChoiceQuestion
        return q.options.indexOfFirst { it.isCorrect }
    }

    private fun wrongIndexOf(questionIndex: Int): Int {
        val q = QuizRegistry.allQuestions[questionIndex] as MultipleChoiceQuestion
        return q.options.indexOfFirst { !it.isCorrect }
    }

    @Test
    fun `scoring awards percentage of remaining time as integer and zero for wrong or missing`() {
        var now = 1_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }

        engine.registerParticipant("Alice")
        engine.registerParticipant("Bob")
        engine.registerParticipant("Charlie")
        engine.registerParticipant("Dora")

        val runId = engine.startCurrentQuestion()
        val correct = correctIndexOf(0)
        val wrong = wrongIndexOf(0)

        // Alice answers immediately at t=0s -> 100% remaining -> 100 pts
        engine.submitAnswer("Alice", Answer.MultipleChoice(correct))

        // Bob answers at t=15s -> 50% remaining -> 50 pts
        now += 15_000L
        engine.submitAnswer("Bob", Answer.MultipleChoice(correct))

        // Charlie answers wrong at t=15s -> 0 pts
        engine.submitAnswer("Charlie", Answer.MultipleChoice(wrong))

        // Dora does not answer -> 0 pts

        now += 15_000L
        assertTrue(engine.finishRun(runId))

        val admin = engine.adminState()
        assertFalse(admin.isRunning)
        // Stays on completed question showing explanation until Next is clicked
        assertTrue(admin.showingExplanation)
        assertTrue(admin.hasNextQuestion)
        assertEquals(QuizRegistry.allQuestions[0].id, admin.selectedQuestionId)

        // Clicking Next advances to question 2 and exits explanation mode
        engine.nextQuestion()
        val afterNext = engine.adminState()
        assertFalse(afterNext.showingExplanation)
        assertEquals(QuizRegistry.allQuestions[1].id, afterNext.selectedQuestionId)

        val scoresByName = admin.participants.associate { it.nickname to it.totalScore }
        assertEquals(100, scoresByName["Alice"])
        assertEquals(50, scoresByName["Bob"])
        assertEquals(0, scoresByName["Charlie"])
        assertEquals(0, scoresByName["Dora"])
    }

    @Test
    fun `switching answer records later timestamp`() {
        var now = 5_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }

        engine.registerParticipant("Mads")
        engine.registerParticipant("Freja")

        val runId = engine.startCurrentQuestion()
        val correct = correctIndexOf(0)
        val wrong = wrongIndexOf(0)

        // Mads picks correct at t=3s (90% remaining), then switches to wrong at t=6s, then back to correct at t=21s (30% remaining)
        now += 3_000L
        engine.submitAnswer("Mads", Answer.MultipleChoice(correct))
        // Clicking the same option again at t=6s does not penalize Freja
        engine.submitAnswer("Freja", Answer.MultipleChoice(correct))

        now += 3_000L // t=6s
        engine.submitAnswer("Mads", Answer.MultipleChoice(wrong))
        engine.submitAnswer("Freja", Answer.MultipleChoice(correct)) // same choice, keeps t=3s -> 90 pts

        now += 15_000L // t=21s (9s remaining = 30%)
        engine.submitAnswer("Mads", Answer.MultipleChoice(correct))

        now += 9_000L
        engine.finishRun(runId)

        val scoresByName = engine.adminState().participants.associate { it.nickname to it.totalScore }
        assertEquals(30, scoresByName["Mads"])
        assertEquals(90, scoresByName["Freja"])
    }

    @Test
    fun `re-running a question overwrites previous results and cancelling preserves them`() {
        var now = 10_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }

        engine.registerParticipant("Anna")
        engine.registerParticipant("Mikkel")

        // First run of Q1
        val run1 = engine.startCurrentQuestion()
        now += 6_000L // 24s left -> 80 pts
        engine.submitAnswer("Anna", Answer.MultipleChoice(correctIndexOf(0)))
        now += 9_000L // 15s left -> 50 pts
        engine.submitAnswer("Mikkel", Answer.MultipleChoice(correctIndexOf(0)))
        now += 15_000L
        engine.finishRun(run1)

        assertEquals(1, engine.adminState().completedCount)
        assertEquals(80, engine.adminState().participants.first { it.nickname == "Anna" }.totalScore)
        assertEquals(50, engine.adminState().participants.first { it.nickname == "Mikkel" }.totalScore)

        // Select Q1 again and cancel mid-run -> previous results must stay intact
        engine.selectQuestion(QuizRegistry.allQuestions[0].id)
        engine.startCurrentQuestion()
        assertFailsWith<IllegalStateException> {
            engine.selectQuestion(QuizRegistry.allQuestions[2].id)
        }
        assertTrue(engine.cancelCurrentQuestion())
        assertEquals(80, engine.adminState().participants.first { it.nickname == "Anna" }.totalScore)
        assertEquals(50, engine.adminState().participants.first { it.nickname == "Mikkel" }.totalScore)

        // Run Q1 a second time to completion -> overwrites Q1 scores!
        val run2 = engine.startCurrentQuestion()
        now += 3_000L // 27s left -> 90 pts
        engine.submitAnswer("Mikkel", Answer.MultipleChoice(correctIndexOf(0)))
        // Anna does not answer in run 2 -> overwritten to 0
        now += 27_000L
        engine.finishRun(run2)

        val admin = engine.adminState()
        assertEquals(1, admin.completedCount) // still 1 unique question run
        assertEquals(listOf("Mikkel", "Anna"), admin.participants.map { it.nickname })
        assertEquals(90, admin.participants[0].totalScore)
        assertEquals(0, admin.participants[1].totalScore)
        assertEquals(listOf(90, 0), admin.scoreRows[0].scores)
        assertEquals(listOf(null, null), admin.scoreRows[1].scores)
    }

    @Test
    fun `participant columns are sorted by sum descending then name ascending`() {
        var now = 20_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }

        engine.registerParticipant("Zoe")
        engine.registerParticipant("anders")
        engine.registerParticipant("Bente")
        engine.registerParticipant("Clara")

        val runId = engine.startCurrentQuestion()
        now += 15_000L // 50 pts
        engine.submitAnswer("Zoe", Answer.MultipleChoice(correctIndexOf(0)))
        engine.submitAnswer("Bente", Answer.MultipleChoice(correctIndexOf(0)))
        now += 15_000L
        engine.finishRun(runId)

        val names = engine.adminState().participants.map { it.nickname }
        // Bente (50), Zoe (50), anders (0), Clara (0)
        assertEquals(listOf("Bente", "Zoe", "anders", "Clara"), names)
    }

    @Test
    fun `ranking title shows progress until all questions are run then shows Final Results`() {
        var now = 30_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }
        engine.registerParticipant("Signe")
        val total = QuizRegistry.allQuestions.size

        assertEquals("0/$total Questions", engine.participantState("Signe").rankingTitle)
        assertFalse(engine.participantState("Signe").allQuestionsCompleted)

        for (i in 0 until 3) {
            val runId = engine.startCurrentQuestion()
            now += 30_000L
            engine.finishRun(runId)
            engine.nextQuestion()
        }

        val midState = engine.participantState("Signe")
        assertEquals("3/$total Questions", midState.rankingTitle)
        assertFalse(midState.allQuestionsCompleted)
        assertNull(midState.activeQuestion)

        for (i in 3 until total) {
            val runId = engine.startCurrentQuestion()
            now += 30_000L
            engine.finishRun(runId)
            engine.nextQuestion()
        }

        val finalState = engine.participantState("Signe")
        assertEquals("Final Results", finalState.rankingTitle)
        assertTrue(finalState.allQuestionsCompleted)
        assertNotNull(finalState.lastQuestionExplanation)
        assertEquals(QuizRegistry.allQuestions.last().id, finalState.lastQuestionExplanation.questionId)
        assertTrue(finalState.lastQuestionExplanation.explanationHtml.isNotBlank())
    }

    @Test
    fun `duration slider controls run duration and scoring`() {
        var now = 40_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }
        engine.registerParticipant("Niels")

        assertEquals(30, engine.adminState().questionDurationSeconds)
        engine.setQuestionDurationSeconds(1)
        assertEquals(1, engine.adminState().questionDurationSeconds)
        engine.setQuestionDurationSeconds(60)
        assertEquals(60, engine.adminState().questionDurationSeconds)

        val runId = engine.startCurrentQuestion()
        assertFailsWith<IllegalStateException> {
            engine.setQuestionDurationSeconds(20)
        }
        assertEquals(60, engine.participantState("Niels").activeQuestion?.durationSeconds)

        // Answer halfway through 60s -> 50 pts
        now += 30_000L
        engine.submitAnswer("Niels", Answer.MultipleChoice(correctIndexOf(0)))
        now += 30_000L
        engine.finishRun(runId)

        assertEquals(50, engine.adminState().participants.first { it.nickname == "Niels" }.totalScore)
    }

    @Test
    fun `reset clears scores and progress while keeping participants active`() {
        var now = 50_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }
        engine.registerParticipant("Astrid")
        engine.registerParticipant("Kasper")

        // Complete Q1
        val run1 = engine.startCurrentQuestion()
        now += 6_000L
        engine.submitAnswer("Astrid", Answer.MultipleChoice(correctIndexOf(0)))
        now += 24_000L
        engine.finishRun(run1)

        assertEquals(1, engine.adminState().completedCount)
        assertTrue(engine.adminState().showingExplanation)
        assertEquals(QuizRegistry.allQuestions[0].id, engine.adminState().selectedQuestionId)
        assertNotNull(engine.participantState("Astrid").lastQuestionExplanation)

        // Advance to Q2, start it, and then trigger a full reset
        engine.nextQuestion()
        assertEquals(QuizRegistry.allQuestions[1].id, engine.adminState().selectedQuestionId)
        engine.startCurrentQuestion()
        engine.resetQuiz()

        val adminAfter = engine.adminState()
        assertFalse(adminAfter.isRunning)
        assertFalse(adminAfter.showingExplanation)
        assertEquals(0, adminAfter.completedCount)
        assertEquals(QuizRegistry.allQuestions[0].id, adminAfter.selectedQuestionId)
        assertEquals(listOf("Astrid", "Kasper"), adminAfter.participants.map { it.nickname })
        assertTrue(adminAfter.participants.all { it.totalScore == 0 })
        assertTrue(adminAfter.scoreRows.all { !it.hasBeenRun })

        val participantAfter = engine.participantState("Astrid")
        assertEquals("0/${QuizRegistry.allQuestions.size} Questions", participantAfter.rankingTitle)
        assertNull(participantAfter.lastQuestionExplanation)
        assertNull(participantAfter.lastQuestionResult)
        assertEquals(2, participantAfter.ranking.size)
    }

    @Test
    fun `participant receives one of 8 Danish sarcastic quips when correct or wrong`() {
        var now = 60_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }
        engine.registerParticipant("Freja")
        engine.registerParticipant("Mads")
        engine.registerParticipant("Lukas")

        assertEquals(8, QuizEngine.DANISH_CORRECT_ANSWER_QUIPS.size)
        assertEquals(8, QuizEngine.DANISH_WRONG_ANSWER_QUIPS.size)
        assertNull(engine.participantState("Freja").lastQuestionResult)

        val runId = engine.startCurrentQuestion()
        now += 6_000L // 24s left -> 80 pts
        engine.submitAnswer("Freja", Answer.MultipleChoice(correctIndexOf(0)))
        engine.submitAnswer("Mads", Answer.MultipleChoice(wrongIndexOf(0)))
        // Lukas does not answer
        now += 24_000L
        engine.finishRun(runId)

        val frejaResult = engine.participantState("Freja").lastQuestionResult
        assertNotNull(frejaResult)
        assertTrue(frejaResult.isCorrect)
        assertTrue(frejaResult.answered)
        assertEquals(80, frejaResult.pointsEarned)
        assertTrue(frejaResult.message in QuizEngine.DANISH_CORRECT_ANSWER_QUIPS)

        val madsResult = engine.participantState("Mads").lastQuestionResult
        assertNotNull(madsResult)
        assertFalse(madsResult.isCorrect)
        assertTrue(madsResult.answered)
        assertEquals(0, madsResult.pointsEarned)
        assertTrue(madsResult.message in QuizEngine.DANISH_WRONG_ANSWER_QUIPS)

        val lukasResult = engine.participantState("Lukas").lastQuestionResult
        assertNotNull(lukasResult)
        assertFalse(lukasResult.isCorrect)
        assertFalse(lukasResult.answered)
        assertEquals(0, lukasResult.pointsEarned)
        assertTrue(lukasResult.message in QuizEngine.DANISH_WRONG_ANSWER_QUIPS)
    }

    @Test
    fun `showQuestion reveals prompt without options, then start reveals options, then explanation advances on showQuestion`() {
        var now = 70_000_000L
        val engine = QuizEngine(QuizRegistry.allQuestions, scope) { now }
        engine.registerParticipant("Sofie")

        // Initial idle state: neither showing question nor running
        val initialAdmin = engine.adminState()
        assertFalse(initialAdmin.showingQuestion)
        assertFalse(initialAdmin.isRunning)
        assertFalse(initialAdmin.showingExplanation)
        assertNull(engine.participantState("Sofie").activeQuestion)

        // Show Q1 prompt without answer options
        engine.showQuestion()
        val shownAdmin = engine.adminState()
        assertTrue(shownAdmin.showingQuestion)
        assertFalse(shownAdmin.isRunning)
        assertFalse(shownAdmin.showingExplanation)
        assertEquals(QuizRegistry.allQuestions[0].id, shownAdmin.selectedQuestionId)

        val shownParticipant = engine.participantState("Sofie")
        assertTrue(shownParticipant.showingQuestion)
        assertFalse(shownParticipant.isRunning)
        assertNotNull(shownParticipant.activeQuestion)
        assertEquals(QuizRegistry.allQuestions[0].id, shownParticipant.activeQuestion.id)
        assertTrue(shownParticipant.activeQuestion.promptHtml.isNotBlank())
        assertTrue(shownParticipant.activeQuestion.options.isEmpty())

        // Answers cannot be submitted while only the prompt is shown
        assertFailsWith<IllegalStateException> {
            engine.submitAnswer("Sofie", Answer.MultipleChoice(correctIndexOf(0)))
        }

        // Adjusting duration is still allowed while prompt is shown and preserves showingQuestion
        engine.setQuestionDurationSeconds(45)
        assertTrue(engine.adminState().showingQuestion)
        assertEquals(45, engine.participantState("Sofie").activeQuestion?.durationSeconds)

        // Start Q1 -> options appear and timer starts
        val runId = engine.startCurrentQuestion()
        val runningAdmin = engine.adminState()
        assertTrue(runningAdmin.isRunning)
        assertFalse(runningAdmin.showingQuestion)

        val runningParticipant = engine.participantState("Sofie")
        assertTrue(runningParticipant.isRunning)
        assertFalse(runningParticipant.showingQuestion)
        assertNotNull(runningParticipant.activeQuestion)
        assertTrue(runningParticipant.activeQuestion.options.isNotEmpty())

        // Cannot showQuestion while running
        assertFailsWith<IllegalStateException> {
            engine.showQuestion()
        }

        // Complete Q1 -> enters explanation phase
        now += 45_000L
        assertTrue(engine.finishRun(runId))
        val explainAdmin = engine.adminState()
        assertTrue(explainAdmin.showingExplanation)
        assertFalse(explainAdmin.showingQuestion)
        assertFalse(explainAdmin.isRunning)
        assertEquals(QuizRegistry.allQuestions[0].id, explainAdmin.selectedQuestionId)

        val explainParticipant = engine.participantState("Sofie")
        assertTrue(explainParticipant.showingExplanation)
        assertFalse(explainParticipant.showingQuestion)
        assertNull(explainParticipant.activeQuestion)
        assertNotNull(explainParticipant.lastQuestionExplanation)
        assertNotNull(explainParticipant.lastQuestionResult)

        // Clicking Show Question after Q1 advances to Q2 and shows Q2's prompt without options
        engine.showQuestion()
        val q2ShownAdmin = engine.adminState()
        assertTrue(q2ShownAdmin.showingQuestion)
        assertFalse(q2ShownAdmin.showingExplanation)
        assertFalse(q2ShownAdmin.isRunning)
        assertEquals(QuizRegistry.allQuestions[1].id, q2ShownAdmin.selectedQuestionId)

        val q2ShownParticipant = engine.participantState("Sofie")
        assertTrue(q2ShownParticipant.showingQuestion)
        assertFalse(q2ShownParticipant.showingExplanation)
        assertNull(q2ShownParticipant.lastQuestionResult)
        assertNotNull(q2ShownParticipant.activeQuestion)
        assertEquals(QuizRegistry.allQuestions[1].id, q2ShownParticipant.activeQuestion.id)
        assertTrue(q2ShownParticipant.activeQuestion.options.isEmpty())

        // Selecting a different question exits showingQuestion back to idle
        engine.selectQuestion(QuizRegistry.allQuestions[2].id)
        assertFalse(engine.adminState().showingQuestion)
        assertNull(engine.participantState("Sofie").activeQuestion)

        // Reset clears showingQuestion
        engine.showQuestion()
        assertTrue(engine.adminState().showingQuestion)
        engine.resetQuiz()
        assertFalse(engine.adminState().showingQuestion)
        assertEquals(QuizRegistry.allQuestions[0].id, engine.adminState().selectedQuestionId)
    }
}
