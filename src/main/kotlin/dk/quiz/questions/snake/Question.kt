package dk.quiz.questions.snake

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "snake") {
    prompt = """
        # Danish Snakes

        ![Illustration of snakes in grass](snakes.jpg)

        Denmark's northern climate isn't famous for reptiles, yet several well-known snakes call the country home.

        ## Which kind of snake is **NOT** native to Denmark?
    """

    options {
        correct("Python molurus")
        option("Natrix natrix")
        option("Cykelslangen")
    }

    explanation = """
        ![Cykelslangen bicycle bridge in Copenhagen](cykelslangen.jpg)

        ***Python molurus*** (the **Indian python**) is a large constrictor native to South Asia—not Denmark!

        - ***Natrix natrix*** (the **grass snake**, Danish *snog*) is a harmless snake native to Denmark.
        - **Cykelslangen** (*"The Bicycle Snake"*) is Copenhagen's iconic 220-meter-long, bright orange elevated cycling bridge winding high above the harbor at Fisketorvet—exclusively native to Denmark since 2014!
    """
}
