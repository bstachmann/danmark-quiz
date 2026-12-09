package dk.quiz.questions.birthday25

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "birthday25") {
    prompt = """
        # Turning 25 in Denmark

        ![Birthday cake with lit candles](cake.jpg)

        Birthdays in Denmark are usually full of cake, songs, and cheer—unless you reach your 25th birthday while still unmarried, when a famously messy tradition awaits.

        ## What is the traditional Danish prank for someone turning 25 while still single?
    """

    options {
        correct("Getting tied up and doused in cinnamon")
        option("Getting a Danish flag placed on the table")
        option("Having to sweep the town square in pajamas")
        option("Being thrown into the nearest harbor at midnight")
        option("Wearing a Viking helmet to work all day")
        option("Baking 25 pastries for every neighbor")
    }

    explanation = """
        ![Ground cinnamon powder and cinnamon stick](cinnamon.jpg)

        **Getting tied up and doused in cinnamon!** In Denmark, if you turn **25** and are still unmarried, friends traditionally tie you to a lamppost or chair, splash you with water (so it sticks), and cover you from head to toe in **cinnamon** (*kanel*).

        The tradition traces back centuries to traveling spice merchants who remained bachelors on the road—and if you're still single at **30**, you graduate to **black pepper** (*pebersvend* / *pebermø*)!

        *(Putting a small Danish flag on the table is a classic birthday custom in Denmark too—but that's only for school kids!)*
    """
}
