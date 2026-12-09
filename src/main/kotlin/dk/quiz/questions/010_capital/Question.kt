package dk.quiz.questions.`010_capital`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "010-capital") {
    prompt = """
        # Capital City

        ![Copenhagen](copenhagen.jpg)
        The danes don't actually call it Copenhagen.

        ## What is correct spelling for Copenhagen in Danish?
    """

    options {
        option("Hagencop")
        correct("København")
        option("Köbenhavn")
        option("K\\\\u2205benhavn")
        option("Köbenhafen")
        option("Hagencøp")
    }

    explanation = """
        ![Nyhavn harbor in Copenhagen](copenhagen.jpg)

        **"København** is correct.
    """
}
