package dk.quiz.questions.snake

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "snake") {
    prompt = """
        # Danish Snakes

        ![Danish forest habitat in Aarhus](forest.jpg)

        Denmark's northern climate isn't famous for reptiles, yet several well-known "snakes" call the country home—both in nature and in the capital.

        ## Which kind of snake is **NOT** native to Denmark?
    """

    options {
        correct("Kobberhoved")
        option("Snog")
        option("Hugorm")
        option("Cykelslangen")
    }

    explanation = """
        ![Cykelslangen bicycle bridge in Copenhagen](cykelslangen.jpg)

        **Kobberhoved** (*Copperhead*) is a venomous pit viper native to North America—not Denmark!

        - **Snog** (*grass snake*) and **Hugorm** (*European adder*) are Denmark's two native snake species.
        - **Cykelslangen** (*"The Bicycle Snake"*) is Copenhagen's iconic 220-meter-long, bright orange elevated cycling bridge winding high above the harbor at Fisketorvet—exclusively native to Denmark since 2014!
    """
}
