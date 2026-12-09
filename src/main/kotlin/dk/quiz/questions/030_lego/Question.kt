package dk.quiz.questions.`030_lego`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "030-lego") {
    title = "Famous Danish Toy"
    prompt = """
        # From a Carpenter's Workshop to the World

        ![Colorful interlocking building bricks](bricks.jpg)

        In 1932, master carpenter Ole Kirk Christiansen began crafting wooden toys in the small town of Billund on the Jutland peninsula. Two decades later, his family company patented the modern interlocking plastic brick.

        ## Which world-famous interlocking brick toy was invented in Billund, Denmark?
    """
    explanation = """
        ![Interlocking plastic bricks](bricks.jpg)

        **LEGO** comes from the Danish phrase ***"leg godt"***, meaning *"play well"*. The company is still headquartered in Billund, right next to the original **LEGOLAND** park opened in 1968.
    """

    options {
        option("Playmobil")
        option("Meccano")
        correct("LEGO")
        option("K'NEX")
        option("Lincoln Logs")
    }
}
