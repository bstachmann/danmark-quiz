package dk.quiz.questions.queen

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "queen") {
    prompt = """
        # Margarethe II

        The former danish queen is famous not only for being a chain smoker,
        but also famous for some unusual activities for a monarch.

        ## What was she famous for?
    """

    options {
        correct("Designing sets for ballet, theatre and moingvies")
        option("Inventing recipes, esp. the popular danish brown sauce.")
        option("Hosting a podcast with danish celebrites")
        option("Selling cookies on OTTO Marketplace")
    }

    explanation = """
        She learned ballet dancing as a child
        and designe sets and costumes

    """
}
