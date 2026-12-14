package dk.quiz.engine

import dk.quiz.model.*
import dk.quiz.web.MarkdownRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class QuizEngine(
    val questions: List<Question>,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    init {
        require(questions.isNotEmpty()) { "Quiz must contain at least one question" }
        val duplicateIds = questions.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicateIds.isEmpty()) { "Duplicate question ids found: $duplicateIds" }
    }

    private data class Submission(
        val answer: Answer,
        val answeredAtMs: Long,
    )

    private data class QuestionOutcome(
        val isCorrect: Boolean,
        val answered: Boolean,
        val pointsEarned: Int,
    )

    private data class ActiveRun(
        val runId: Long,
        val question: Question,
        val questionIndex: Int,
        val durationSeconds: Int,
        val startedAtMs: Long,
        val endsAtMs: Long,
        val submissions: MutableMap<String, Submission> = LinkedHashMap(),
    )

    private val lock = Any()
    private val participants = LinkedHashSet<String>()
    private val questionScores = LinkedHashMap<String, Map<String, Int>>()

    private var selectedQuestionIndex: Int = 0
    private var showingQuestion: Boolean = false
    private var showingExplanation: Boolean = false
    private var questionDurationSeconds: Int = DEFAULT_QUESTION_DURATION_SECONDS
    private var activeRun: ActiveRun? = null
    private var timerJob: Job? = null
    private var nextRunId: Long = 1L
    private var lastCompletedQuestionId: String? = null
    private var lastCompletedRunId: Long = 0L
    private var lastQuestionOutcomes: Map<String, QuestionOutcome> = emptyMap()

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun findQuestion(questionId: String): Question? =
        questions.firstOrNull { it.id == questionId }

    fun registerParticipant(rawNickname: String): String {
        val nickname = normalizeNickname(rawNickname)
        val changed = synchronized(lock) {
            participants.add(nickname)
        }
        if (changed) notifyChange()
        return nickname
    }

    fun selectQuestion(questionId: String) {
        synchronized(lock) {
            check(activeRun == null) { "Cannot switch question while a question is running" }
            val idx = questions.indexOfFirst { it.id == questionId }
            require(idx >= 0) { "Unknown question id: $questionId" }
            selectedQuestionIndex = idx
            showingQuestion = false
            showingExplanation = false
        }
        notifyChange()
    }

    /**
     * Reveals the prompt of the current question (or advances to the next question
     * when currently showing a post-question explanation) without revealing answer options
     * or starting the countdown timer yet.
     */
    fun showQuestion() {
        synchronized(lock) {
            check(activeRun == null) { "Cannot show question while a question is running" }
            if (showingExplanation && selectedQuestionIndex + 1 < questions.size) {
                selectedQuestionIndex += 1
            }
            showingExplanation = false
            showingQuestion = true
        }
        notifyChange()
    }

    /**
     * Exits post-question explanation view and advances to the next question if one exists.
     */
    fun nextQuestion() {
        synchronized(lock) {
            check(activeRun == null) { "Cannot advance while a question is running" }
            if (selectedQuestionIndex + 1 < questions.size) {
                selectedQuestionIndex += 1
            }
            showingQuestion = false
            showingExplanation = false
        }
        notifyChange()
    }

    fun setQuestionDurationSeconds(seconds: Int) {
        require(seconds in MIN_DURATION_SECONDS..MAX_DURATION_SECONDS) {
            "Question duration must be between $MIN_DURATION_SECONDS and $MAX_DURATION_SECONDS seconds"
        }
        synchronized(lock) {
            check(activeRun == null) { "Cannot change question duration while a question is running" }
            questionDurationSeconds = seconds
        }
        notifyChange()
    }

    fun startCurrentQuestion(): Long {
        val runId: Long
        val durationMs: Long
        synchronized(lock) {
            check(activeRun == null) { "A question is already running" }
            val question = questions[selectedQuestionIndex]
            val now = clock()
            val resolvedDurationSeconds = questionDurationSeconds
            durationMs = resolvedDurationSeconds * 1000L
            runId = nextRunId++
            showingQuestion = false
            showingExplanation = false
            activeRun = ActiveRun(
                runId = runId,
                question = question,
                questionIndex = selectedQuestionIndex,
                durationSeconds = resolvedDurationSeconds,
                startedAtMs = now,
                endsAtMs = now + durationMs,
            )
            timerJob?.cancel()
            timerJob = scope.launch {
                delay(durationMs)
                finishRun(runId)
            }
        }
        notifyChange()
        return runId
    }

    fun cancelCurrentQuestion(): Boolean {
        val cancelled = synchronized(lock) {
            val current = activeRun ?: return false
            timerJob?.cancel()
            timerJob = null
            activeRun = null
            showingQuestion = false
            current.runId > 0
        }
        if (cancelled) notifyChange()
        return cancelled
    }

    /**
     * Resets all scores, active runs, and progress back to the first question
     * while keeping all connected participants active.
     */
    fun resetQuiz() {
        synchronized(lock) {
            timerJob?.cancel()
            timerJob = null
            activeRun = null
            questionScores.clear()
            lastCompletedQuestionId = null
            lastCompletedRunId = 0L
            lastQuestionOutcomes = emptyMap()
            selectedQuestionIndex = 0
            showingQuestion = false
            showingExplanation = false
        }
        notifyChange()
    }

    fun submitAnswer(rawNickname: String, answer: Answer) {
        val nickname = normalizeNickname(rawNickname)
        var shouldFinishRunId: Long? = null
        synchronized(lock) {
            participants.add(nickname)
            val run = activeRun ?: throw IllegalStateException("No question is currently running")
            val now = clock()
            if (now >= run.endsAtMs) {
                shouldFinishRunId = run.runId
            } else {
                val existing = run.submissions[nickname]
                if (existing == null || existing.answer != answer) {
                    run.submissions[nickname] = Submission(
                        answer = answer,
                        answeredAtMs = now.coerceIn(run.startedAtMs, run.endsAtMs),
                    )
                }
            }
        }
        if (shouldFinishRunId != null) {
            finishRun(shouldFinishRunId)
            throw IllegalStateException("Question time has already expired")
        }
        notifyChange()
    }

    /**
     * Finalizes the specified run if it is still the active run, scores all participants,
     * overwrites any previous results for that question, and advances the selected question.
     */
    internal fun finishRun(runId: Long): Boolean {
        val finished = synchronized(lock) {
            val run = activeRun
            if (run == null || run.runId != runId) return false

            val durationMs = (run.endsAtMs - run.startedAtMs).coerceAtLeast(1L)
            val allKnownParticipants = LinkedHashSet(participants).apply {
                addAll(run.submissions.keys)
            }
            participants.addAll(allKnownParticipants)

            val scoresForQuestion = LinkedHashMap<String, Int>()
            val outcomesForQuestion = LinkedHashMap<String, QuestionOutcome>()
            for (nickname in allKnownParticipants) {
                val submission = run.submissions[nickname]
                val answered = submission != null
                val correct = submission != null && run.question.isCorrect(submission.answer)
                val score = if (correct) {
                    calculateScore(
                        answeredAtMs = submission.answeredAtMs,
                        startedAtMs = run.startedAtMs,
                        endsAtMs = run.endsAtMs,
                        durationMs = durationMs,
                    )
                } else {
                    0
                }
                scoresForQuestion[nickname] = score
                outcomesForQuestion[nickname] = QuestionOutcome(
                    isCorrect = correct,
                    answered = answered,
                    pointsEarned = score,
                )
            }

            // Overwrite any previous results for this question
            questionScores[run.question.id] = scoresForQuestion
            lastCompletedQuestionId = run.question.id
            lastCompletedRunId = run.runId
            lastQuestionOutcomes = outcomesForQuestion

            // Clear active run and keep the completed question selected to show its explanation until Next is clicked
            timerJob?.cancel()
            timerJob = null
            activeRun = null
            selectedQuestionIndex = run.questionIndex
            showingQuestion = false
            showingExplanation = true
            true
        }
        if (finished) notifyChange()
        return finished
    }

    fun participantState(nickname: String?): ParticipantStateDto = synchronized(lock) {
        val now = clock()
        val run = activeRun
        val sortedParticipants = sortedParticipantsLocked()
        val lastQuestionScores = lastCompletedQuestionId?.let { questionScores[it] }
        val lastQuestionIndex = lastCompletedQuestionId?.let { id -> questions.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
        val lastQuestion = lastQuestionIndex?.let { questions[it] }

        val completedCount = questionScores.size
        val totalQuestions = questions.size
        val allCompleted = completedCount >= totalQuestions
        val rankingTitle = if (allCompleted) {
            "Final Results"
        } else {
            "$completedCount/$totalQuestions Questions"
        }

        val ranking = computeRanking(sortedParticipants, lastQuestionScores)

        val lastExplanationDto = if (lastQuestion != null) {
            val correctAnswers = when (lastQuestion) {
                is MultipleChoiceQuestion -> lastQuestion.options.filter { it.isCorrect }.map { it.text }
            }
            LastQuestionExplanationDto(
                questionId = lastQuestion.id,
                questionIndex = lastQuestionIndex,
                title = lastQuestion.title,
                correctAnswers = correctAnswers,
                explanationHtml = MarkdownRenderer.render(lastQuestion.explanation, lastQuestion.id),
            )
        } else {
            null
        }

        val isShowingQuestion = run == null && showingQuestion

        val lastResultDto = if (run == null && !isShowingQuestion && lastQuestion != null && nickname != null) {
            val outcome = lastQuestionOutcomes[nickname]
                ?: QuestionOutcome(isCorrect = false, answered = false, pointsEarned = 0)
            val message = if (outcome.isCorrect) {
                pickDanishCorrectAnswerQuip(
                    runId = lastCompletedRunId,
                    questionId = lastQuestion.id,
                    nickname = nickname,
                )
            } else {
                pickDanishSarcasticQuip(
                    runId = lastCompletedRunId,
                    questionId = lastQuestion.id,
                    nickname = nickname,
                )
            }
            LastQuestionResultDto(
                questionId = lastQuestion.id,
                isCorrect = outcome.isCorrect,
                answered = outcome.answered,
                pointsEarned = outcome.pointsEarned,
                message = message,
            )
        } else {
            null
        }

        val activeDto = when {
            run != null -> {
                val remainingMs = (run.endsAtMs - now).coerceAtLeast(0L)
                val selectedOption = nickname?.let { name ->
                    (run.submissions[name]?.answer as? Answer.MultipleChoice)?.optionIndex
                }
                val options = when (val q = run.question) {
                    is MultipleChoiceQuestion -> q.options.mapIndexed { idx, opt ->
                        ParticipantOptionDto(
                            index = idx,
                            text = opt.text,
                            imageUrl = opt.image?.let { MarkdownRenderer.resolveAssetUrl(q.id, it) },
                        )
                    }
                }
                ActiveQuestionParticipantDto(
                    id = run.question.id,
                    index = run.questionIndex,
                    totalQuestions = totalQuestions,
                    title = run.question.title,
                    prompt = run.question.prompt,
                    promptHtml = MarkdownRenderer.render(run.question.prompt, run.question.id),
                    type = run.question.type,
                    options = options,
                    durationSeconds = run.durationSeconds,
                    remainingMs = remainingMs,
                    selectedOptionIndex = selectedOption,
                )
            }
            isShowingQuestion -> {
                val q = questions[selectedQuestionIndex]
                ActiveQuestionParticipantDto(
                    id = q.id,
                    index = selectedQuestionIndex,
                    totalQuestions = totalQuestions,
                    title = q.title,
                    prompt = q.prompt,
                    promptHtml = MarkdownRenderer.render(q.prompt, q.id),
                    type = q.type,
                    options = emptyList(),
                    durationSeconds = questionDurationSeconds,
                    remainingMs = questionDurationSeconds * 1000L,
                    selectedOptionIndex = null,
                )
            }
            else -> null
        }

        ParticipantStateDto(
            serverTimeMs = now,
            nickname = nickname,
            isRunning = run != null,
            showingQuestion = isShowingQuestion,
            showingExplanation = run == null && showingExplanation,
            completedCount = completedCount,
            totalQuestions = totalQuestions,
            allQuestionsCompleted = allCompleted,
            rankingTitle = rankingTitle,
            lastCompletedQuestionTitle = lastQuestion?.title,
            lastQuestionExplanation = lastExplanationDto,
            lastQuestionResult = lastResultDto,
            activeQuestion = activeDto,
            ranking = ranking,
        )
    }

    fun adminState(): AdminStateDto = synchronized(lock) {
        val now = clock()
        val run = activeRun
        val sortedParticipants = sortedParticipantsLocked()
        val completedCount = questionScores.size
        val totalQuestions = questions.size

        val questionDtos = questions.mapIndexed { idx, q ->
            val options = when (q) {
                is MultipleChoiceQuestion -> q.options.mapIndexed { optIdx, opt ->
                    AdminOptionDto(
                        index = optIdx,
                        text = opt.text,
                        imageUrl = opt.image?.let { MarkdownRenderer.resolveAssetUrl(q.id, it) },
                        isCorrect = opt.isCorrect,
                    )
                }
            }
            AdminQuestionDto(
                id = q.id,
                index = idx,
                title = q.title,
                prompt = q.prompt,
                promptHtml = MarkdownRenderer.render(q.prompt, q.id),
                explanationHtml = MarkdownRenderer.render(q.explanation, q.id),
                type = q.type,
                durationSeconds = q.durationSeconds,
                options = options,
                hasBeenRun = q.id in questionScores,
            )
        }

        val scoreRows = questions.mapIndexed { idx, q ->
            val qScores = questionScores[q.id]
            val rowScores = sortedParticipants.map { p ->
                if (qScores == null) null else (qScores[p.nickname] ?: 0)
            }
            AdminScoreRowDto(
                questionId = q.id,
                questionIndex = idx,
                questionTitle = q.title,
                hasBeenRun = qScores != null,
                scores = rowScores,
            )
        }

        val selectedQuestion = questions[selectedQuestionIndex]
        val durationMs = run?.let { it.endsAtMs - it.startedAtMs }
            ?: (questionDurationSeconds * 1000L)
        val remainingMs = run?.let { (it.endsAtMs - now).coerceAtLeast(0L) } ?: durationMs

        AdminStateDto(
            serverTimeMs = now,
            isRunning = run != null,
            showingQuestion = run == null && showingQuestion,
            showingExplanation = run == null && showingExplanation,
            hasNextQuestion = selectedQuestionIndex + 1 < questions.size,
            selectedQuestionId = selectedQuestion.id,
            selectedQuestionIndex = selectedQuestionIndex,
            questionDurationSeconds = questionDurationSeconds,
            completedCount = completedCount,
            totalQuestions = totalQuestions,
            allQuestionsCompleted = completedCount >= totalQuestions,
            remainingMs = remainingMs,
            durationMs = durationMs,
            answeredCount = run?.submissions?.size ?: 0,
            participantCount = participants.size,
            questions = questionDtos,
            participants = sortedParticipants,
            scoreRows = scoreRows,
        )
    }

    private fun sortedParticipantsLocked(): List<AdminParticipantColumnDto> =
        participants.map { name ->
            val sum = questionScores.values.sumOf { it[name] ?: 0 }
            AdminParticipantColumnDto(nickname = name, totalScore = sum)
        }.sortedWith(
            compareByDescending<AdminParticipantColumnDto> { it.totalScore }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.nickname }
                .thenBy { it.nickname },
        )

    private fun computeRanking(
        sortedParticipants: List<AdminParticipantColumnDto>,
        lastQuestionScores: Map<String, Int>?,
    ): List<RankingEntryDto> {
        var currentRank = 0
        var previousScore: Int? = null
        return sortedParticipants.mapIndexed { idx, p ->
            if (previousScore == null || p.totalScore != previousScore) {
                currentRank = idx + 1
                previousScore = p.totalScore
            }
            RankingEntryDto(
                rank = currentRank,
                nickname = p.nickname,
                totalScore = p.totalScore,
                lastQuestionScore = lastQuestionScores?.let { it[p.nickname] ?: 0 },
            )
        }
    }

    private fun notifyChange() {
        _version.value = _version.value + 1L
    }

    companion object {
        const val MAX_NICKNAME_LENGTH = 30
        const val DEFAULT_QUESTION_DURATION_SECONDS = 30
        const val MIN_DURATION_SECONDS = 1
        const val MAX_DURATION_SECONDS = 120

        val DANISH_CORRECT_ANSWER_QUIPS: List<String> = listOf(
            "Wow! You were right. Well ... on a multiple choice guessing is easy.",
            "Correct! Just remember Janteloven—don't go thinking you're smarter than anyone else.",
            "Spot on. We'd throw you a parade, but it's probably raining and everyone's on their bike.",
            "You got it right—not bad at all, which in Denmark is practically a standing ovation.",
            "Impressive! Try not to look too proud; it makes the rest of the room uncomfortable.",
            "Right answer! Go treat yourself to a lukewarm filter coffee and a polite nod.",
            "Nailed it. Careful now, too much enthusiasm and you'll ruin the hygge.",
            "Correct! Even a broken clock is right twice a day, and today is clearly your day.",
        )

        val DANISH_WRONG_ANSWER_QUIPS: List<String> = listOf(
            "Not quite—but hey, according to Janteloven, you shouldn't think you're better than anyone else anyway.",
            "Bold guess! Completely wrong, of course, but very hyggeligt of you to participate.",
            "Zero points—roughly the same elevation as Denmark's tallest mountain.",
            "Wrong answer. Don't worry, we'll just blame it on the flat landscape and a stiff headwind.",
            "Impressive confidence! Sadly, confidence alone doesn't buy you a smørrebrød.",
            "Missed it—grab a cup of filter coffee and pretend that was your ironic answer.",
            "Not even close, but at least you kept the suspense alive for everyone else.",
            "No points this round—you are officially invited to spend the weekend studying Danish trivia in the rain.",
        )

        fun pickDanishCorrectAnswerQuip(runId: Long, questionId: String, nickname: String): String =
            pickQuip(DANISH_CORRECT_ANSWER_QUIPS, runId, questionId, nickname)

        fun pickDanishSarcasticQuip(runId: Long, questionId: String, nickname: String): String =
            pickQuip(DANISH_WRONG_ANSWER_QUIPS, runId, questionId, nickname)

        private fun pickQuip(quips: List<String>, runId: Long, questionId: String, nickname: String): String {
            val hash = "$runId|$questionId|$nickname".hashCode()
            val idx = Math.floorMod(hash, quips.size)
            return quips[idx]
        }

        fun normalizeNickname(raw: String): String {
            val trimmed = raw.trim().replace(Regex("\\s+"), " ")
            require(trimmed.isNotEmpty()) { "Nickname must not be empty" }
            require(trimmed.length <= MAX_NICKNAME_LENGTH) {
                "Nickname must be at most $MAX_NICKNAME_LENGTH characters"
            }
            return trimmed
        }

        fun calculateScore(
            answeredAtMs: Long,
            startedAtMs: Long,
            endsAtMs: Long,
            durationMs: Long,
        ): Int {
            val clampedAnswerTime = answeredAtMs.coerceIn(startedAtMs, endsAtMs)
            val remainingMs = (endsAtMs - clampedAnswerTime).coerceIn(0L, durationMs)
            return ((remainingMs.toDouble() / durationMs.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        }
    }
}
