package dk.quiz.questions.q05_currency

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q05-currency") {
    title = "Danish Currency"
    prompt = "What is the official currency of Denmark?"

    options {
        option("Euro")
        correct("Danish Krone")
        option("Danish Mark")
        option("Nordic Florin")
    }
}
