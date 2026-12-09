package dk.quiz.questions

import dk.quiz.model.Question

/**
 * Central registry of all quiz questions in presentation order.
 *
 * To add a new question:
 * 1. Create a new package under `dk.quiz.questions.<package_name>` (so future assets like images live alongside it).
 * 2. Define `val question = multipleChoiceQuestion(id = "...") { ... }` in `Question.kt`.
 * 3. Add it to [allQuestions] below.
 */
object QuizRegistry {
    val allQuestions: List<Question> = listOf(
        dk.quiz.questions.q01_capital.question,
        dk.quiz.questions.q02_flag.question,
        dk.quiz.questions.q03_lego.question,
        dk.quiz.questions.q04_mermaid.question,
        dk.quiz.questions.q05_currency.question,
    )
}
