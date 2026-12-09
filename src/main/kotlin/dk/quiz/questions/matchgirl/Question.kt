package dk.quiz.questions.matchgirl

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "matchgirl") {
    prompt = """
        # A Danish Christmas Fairy Tale

        Before Disney softened classic fairy tales into cheerful musicals, 19th-century storyteller Hans Christian Andersen wrote winter stories that pulled zero emotional punches.

        ## What is one of H.C. Andersen's most famous Christmas tales about?
    """

    options {
        correct("A little girl freezing to death on a winter night")
        option("A greedy merchant getting visited by three ghosts")
        option("A wicked baker trapping naughty children inside a gingerbread oven")
        option("A cursed nutcracker dragging a prince into the icy underworld")
        option("A lonely clockmaker turning villagers into wind-up toys")
    }

    explanation = """
        **A little girl freezing to death on a winter night!** Published in 1845, ***The Little Match Girl*** (*Den lille Pige med Svovlstikkerne*) follows a poor child trying to sell matches on a freezing winter night. She lights her remaining matches one by one for warmth—seeing visions of a roast goose, a glowing Christmas tree, and her late grandmother—before freezing to death by morning.

        *(The greedy merchant visited by three ghosts is Charles Dickens's **A Christmas Carol**, published two years earlier in 1843!)*
    """
}
