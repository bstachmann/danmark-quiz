package dk.quiz.questions.flag

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "flag") {
    prompt = """
        # Dannebrog

        ![The Danish national flag](dannebrog.svg)


        ## What is Dannebrog?
    """

    options {
        correct("The oldest state flag in world")
        option("A bery popular drink")
        option("The origninal name of the royal family")
    }

    explanation = """
        ![Dannebrog](dannebrog.svg)

        The flag is called **Dannebrog**, meaning *"Danish cloth"* or *"the flag of the Danes"*. According to legend, it fell from the sky during the Battle of Lindanise in Estonia on **June 15, 1219**.

        Recognized by Guinness World Records as the oldest continuously used national flag, Denmark's red banner with a white Nordic cross has inspired the flag designs of Sweden, Norway, Finland, and Iceland.

    """
}
