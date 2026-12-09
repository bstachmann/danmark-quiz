package dk.quiz.questions.mountain

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "mountain") {
    prompt = """
        # Denmark's Highest Peak

        ![Danish countryside landscape](countryside.jpg)

        Denmark is famously flat and a paradise for cyclists—even its tallest "mountain" barely requires shifting gears.

        ## How high is the highest natural point in European Denmark (excluding Greenland)?
    """

    options {
        correct("~171 m")
        option("~78 m")
        option("~342 m")
        option("~615 m")
        option("~1,120 m")
    }

    explanation = """
        ![Møllehøj, Denmark's highest natural point](mollehoj.jpg)

        Denmark's highest natural point is **Møllehøj** at **170.86 m** above sea level!

        Surprisingly, the title of "highest mountain in Denmark" has **changed several times in the past due to measurement problems**:
        - Until 1847, **Himmelbjerget** (*"Sky Mountain"*, 147 m) was mistakenly believed to be the tallest.
        - Later, **Ejer Bavnehøj** (170.35 m) and **Yding Skovhøj** (170.77 m natural height, or 172.54 m including a Bronze Age burial mound on top) held the title.
        - Only in **2005** did precise new measurements confirm that **Møllehøj** beats Yding Skovhøj by just **9 centimeters**!
    """
}
