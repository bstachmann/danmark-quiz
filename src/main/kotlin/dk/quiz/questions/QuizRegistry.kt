package dk.quiz.questions

import dk.quiz.model.Question

/**
 * Central registry of all quiz questions. The order in [allQuestions] determines the presentation order.
 *
 * To add a new question:
 * 1. Create a new package under `dk.quiz.questions.<name>` (e.g. `julefrokost`), placing any images next to `Question.kt`.
 * 2. Define `val question = multipleChoiceQuestion(id = "julefrokost") { ... }` in `Question.kt` with `correct(...)` first.
 * 3. Insert it at the desired position in [allQuestions] below.
 */
object QuizRegistry {
    val allQuestions: List<Question> = listOf(
        dk.quiz.questions.capital.question,
        dk.quiz.questions.flag.question,
        dk.quiz.questions.queen.question,
        dk.quiz.questions.lego.question,
        dk.quiz.questions.mermaid.question,
        dk.quiz.questions.currency.question,
    )
}
