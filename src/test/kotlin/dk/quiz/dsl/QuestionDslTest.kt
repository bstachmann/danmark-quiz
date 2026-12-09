package dk.quiz.dsl

import dk.quiz.model.Answer
import dk.quiz.model.MultipleChoiceQuestion
import dk.quiz.questions.QuizRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuestionDslTest {

    @Test
    fun `registry contains 5 Denmark multiple choice questions with max 5 options each`() {
        val questions = QuizRegistry.allQuestions
        assertEquals(5, questions.size)

        val uniqueIds = questions.map { it.id }.toSet()
        assertEquals(5, uniqueIds.size)

        for (q in questions) {
            assertTrue(q is MultipleChoiceQuestion, "Expected multiple choice question for ${q.id}")
            assertEquals(30, q.durationSeconds)
            assertTrue(q.options.size in 2..5, "Question ${q.id} should have between 2 and 5 options")
            assertEquals(1, q.options.count { it.isCorrect }, "Question ${q.id} should have 1 correct option")
        }
    }

    @Test
    fun `dsl creates valid multiple choice question and evaluates answers`() {
        val q = multipleChoiceQuestion(id = "sample-1") {
            title = "Sample"
            prompt = "Which color is on the Danish flag?"
            durationSeconds = 25
            options {
                option("Green")
                correct("Red")
                option("Yellow")
            }
        }

        assertEquals("sample-1", q.id)
        assertEquals("Sample", q.title)
        assertEquals(25, q.durationSeconds)
        assertFalse(q.isCorrect(Answer.MultipleChoice(0)))
        assertTrue(q.isCorrect(Answer.MultipleChoice(1)))
        assertFalse(q.isCorrect(Answer.MultipleChoice(2)))
        assertFalse(q.isCorrect(Answer.MultipleChoice(99)))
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
