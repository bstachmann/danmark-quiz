package dk.quiz.questions.rundetaarn

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "rundetaarn") {
    prompt = """
        # Rundetaarn

        ![Rundetaarn (The Round Tower) in Copenhagen](exterior.jpg)

        Built in central Copenhagen by King Christian IV in 1642, **Rundetaarn** (*the Round Tower*) is one of Denmark's most famous landmarks.

        ## What's in this tower?
    """

    options {
        correct("A brick-paved road")
        option("The king's treasures")
        option("A prison for traitors")
    }

    explanation = """
        ![The brick-paved spiral ramp inside Rundetaarn](interior.jpg)

        **A brick-paved road spiraling upwards!** Instead of stairs, **Rundetaarn** features an equestrian spiral ramp (*Sneglegangen*, "the snail walk") paved with bricks laid on edge—not cobblestones—winding **7.3 turns** (about **281 m** along the outer wall) up to the viewing platform **34.8 m** above the street.

        Built by King **Christian IV** and completed in **1642** as Europe's oldest functioning astronomical observatory, the ramp allowed horse-drawn carriages to haul heavy books and instruments up to the university library hall and observatory. In **1716**, Russian Tsar **Peter the Great** famously rode up on horseback while Tsarina Catherine I followed behind in a carriage!

        *(Denmark's royal treasures—the Crown Jewels—are actually kept nearby at **Rosenborg Castle**, and Rundetaarn was never a prison.)*
    """
}
