package dk.quiz.dsl

import dk.quiz.model.MultipleChoiceOption
import dk.quiz.model.MultipleChoiceQuestion

@DslMarker
annotation class QuestionDslMarker

@QuestionDslMarker
class MultipleChoiceOptionsBuilder {
    private val items = mutableListOf<MultipleChoiceOption>()

    fun option(text: String, image: String? = null, correct: Boolean = false) {
        require(text.isNotBlank()) { "Option text must not be blank" }
        items += MultipleChoiceOption(
            text = text.trim(),
            image = image?.trim()?.takeIf { it.isNotEmpty() },
            isCorrect = correct,
        )
    }

    fun correct(text: String, image: String? = null) {
        option(text = text, image = image, correct = true)
    }

    internal fun build(): List<MultipleChoiceOption> = items.toList()
}

@QuestionDslMarker
class MultipleChoiceQuestionBuilder(
    private val id: String,
    defaultAssetPackage: String,
) {
    /** Multiline Markdown prompt; supports `#` title heading and relative `![alt](image.jpg)` links. */
    var prompt: String = ""
    /** Multiline Markdown explanation shown alongside the ranking list after scoring. */
    var explanation: String = ""
    /** Defaults automatically to the Kotlin package where the question DSL block is defined. */
    var assetPackage: String = defaultAssetPackage
    var durationSeconds: Int = MultipleChoiceQuestion.DEFAULT_DURATION_SECONDS
    private var builtOptions: List<MultipleChoiceOption> = emptyList()

    fun options(block: MultipleChoiceOptionsBuilder.() -> Unit) {
        builtOptions = MultipleChoiceOptionsBuilder().apply(block).build()
    }

    internal fun build(): MultipleChoiceQuestion {
        val resolvedPrompt = prompt.trimIndent().trim()
        val resolvedExplanation = explanation.trimIndent().trim()
        val resolvedTitle = extractTitleFromPrompt(resolvedPrompt)
        return MultipleChoiceQuestion(
            id = id.trim(),
            title = resolvedTitle,
            prompt = resolvedPrompt,
            options = builtOptions,
            explanation = resolvedExplanation,
            assetPackage = assetPackage.trim(),
            durationSeconds = durationSeconds,
        )
    }

    private fun extractTitleFromPrompt(markdown: String): String {
        val h1 = markdown.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("# ") }
            ?.removePrefix("# ")
            ?.trim()
        if (!h1.isNullOrBlank()) return h1.take(60)

        val firstNonEmpty = markdown.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("![") }
            ?: markdown
        return firstNonEmpty.trimStart('#').trim().take(60)
    }
}

/**
 * DSL entry point for defining a multiple choice question with Markdown prompt,
 * optional per-option images, and Markdown explanation.
 *
 * Example:
 * ```kotlin
 * val question = multipleChoiceQuestion(id = "010-capital") {
 *     prompt = """
 *         # Capital City
 *
 *         Denmark is home to several vibrant historic harbor cities.
 *
 *         ## What is the capital city of Denmark?
 *     """
 *
 *     options {
 *         option("Aarhus", "aarhus.jpg")
 *         correct("Copenhagen", "copenhagen.jpg")
 *         option("Odense", "odense.jpg")
 *     }
 *
 *     explanation = """
 *         **Copenhagen** has been Denmark's capital since the 15th century.
 *     """
 * }
 * ```
 */
fun multipleChoiceQuestion(
    id: String,
    block: MultipleChoiceQuestionBuilder.() -> Unit,
): MultipleChoiceQuestion {
    val inferredPackage = block.javaClass.packageName.orEmpty()
    return MultipleChoiceQuestionBuilder(id, inferredPackage).apply(block).build()
}
