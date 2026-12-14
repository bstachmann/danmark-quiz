package dk.quiz.staticgen

import kotlinx.serialization.Serializable

@Serializable
data class StaticQuizQuipsDto(
    val correct: List<String>,
    val wrong: List<String>,
)

@Serializable
data class StaticOptionDto(
    val index: Int,
    val text: String,
    val imageUrl: String? = null,
    val creditAnchor: String? = null,
    val creditTitle: String? = null,
    val isCorrect: Boolean,
)

@Serializable
data class StaticQuestionImageDto(
    val fileName: String,
    val imageUrl: String,
    val creditAnchor: String?,
)

@Serializable
data class StaticQuestionDto(
    val id: String,
    val index: Int,
    val title: String,
    val type: String,
    val durationSeconds: Int,
    val prompt: String,
    val promptHtml: String,
    val explanation: String,
    val explanationHtml: String,
    val correctAnswers: List<String>,
    val options: List<StaticOptionDto>,
    val images: List<StaticQuestionImageDto>,
)

@Serializable
data class StaticQuizDataDto(
    val title: String,
    val defaultDurationSeconds: Int,
    val totalQuestions: Int,
    val quips: StaticQuizQuipsDto,
    val questions: List<StaticQuestionDto>,
)

@Serializable
data class StaticImageCreditDto(
    val anchorId: String,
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
