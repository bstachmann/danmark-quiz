package dk.quiz.questions.q04_mermaid

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q04-mermaid") {
    title = "Copenhagen Landmark"
    prompt = "Which Hans Christian Andersen fairy tale inspired the famous bronze statue in Copenhagen's harbor?"

    options {
        option("The Ugly Duckling")
        correct("The Little Mermaid")
        option("Thumbelina")
        option("The Snow Queen")
        option("The Steadfast Tin Soldier")
    }
}
