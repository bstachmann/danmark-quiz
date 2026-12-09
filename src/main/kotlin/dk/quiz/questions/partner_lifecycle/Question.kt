package dk.quiz.questions.partner_lifecycle

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "partner-lifecycle") {
    prompt = """
        # Partner Lifecycle

        ![Modern business architecture in Ørestad, Copenhagen](orestad.jpg)

        ## Which one is Danish?
    """

    options {
        correct("Centrale Virksomhedsregister (CVR)")
        option("Kamer van Koophandel")
        option("Amtsgericht")
        option("Registro Mercantil")
    }

    explanation = """
        Just ask the Alexandra :)
    """
}
