package dk.quiz.questions.q02_flag

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q02-flag") {
    title = "The Danish Flag"
    prompt = "What is the traditional name of the Danish national flag?"

    options {
        correct("Dannebrog")
        option("Nordstjernen")
        option("Tre Kroner")
        option("Dannevirke")
    }
}
