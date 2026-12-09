package dk.quiz.questions.`050_currency`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "050-currency") {
    title = "Danish Currency"
    prompt = """
        # Paying in Denmark

        ![Silver Danish coins with a center hole](coins.jpg)

        Although Denmark has been a member of the European Union since 1973, it negotiated an opt-out from adopting the Euro and continues to use its own national currency—famous for the small round holes punched through its silver-colored coins.

        ## What is the official currency of Denmark?
    """
    explanation = """
        ![Danish coins](coins.jpg)

        Denmark's official currency is the **Danish Krone** (`DKK`), subdivided into 100 *øre*. The name literally translates to **"crown"**, and the 1-, 2-, and 5-krone coins feature a distinctive center hole adorned with royal hearts and crowns.
    """

    options {
        option("Euro")
        correct("Danish Krone")
        option("Danish Mark")
        option("Nordic Florin")
    }
}
