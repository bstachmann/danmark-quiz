package dk.quiz.questions.`010_capital`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "010-capital") {
    prompt = """
        # Capital City

        Denmark is a coastal kingdom dotted with lively harbor cities—from Viking trading towns on fjords to modern hubs of Nordic design and cycling culture.

        ## What is the capital city of Denmark?
    """

    options {
        option("Aarhus", "aarhus.jpg")
        correct("Copenhagen", "copenhagen.jpg")
        option("Odense", "odense.jpg")
        option("Aalborg", "aalborg.jpg")
        option("Roskilde", "roskilde.jpg")
    }

    explanation = """
        ![Nyhavn harbor in Copenhagen](copenhagen.jpg)

        **Copenhagen** (*København*) has been the capital of Denmark since the 15th century. Located on the islands of Zealand and Amager, its name originally meant *"Merchants' Harbour"*.
    """
}
