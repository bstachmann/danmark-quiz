package dk.quiz.model

/**
 * Base abstraction for all quiz questions.
 *
 * New question types (e.g. free-text, ordering, numeric estimation) can be added as new
 * implementations of [Question] alongside a matching [Answer] subtype and DSL builder.
 */
sealed interface Question {
    val id: String
    val title: String
    /** Multiline Markdown prompt; relative image links resolve from [assetPackage]. */
    val prompt: String
    /** Optional multiline Markdown explanation shown after the question is completed. */
    val explanation: String
    /** Package whose directory holds relative image assets for this question. */
    val assetPackage: String
    val durationSeconds: Int
    val type: String

    fun isCorrect(answer: Answer): Boolean
}

/**
 * Base abstraction for a participant's submitted answer.
 */
sealed interface Answer {
    data class MultipleChoice(val optionIndex: Int) : Answer
}

data class MultipleChoiceOption(
    val text: String,
    val image: String? = null,
    val isCorrect: Boolean = false,
)

data class MultipleChoiceQuestion(
    override val id: String,
    override val title: String,
    override val prompt: String,
    val options: List<MultipleChoiceOption>,
    override val explanation: String = "",
    override val assetPackage: String = "",
    override val durationSeconds: Int = DEFAULT_DURATION_SECONDS,
) : Question {

    override val type: String = TYPE

    init {
        require(id.isNotBlank()) { "Question id must not be blank" }
        require(title.isNotBlank()) { "Question title must not be blank" }
        require(prompt.isNotBlank()) { "Question prompt must not be blank" }
        require(durationSeconds > 0) { "Question durationSeconds must be positive" }
        require(options.size >= 2) { "Multiple choice question '$id' must have at least 2 options" }
        require(options.any { it.isCorrect }) { "Multiple choice question '$id' must have at least one correct option" }
    }

    override fun isCorrect(answer: Answer): Boolean =
        answer is Answer.MultipleChoice && options.getOrNull(answer.optionIndex)?.isCorrect == true

    companion object {
        const val TYPE = "multiple_choice"
        const val DEFAULT_DURATION_SECONDS = 30
    }
}
