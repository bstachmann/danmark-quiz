package dk.quiz.questions.queen

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "queen") {
    prompt = """
        # Margrethe II

        ![Queen Margrethe II waving from Copenhagen City Hall](margrethe.jpg)

        The former Danish queen is famous not only for being a chain smoker, but also for some unusual creative pursuits for a monarch.

        ## What else was she famous for?
    """

    options {
        correct("Designing sets for ballet, theatre, and movies")
        option("Inventing recipes, especially the popular Danish brown sauce")
        option("Hosting a podcast with Danish celebrities")
        option("Selling cookies on OTTO Marketplace")
    }

    explanation = """
        ![The Royal Danish Theatre in Copenhagen](royal_theatre.jpg)

        Queen **Margrethe II** studied ballet as a child and went on to design sets and costumes for numerous Danish ballets, theatre productions, and films—including the 2023 Netflix film *Ehrengard*.

        She is also an accomplished visual artist who illustrated the Danish edition of Tolkien's *The Lord of the Rings*!
    """
}
