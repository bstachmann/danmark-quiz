package dk.quiz.questions.`040_mermaid`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "040-mermaid") {
    title = "Copenhagen Landmark"
    prompt = """
        # Hans Christian Andersen's Fairytale Legacy

        ![Copenhagen harbor shoreline](harbor.jpg)

        Hans Christian Andersen is Denmark's most beloved author, whose 19th-century fairy tales have been translated into more than 125 languages. One of his stories inspired an iconic bronze sculpture perched on a rock at Copenhagen's Langelinie pier.

        ## Which Hans Christian Andersen fairy tale inspired the famous bronze statue in Copenhagen's harbor?
    """
    explanation = """
        ![Copenhagen harbor](harbor.jpg)

        **The Little Mermaid** (*Den lille Havfrue*) was sculpted by Edvard Eriksen and unveiled in **1913**, commissioned by Carlsberg brewer Carl Jacobsen after he saw a ballet adaptation of Andersen's 1837 fairy tale.
    """

    options {
        option("The Ugly Duckling")
        correct("The Little Mermaid")
        option("Thumbelina")
        option("The Snow Queen")
        option("The Steadfast Tin Soldier")
    }
}
