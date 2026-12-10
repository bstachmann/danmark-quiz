package dk.quiz.questions.fashion

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "fashion") {
    prompt = """
        # Danish Historical Fashion

        ![Viking Ship Museum on Roskilde Fjord](viking_museum.jpg)

        From the **Bronze Age to the Renaissance**, Danish history is packed with surprisingly bold fashion choices—and one very famous pop-culture myth.

        ## Which of these did Danes in the past **NOT** wear?
    """

    options {
        correct("Horned Viking helmets")
        option("Mini-skirts")
        option("Golden noses")
        option("Dark eye makeup (men included)")
    }

    explanation = """
        ![Real 10th-century Viking iron helmet (Gjermundbu helmet)](viking_helmet_real.jpg) ![Josef Niering as Hunding wearing a horned helmet in Wagner's 1876 Bayreuth Die Walküre](viking_helmet_wagner.jpg)

        *Left: the real 10th-century Gjermundbu iron Viking helmet. Right: Josef Niering as Hunding in Wagner's 1876 Bayreuth production of Die Walküre.*

        **Horned Viking helmets!** Real Viking warriors wore practical rounded iron helmets—the iconic horns were largely a **19th-century** invention popularized by Romantic artists and the 1876 costumes for Wagner's *Ring* operas.

        The other three really happened in Denmark:
        - **Mini-skirts**: The Bronze Age **Egtved Girl** (~1370 BC) was discovered wearing a short woven cord mini-skirt.
        - **A golden nose**: Astronomer **Tycho Brahe** lost the bridge of his nose in a 1566 duel and wore a prosthetic nose (reportedly gold and silver for special occasions, and brass for everyday wear).
        - **Dark eye makeup**: A 10th-century visitor to the Danish Viking town of Hedeby remarked that both men and women wore dark eyeliner.

        ![Reconstruction of the Bronze Age Egtved Girl outfit](egtved.jpg)
    """
}
