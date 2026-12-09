package dk.quiz.dsl

import dk.quiz.model.MultipleChoiceOption
import dk.quiz.model.MultipleChoiceQuestion

@DslMarker
annotation class QuestionDslMarker

@QuestionDslMarker
class MultipleChoiceOptionsBuilder {
    private val items = mutableListOf<MultipleChoiceOption>()

    fun option(text: String, correct: Boolean = false) {
        require(text.isNotBlank()) { "Option text must not be blank" }
        items += MultipleChoiceOption(text = text.trim(), isCorrect = correct)
    }

    fun correct(text: String) {
        option(text = text, correct = true)
    }

    internal fun build(): List<MultipleChoiceOption> = items.toList()
}

@QuestionDslMarker
class MultipleChoiceQuestionBuilder(private val id: String) {
    var title: String = ""
    var prompt: String = ""
    var durationSeconds: Int = MultipleChoiceQuestion.DEFAULT_DURATION_SECONDS
    private var builtOptions: List<MultipleChoiceOption> = emptyList()

    fun options(block: MultipleChoiceOptionsBuilder.() -> Unit) {
        builtOptions = MultipleChoiceOptionsBuilder().apply(block).build()
    }

    internal fun build(): MultipleChoiceQuestion {
        val resolvedPrompt = prompt.trim()
        val resolvedTitle = title.trim().ifBlank { resolvedPrompt.take(40) }
        return MultipleChoiceQuestion(
            id = id.trim(),
            title = resolvedTitle,
            prompt = resolvedPrompt,
            options = builtOptions,
            durationSeconds = durationSeconds,
        )
    }
}

/**
 * DSL entry point for defining a multiple choice question.
 *
 * Example:
 * ```kotlin
 * val question = multipleChoiceQuestion(id = "q01-capital") {
 *     title = "Capital City"
 *     prompt = "What is the capital city of Denmark?"
 *     options {
 *         option("Aarhus")
 *         correct("Copenhagen")
 *         option("Odense")
 *     }
 * }
 * ```
 */
fun multipleChoiceQuestion(
    id: String,
    block: MultipleChoiceQuestionBuilder.() -> Unit,
): MultipleChoiceQuestion = MultipleChoiceQuestionBuilder(id).apply(block).build()
