package dk.quiz.questions.matchgirl

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "matchgirl") {
    prompt = """
        # A Danish Christmas Fairy Tale

        ![Snowy winter day in Copenhagen](copenhagen_winter.jpg)

        Statistically, the Danes are among the happiest people in the world.

        ## What is one of the most popular Danish Christmas tales about?
    """

    options {
        correct("A little girl freezing to death on a winter night")
        option("A greedy merchant getting visited by three ghosts")
        option("A wicked baker trapping naughty children inside a gingerbread oven")
        option("A cursed nutcracker dragging a prince into the icy underworld")
        option("A lonely clockmaker turning villagers into wind-up toys")
    }

    explanation = """
        ![Vintage illustration of The Little Match Girl](matchgirl.jpg)

        **A little girl freezing to death on a winter night!** Published in 1845 by Hans Christian Andersen, ***The Little Match Girl*** (*Den lille Pige med Svovlstikkerne*) follows a poor child trying to sell matches on a freezing New Year's Eve. She lights her remaining matches one by one for warmth—seeing visions of a roast goose, a glowing Christmas tree, and her late grandmother—before freezing to death by morning.

        But then the Finns said, *"Hold my antidepressants"*, and Aki Kaurismäki made an even bleaker 1990 movie: ***The Match Factory Girl***.

        *(The greedy merchant visited by three ghosts is Charles Dickens's **A Christmas Carol**, published two years earlier in 1843!)*
    """
}
