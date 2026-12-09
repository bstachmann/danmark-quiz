package dk.quiz.questions.hotdog

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "hotdog") {
    prompt = """
        # Ristet Hotdog med det Hele

        ![Plain hot dog with bread and sausage only](plain_hotdog.jpg)

        Street-side *pølsevogne* (sausage wagons) have been a beloved part of Danish street food culture since 1921. Ordering a classic Danish hot dog *"med det hele"* (with everything) comes loaded with very specific toppings—quite different from a classic New York–style street dog.

        ## Which of these toppings does **NOT** belong on a traditional Danish hot dog?
    """

    options {
        correct("Sauerkraut")
        option("Remoulade")
        option("Crispy fried onions")
        option("Pickled cucumber slices")
        option("Raw diced onions")
    }

    explanation = """
        ![Danish hot dog med det hele](danish_hotdog.jpg)

        **Sauerkraut** belongs on a classic **New York–style** hot dog (typically topped with spicy brown mustard and sauerkraut or onion sauce)—not a traditional Danish one!

        A classic Danish hot dog *"med det hele"* ("with everything") comes loaded with **remoulade**, **ketchup**, **mustard**, **both raw and crispy fried onions** (*rå og ristede løg*), and sweet-and-sour **pickled cucumber slices** (*agurkesalat*).
    """
}
