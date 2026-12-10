package dk.quiz.questions.innovation

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "innovation") {
    prompt = """
        # Innovation

        ## Which of these was **NOT** invented by Danes?
    """

    options {
        correct("Dynamite")
        option("LEGO")
        option("C++")
        option("Thermostatic radiator valve")
        option("Ozempic")
    }

    explanation = """
        - ![Nobels Extradynamit crate label](dynamite.jpg) **Dynamite**: Danish football fans sing *"We are Danish dynamite"*, but **dynamite is Swedish**—Swedish chemist Alfred Nobel patented it in 1867 after stabilizing volatile nitroglycerin with kieselguhr, making mining and tunneling far safer.
        - ![Colorful LEGO bricks](lego.jpg) **LEGO**: In 1932, master carpenter Ole Kirk Christiansen began crafting wooden toys in Billund. **LEGO** comes from the Danish phrase ***"leg godt"***, meaning *"play well"*.
        - ![Danfoss thermostatic radiator valve](radiator_valve.jpg) **Thermostatic radiator valve**: Really a Danish invention—created in 1943 by Mads Clausen, founder of Danfoss in Nordborg (on the island of Als).
        - ![Bjarne Stroustrup, creator of C++](cpp.jpg) **C++**: Created in 1979 by Danish computer scientist Bjarne Stroustrup (born in Aarhus), who originally called it *"C with Classes"* before it grew into one of the world's most widely used programming languages.
        - ![Ozempic injection pen](ozempic.jpg) **Ozempic**: Semaglutide was developed by the Danish pharmaceutical company Novo Nordisk, headquartered near Copenhagen, originally to treat type 2 diabetes.
    """
}
