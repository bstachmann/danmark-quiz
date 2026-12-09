package dk.quiz.questions.size

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "size") {
    prompt = """
        # Size Comparison

        On a typical map of Europe, Denmark looks like a small neighbor perched right on top of Germany—yet appearances can be deceiving.

        ## How much bigger is Denmark than Germany?
    """

    options {
        correct("6x")
        option("3x")
        option("1.5x")
        option("0.5x (smaller)")
        option("0.12x (much smaller)")
    }

    explanation = """
        The **Kingdom of Denmark** is about **6 times bigger** than Germany (**~2.21 million km²** vs. **~358,000 km²**)!

        While mainland Denmark is only about **43,000 km²** (roughly 1/8 the size of Germany), the Kingdom of Denmark also includes the Faroe Islands (~1,400 km²) and **Greenland** (~2.17 million km²)—the world's largest island.
    """
}
