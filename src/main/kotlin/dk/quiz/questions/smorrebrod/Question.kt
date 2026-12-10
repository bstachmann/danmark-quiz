package dk.quiz.questions.smorrebrod

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "smorrebrod") {
    prompt = """
        # The Letter Ø

        ![The Danish letter Ø](letter_o.svg) ![The Swedish Chef from The Muppet Show](swedish_chef.png)

        Danish loves the letter **ø**—especially in its traditional cuisine. One classic Danish dish even became famous far beyond Denmark thanks to a rather chaotic Swedish cook.

        ## Which Danish food was made popular by a **Swedish cook**?
    """

    options {
        correct("Smørrebrød")
        option("Rødgrød")
        option("Øllebrød")
    }

    explanation = """
        ![Traditional Danish Smørrebrød in Copenhagen](smorrebrod.jpg)

        **Smørrebrød!** The chaotic **Swedish Chef** from ***The Muppet Show*** famously chanted *"Smørrebrød, smørrebrød, røm pøm pøm pøm!"* (especially iconic in the German version of the show)—putting Denmark's signature open-faced rye bread sandwich on the pop-culture map, despite supposedly being Swedish!

        - **Smørrebrød** (*"buttered bread"*): traditional open-faced dark rye bread loaded with toppings.
        - **Rød grød** (*rødgrød med fløde*): red berry pudding with cream, also Denmark's most notorious pronunciation test.
        - **Øllebrød**: a hearty traditional porridge made from rye bread and dark beer (*øl*).
    """
}
