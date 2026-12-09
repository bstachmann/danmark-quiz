package dk.quiz.questions

import dk.quiz.model.Question

/**
 * Central registry of all quiz questions, automatically sorted by question id (e.g. `010-...`, `015-...`, `020-...`).
 *
 * To add a new question (including in between existing ones):
 * 1. Create a new package under `dk.quiz.questions.<nnn_name>` (e.g. `015_julefrokost`), placing any images next to `Question.kt`.
 * 2. Define `val question = multipleChoiceQuestion(id = "015-julefrokost") { ... }` in `Question.kt`.
 * 3. Add it to [allQuestions] below.
 */
object QuizRegistry {
    val allQuestions: List<Question> = listOf(
        dk.quiz.questions.`010_capital`.question,
        dk.quiz.questions.`020_flag`.question,
        dk.quiz.questions.`030_lego`.question,
        dk.quiz.questions.`040_mermaid`.question,
        dk.quiz.questions.`050_currency`.question,
    ).sortedBy { it.id }
}
