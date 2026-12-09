package dk.quiz.questions.q03_lego

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q03-lego") {
    title = "Famous Danish Toy"
    prompt = "Which world-famous interlocking brick toy was invented in Billund, Denmark?"

    options {
        option("Playmobil")
        option("Meccano")
        correct("LEGO")
        option("K'NEX")
        option("Lincoln Logs")
    }
}
