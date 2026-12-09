package dk.quiz.questions.q01_capital

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q01-capital") {
    title = "Capital City"
    prompt = "What is the capital city of Denmark?"

    options {
        option("Aarhus")
        correct("Copenhagen")
        option("Odense")
        option("Aalborg")
        option("Roskilde")
    }
}
