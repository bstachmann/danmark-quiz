package dk.quiz.questions.flag

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "flag") {
    prompt = """
        # Dannebrog

        You will hear the word **Dannebrog** everywhere in Denmark—at birthdays, national holidays, and sporting events.

        ## What is Dannebrog?
    """

    options {
        correct("The oldest state flag in the world")
        option("A very popular drink")
        option("The original name of the royal family")
    }

    explanation = """
        ![Dannebrog](dannebrog.svg)

        **Dannebrog** is the traditional name of the Danish national flag, meaning *"Danish cloth"* or *"the flag of the Danes"*. According to legend, it fell from the sky during the Battle of Lindanise in Estonia on **June 15, 1219**.

        Recognized by Guinness World Records as the oldest continuously used national flag, Denmark's red banner with a white Nordic cross inspired the flag designs of Sweden, Norway, Finland, and Iceland.
    """
}
