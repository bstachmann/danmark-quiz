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
        dk.quiz.questions.innovation.question,
        dk.quiz.questions.mermaid.question,
        dk.quiz.questions.currency.question,
        dk.quiz.questions.size.question,
        dk.quiz.questions.coast.question,
        dk.quiz.questions.mountain.question,
        dk.quiz.questions.hotdog.question,
        dk.quiz.questions.julefrokost.question,
        dk.quiz.questions.matchgirl.question,
        dk.quiz.questions.snake.question,
        dk.quiz.questions.smorrebrod.question,
        dk.quiz.questions.birthday25.question,
        dk.quiz.questions.fashion.question,
        dk.quiz.questions.rundetaarn.question,
        dk.quiz.questions.partner_lifecycle.question,
    )
}
