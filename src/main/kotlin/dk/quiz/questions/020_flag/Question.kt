package dk.quiz.questions.`020_flag`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "020-flag") {
    title = "The Danish Flag"
    prompt = """
        # The Oldest State Flag in the World

        ![The Danish national flag](dannebrog.svg)

        Recognized by Guinness World Records as the oldest continuously used national flag, Denmark's red banner with a white Nordic cross has inspired the flag designs of Sweden, Norway, Finland, and Iceland.

        ## What is the traditional name of the Danish national flag?
    """
    explanation = """
        ![Dannebrog](dannebrog.svg)

        The flag is called **Dannebrog**, meaning *"Danish cloth"* or *"the flag of the Danes"*. According to legend, it fell from the sky during the Battle of Lindanise in Estonia on **June 15, 1219**.
    """

    options {
        correct("Dannebrog")
        option("Nordstjernen")
        option("Tre Kroner")
        option("Dannevirke")
    }
}
