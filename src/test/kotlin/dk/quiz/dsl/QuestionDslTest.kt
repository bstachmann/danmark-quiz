package dk.quiz.dsl

import dk.quiz.model.Answer
import dk.quiz.model.MultipleChoiceQuestion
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
    fun `registry contains 5 Denmark questions with markdown prompts, explanations, and valid assets`() {
        val questions = QuizRegistry.allQuestions
        assertEquals(5, questions.size)

        val uniqueIds = questions.map { it.id }.toSet()
        assertEquals(5, uniqueIds.size)

        val imageRegex = Regex("""!\[[^\]]*]\(([^)]+)\)""")
        val classLoader = Thread.currentThread().contextClassLoader

        for (q in questions) {
            assertTrue(q is MultipleChoiceQuestion, "Expected multiple choice question for ${q.id}")
            assertEquals(30, q.durationSeconds)
            assertTrue(q.options.size in 2..5, "Question ${q.id} should have between 2 and 5 options")
            assertEquals(1, q.options.count { it.isCorrect }, "Question ${q.id} should have 1 correct option")
            assertTrue(q.prompt.contains("# "), "Question ${q.id} prompt should contain a Markdown title (#)")
            assertTrue(q.prompt.contains("## "), "Question ${q.id} prompt should contain a Markdown question heading (##)")
            assertTrue(q.explanation.isNotBlank(), "Question ${q.id} should have a Markdown explanation")
            assertTrue(q.assetPackage.startsWith("dk.quiz.questions."), "Question ${q.id} should infer its package")

            // Verify every relative image in prompt, explanation, and options resolves on classpath
            val referencedAssets = buildSet {
                imageRegex.findAll(q.prompt).forEach { add(it.groupValues[1]) }
                imageRegex.findAll(q.explanation).forEach { add(it.groupValues[1]) }
                q.options.mapNotNull { it.image }.forEach { add(it) }
            }
            assertTrue(referencedAssets.isNotEmpty(), "Question ${q.id} should include at least one image")
            for (asset in referencedAssets) {
                val loaded = MarkdownRenderer.loadQuestionAsset(q, asset, classLoader)
                assertNotNull(loaded, "Missing asset '$asset' for question '${q.id}' in package '${q.assetPackage}'")
                assertTrue(loaded.first.isNotEmpty(), "Asset '$asset' should not be empty")
            }
        }
    }

    @Test
    fun `dsl supports multiline markdown, explanations, and option images`() {
        val q = multipleChoiceQuestion(id = "sample-1") {
            prompt = """
                # Danish Cities

                A short paragraph of context.

                ![Preview](city.jpg)

                ## Which city is the capital?
            """
            explanation = """
                **Copenhagen** is the capital.
            """
            options {
                option("Aarhus", "aarhus.jpg")
                correct("Copenhagen", "copenhagen.jpg")
                option("Odense")
            }
        }

        assertEquals("sample-1", q.id)
        assertEquals("Danish Cities", q.title)
        assertEquals("aarhus.jpg", q.options[0].image)
        assertEquals("copenhagen.jpg", q.options[1].image)
        assertEquals(null, q.options[2].image)
        assertFalse(q.isCorrect(Answer.MultipleChoice(0)))
        assertTrue(q.isCorrect(Answer.MultipleChoice(1)))

        val promptHtml = MarkdownRenderer.render(q.prompt, q.id)
        assertTrue(promptHtml.contains("<h1>Danish Cities</h1>"))
        assertTrue(promptHtml.contains("<h2>Which city is the capital?</h2>"))
        assertTrue(promptHtml.contains("""src="/api/questions/sample-1/assets/city.jpg""""))

        // Raw HTML must be escaped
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
