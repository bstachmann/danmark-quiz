package dk.quiz.questions.coast

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "coast") {
    prompt = """
        # Never Far from the Sea

        Mainland Denmark consists of the Jutland peninsula and more than 400 islands, giving the country over 7,300 km of coastline.

        ## In the European part of Denmark, what is the furthest distance you can be from the coast?
    """

    options {
        correct("~52 km")
        option("~18 km")
        option("~110 km")
        option("~185 km")
        option("~260 km")
    }

    explanation = """
        No matter where you stand in European Denmark, you are never more than **52 km** (about 32 miles) from the sea!

        The most inland spot lies in **central Jutland**. Thanks to the narrow peninsula, deep fjords, and hundreds of islands, the coast is always less than an hour's drive away.
    """
}
