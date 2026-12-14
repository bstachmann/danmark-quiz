package dk.quiz.model

import kotlinx.serialization.Serializable

// --- Request DTOs ---

@Serializable
data class JoinRequest(
    val nickname: String,
)

@Serializable
data class JoinResponse(
    val nickname: String,
)

@Serializable
data class MeResponse(
    val nickname: String?,
)

@Serializable
data class SubmitAnswerRequest(
    val type: String = MultipleChoiceQuestion.TYPE,
    val optionIndex: Int? = null,
)

@Serializable
data class SelectQuestionRequest(
    val questionId: String,
)

@Serializable
data class SetDurationRequest(
    val durationSeconds: Int,
)

@Serializable
data class ErrorResponse(
    val error: String,
)

@Serializable
data class ImageCreditDto(
    val questionId: String,
    val questionTitle: String,
    val fileName: String,
    val imageUrl: String,
    val title: String,
    val author: String,
    val license: String,
    val licenseUrl: String? = null,
    val sourceName: String,
    val sourceUrl: String? = null,
)

// --- Shared State DTOs ---

@Serializable
data class RankingEntryDto(
    val rank: Int,
    val nickname: String,
    val totalScore: Int,
    val lastQuestionScore: Int? = null,
)

@Serializable
data class ParticipantOptionDto(
    val index: Int,
    val text: String,
    val imageUrl: String? = null,
)

@Serializable
data class ActiveQuestionParticipantDto(
    val id: String,
    val index: Int,
    val totalQuestions: Int,
    val title: String,
    val prompt: String,
    val promptHtml: String,
    val type: String,
    val options: List<ParticipantOptionDto> = emptyList(),
    val durationSeconds: Int,
    val remainingMs: Long,
    val selectedOptionIndex: Int? = null,
)

@Serializable
data class LastQuestionExplanationDto(
    val questionId: String,
    val questionIndex: Int,
    val title: String,
    val correctAnswers: List<String>,
    val explanationHtml: String,
)

@Serializable
data class LastQuestionResultDto(
    val questionId: String,
    val isCorrect: Boolean,
    val answered: Boolean,
    val pointsEarned: Int,
    val message: String,
)

@Serializable
data class ParticipantStateDto(
    val serverTimeMs: Long,
    val nickname: String?,
    val isRunning: Boolean,
    val showingQuestion: Boolean = false,
    val showingExplanation: Boolean = false,
    val completedCount: Int,
    val totalQuestions: Int,
    val allQuestionsCompleted: Boolean,
    val rankingTitle: String,
    val lastCompletedQuestionTitle: String? = null,
    val lastQuestionExplanation: LastQuestionExplanationDto? = null,
    val lastQuestionResult: LastQuestionResultDto? = null,
    val activeQuestion: ActiveQuestionParticipantDto? = null,
    val ranking: List<RankingEntryDto>,
)

// --- Admin State DTOs ---

@Serializable
data class AdminOptionDto(
    val index: Int,
    val text: String,
    val imageUrl: String? = null,
    val isCorrect: Boolean,
)

@Serializable
data class AdminQuestionDto(
    val id: String,
    val index: Int,
    val title: String,
    val prompt: String,
    val promptHtml: String,
    val explanationHtml: String,
    val type: String,
    val durationSeconds: Int,
    val options: List<AdminOptionDto> = emptyList(),
    val hasBeenRun: Boolean,
)

@Serializable
data class AdminParticipantColumnDto(
    val nickname: String,
    val totalScore: Int,
)

@Serializable
data class AdminScoreRowDto(
    val questionId: String,
    val questionIndex: Int,
    val questionTitle: String,
    val hasBeenRun: Boolean,
    val scores: List<Int?>,
)

@Serializable
data class AdminStateDto(
    val serverTimeMs: Long,
    val isRunning: Boolean,
    val showingQuestion: Boolean = false,
    val showingExplanation: Boolean = false,
    val hasNextQuestion: Boolean = false,
    val selectedQuestionId: String,
    val selectedQuestionIndex: Int,
    val questionDurationSeconds: Int,
    val completedCount: Int,
    val totalQuestions: Int,
    val allQuestionsCompleted: Boolean,
    val remainingMs: Long,
    val durationMs: Long,
    val answeredCount: Int,
    val participantCount: Int,
    val questions: List<AdminQuestionDto>,
    val participants: List<AdminParticipantColumnDto>,
    val scoreRows: List<AdminScoreRowDto>,
)
