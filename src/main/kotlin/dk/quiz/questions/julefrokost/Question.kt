package dk.quiz.questions.julefrokost

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "julefrokost") {
    prompt = """
        # Julefrokost

        ![Traditional Scandinavian Christmas lunch table](table.jpg)

        Every December, Danish workplaces, clubs, and families gather for *julefrokost*—a traditional Christmas lunch with pickled herring, rye bread, roasted pork, and snaps (*akvavit*). On paper, it sounds completely wholesome and *hyggeligt*.

        ## What is the Danish Christmas tradition *julefrokost* infamously known for?
    """

    options {
        correct("Causing divorces")
        option("Quietly meditating over rice pudding")
        option("Mandatory 6 a.m. ice-bath meetings")
        option("Gifting coworkers live herring")
        option("Ending strictly at 3 p.m. with herbal tea")
    }

    explanation = """
        ![Snaps glasses at a festive gathering](snaps.jpg)

        **Causing divorces!** Despite literally translating to *"Christmas lunch"*, a Danish workplace *julefrokost* often starts at midday and rolls well into the early morning—fueled by strong Christmas beer (*julebryg*) and endless rounds of *snaps*.

        It has become so legendary for lowered inhibitions and awkward Monday mornings that Danish family lawyers famously call January **"divorce month"**.
    """
}
