package dk.quiz.questions.capital

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "capital") {
    prompt = """
        # Capital City

        ![Copenhagen](copenhagen.jpg)

        The Danes don't actually call it Copenhagen.

        ## What is the correct spelling of Copenhagen in Danish?
    """

    options {
        correct("København")
        option("Hagencop")
        option("Köbenhavn")
        option("K\\\\u2205benhavn")
        option("Köbenhafen")
        option("Hagencøpen")
    }

    explanation = """
        ![Nyhavn harbor in Copenhagen](copenhagen.jpg)

        **København** is the correct Danish spelling—originally from *Købmændenes Havn* (*"Merchants' Harbour"*).

        *(Watch out for the trick option `K∅benhavn`, which uses the mathematical empty-set symbol `∅` instead of the Danish letter `ø`!)*
    """
}
