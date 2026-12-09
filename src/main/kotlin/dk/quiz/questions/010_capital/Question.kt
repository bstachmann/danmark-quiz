package dk.quiz.questions.`010_capital`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "010-capital") {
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
