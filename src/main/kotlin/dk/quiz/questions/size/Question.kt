package dk.quiz.questions.size

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "size") {
    prompt = """
        # Size Comparison

        ![Satellite view of mainland Denmark and Northern Germany](denmark_perspective.jpg)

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
        ![Iceberg in the Ilulissat Icefjord, Greenland](greenland.jpg)

        The **Kingdom of Denmark** is about **6 times bigger** than Germany (**~2.21 million km²** vs. **~358,000 km²**)!

        While mainland Denmark is only about **43,000 km²** (roughly 1/8 the size of Germany), the Kingdom of Denmark also includes the Faroe Islands (~1,400 km²) and **Greenland** (~2.17 million km²)—the world's largest island.

        If you're MAGA, then Denmark is lot smaller than Germany.
    """
}
