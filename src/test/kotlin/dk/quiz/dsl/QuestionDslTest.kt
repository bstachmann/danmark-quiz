package dk.quiz.dsl

import dk.quiz.model.Answer
import dk.quiz.model.MultipleChoiceQuestion
import dk.quiz.questions.ImageCredits
import dk.quiz.questions.QuizRegistry
import dk.quiz.web.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class QuestionDslTest {

    @Test
    fun `registry preserves explicit order and all questions have valid structure and assets`() {
        val questions = QuizRegistry.allQuestions
        assertTrue(questions.isNotEmpty())
        assertEquals(questions.size, questions.map { it.id }.toSet().size, "Question IDs must be unique")
        assertTrue(questions.any { it.id == "size" }, "Expected size question to be registered")

        val imageRegex = Regex("""!\[[^\]]*]\(([^)]+)\)""")
        val classLoader = Thread.currentThread().contextClassLoader

        for (q in questions) {
            assertTrue(q is MultipleChoiceQuestion, "Expected multiple choice question for ${q.id}")
            assertEquals(30, q.durationSeconds)
            assertTrue(q.options.size >= 2, "Question ${q.id} should have at least 2 options")
            assertEquals(1, q.options.count { it.isCorrect }, "Question ${q.id} should have 1 correct option")
            assertTrue(q.assetPackage.startsWith("dk.quiz.questions."), "Question ${q.id} should infer its package")

            val referencedAssets = buildSet {
                imageRegex.findAll(q.prompt).forEach { add(it.groupValues[1]) }
                imageRegex.findAll(q.explanation).forEach { add(it.groupValues[1]) }
                q.options.mapNotNull { it.image }.forEach { add(it) }
            }
            for (asset in referencedAssets) {
                val loaded = MarkdownRenderer.loadQuestionAsset(q, asset, classLoader)
                assertNotNull(loaded, "Missing asset '$asset' for question '${q.id}' in package '${q.assetPackage}'")
                assertTrue(loaded.first.isNotEmpty(), "Asset '$asset' should not be empty")

                val credit = ImageCredits.find(q.id, asset)
                assertNotNull(credit, "Missing ImageCredits attribution for '${q.id}/$asset'")
                assertTrue(credit.author.isNotBlank(), "Author (BY) must not be blank for '${q.id}/$asset'")
                assertTrue(credit.license.isNotBlank(), "License must not be blank for '${q.id}/$asset'")
            }
        }

        // Verify every entry in ImageCredits points to an existing asset
        val questionById = questions.associateBy { it.id }
        for (credit in ImageCredits.all) {
            val q = assertNotNull(questionById[credit.questionId], "Unknown questionId '${credit.questionId}' in ImageCredits")
            val loaded = MarkdownRenderer.loadQuestionAsset(q, credit.fileName, classLoader)
            assertNotNull(loaded, "Credit entry '${credit.questionId}/${credit.fileName}' does not exist on classpath")
        }

        // Verify pseudo-random shuffling distributes correct answers across indices (not all stuck at index 0)
        val correctIndices = questions.map { q ->
            (q as MultipleChoiceQuestion).options.indexOfFirst { it.isCorrect }
        }.toSet()
        assertTrue(correctIndices.size > 1, "Expected pseudo-random option order to vary correct option positions")
    }

    @Test
    fun `dsl supports multiline markdown, explanations, option images, and deterministic option shuffling`() {
        fun buildSample() = multipleChoiceQuestion(id = "sample-1") {
            prompt = """
                # Danish Cities

                A short paragraph of context.

                ![Preview](city.jpg)

                ## Which city is the capital?
            """

            options {
                correct("Copenhagen", "copenhagen.jpg")
                option("Aarhus", "aarhus.jpg")
                option("Odense")
            }

            explanation = """
                **Copenhagen** is the capital.
            """
        }

        val q = buildSample()
        val q2 = buildSample()

        assertEquals("sample-1", q.id)
        assertEquals("Danish Cities", q.title)
        assertEquals(q.options, q2.options, "Pseudo-random shuffle should be deterministic for the same question")

        val byText = q.options.associateBy { it.text }
        assertEquals("copenhagen.jpg", byText["Copenhagen"]?.image)
        assertEquals("aarhus.jpg", byText["Aarhus"]?.image)
        assertEquals(null, byText["Odense"]?.image)

        val correctIdx = q.options.indexOfFirst { it.text == "Copenhagen" }
        val wrongIdx = q.options.indexOfFirst { it.text == "Aarhus" }
        assertTrue(q.isCorrect(Answer.MultipleChoice(correctIdx)))
        assertFalse(q.isCorrect(Answer.MultipleChoice(wrongIdx)))

        val promptHtml = MarkdownRenderer.render(q.prompt, q.id)
        assertTrue(promptHtml.contains("<h1>Danish Cities</h1>"))
        assertTrue(promptHtml.contains("<h2>Which city is the capital?</h2>"))
        assertTrue(promptHtml.contains("""src="/api/questions/sample-1/assets/city.jpg""""))

        val escaped = MarkdownRenderer.render("<script>alert(1)</script>", q.id)
        assertFalse(escaped.contains("<script>"))
    }

    @Test
    fun `dsl rejects invalid definitions`() {
        assertFailsWith<IllegalArgumentException> {
            multipleChoiceQuestion(id = "no-correct") {
                prompt = "Missing correct option?"
                options {
                    option("A")
                    option("B")
                }
            }
        }

        assertFailsWith<IllegalArgumentException> {
            multipleChoiceQuestion(id = "too-few") {
                prompt = "Only one option?"
                options {
                    correct("Only")
                }
            }
        }

        assertFailsWith<IllegalArgumentException> {
            multipleChoiceQuestion(id = "blank-prompt") {
                prompt = "   "
                options {
                    correct("A")
                    option("B")
                }
            }
        }
    }
}
