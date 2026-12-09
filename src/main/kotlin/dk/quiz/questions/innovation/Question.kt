package dk.quiz.questions.innovation

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "innovation") {
    prompt = """
        # Innovation
        ## Wich was **not** invented in by danes?
    """

    options {
        correct("Dynamite")
        option("LEGO")
        option("C++")
        option("Thermostatic radiator valve")
        option("Ozempic")
    }

    explanation = """
        ![Interlocking plastic bricks](bricks.jpg)

        Danish football fans sing: "We are danish dynamite"
        but, **Dynamite is swedish**: Chemist Alfred Nobel stabilized volatile nitroglycerin by mixing it with kieselguhr, making mining and tunnelling far safer.
        
        In 1932, master carpenter Ole Kirk Christiansen began crafting wooden toys.
        **LEGO** comes from the Danish phrase ***"leg godt"***, meaning *"play well"*. 

        The thermostatic radiator valve really is a Danish invention. It was invented in 1943 by Mads Clausen, founder of the Danish company Danfoss in Nordborg (on the island of Als).

        **C++** was created in 1979 by Danish computer scientist Bjarne Stroustrup (born in Aarhus), who originally called it *"C with Classes"* before it grew into one of the world's most widely used programming languages.

        **Ozempic** (semaglutide) was developed by the Danish pharmaceutical company Novo Nordisk, headquartered near Copenhagen, originally to treat type 2 diabetes.
    """
}
