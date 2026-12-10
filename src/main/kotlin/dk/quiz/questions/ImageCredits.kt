package dk.quiz.questions

data class ImageCredit(
    val questionId: String,
    val fileName: String,
    val title: String,
    val author: String,
    val license: String,
    val licenseUrl: String? = null,
    val sourceName: String = "Wikimedia Commons",
    val sourceUrl: String? = null,
)

/**
 * Central Creative Commons / attribution registry for all images used in quiz questions.
 * Every image referenced in any question prompt, explanation, or option should have an entry here.
 */
object ImageCredits {
    val all: List<ImageCredit> = listOf(
        // capital
        ImageCredit(
            questionId = "capital",
            fileName = "copenhagen.jpg",
            title = "Nyhavn Houses and Boats, Copenhagen",
            author = "OleNeitzel",
            license = "CC BY 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Nyhavn_houses_and_boats.jpg",
        ),

        // flag
        ImageCredit(
            questionId = "flag",
            fileName = "dannebrog.svg",
            title = "Flag of Denmark (Dannebrog)",
            author = "Danmark Quiz (SVG vector)",
            license = "Public Domain",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),

        // queen
        ImageCredit(
            questionId = "queen",
            fileName = "margrethe.jpg",
            title = "Margrethe II of Denmark 75 years – Rådhuspladsen",
            author = "Leif Jørgensen",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Margrethe_II_of_Denmark_75_years_-_R%C3%A5dhuspladsen_02.jpg",
        ),
        ImageCredit(
            questionId = "queen",
            fileName = "royal_theatre.jpg",
            title = "Det Kongelige Teater (Royal Danish Theatre), 1889",
            author = "Peter Lorents Fangel",
            license = "Public Domain",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Det_Kongelige_Teater,_1889.jpg",
        ),

        // innovation
        ImageCredit(
            questionId = "innovation",
            fileName = "dynamite.jpg",
            title = "Nobels Extradynamit Package Label (1938, Nobel Museum, Karlskoga)",
            author = "Tomas er",
            license = "CC BY-SA 3.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/3.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Nobels_Extradynamit_label.jpg",
        ),
        ImageCredit(
            questionId = "innovation",
            fileName = "lego.jpg",
            title = "Lego Color Bricks",
            author = "Alan Chia",
            license = "CC BY-SA 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Lego_Color_Bricks.jpg",
        ),
        ImageCredit(
            questionId = "innovation",
            fileName = "radiator_valve.jpg",
            title = "Danfoss Thermostatic Radiator Valve",
            author = "Santeri Viinamäki",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Danfoss_thermostatic_radiator_valve.jpg",
        ),
        ImageCredit(
            questionId = "innovation",
            fileName = "cpp.jpg",
            title = "Bjarne Stroustrup (2013)",
            author = "Victor Zavyalov / ICPCNews",
            license = "CC BY 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Bjarne_Stroustrup_(2013).jpg",
        ),
        ImageCredit(
            questionId = "innovation",
            fileName = "ozempic.jpg",
            title = "Ozempic 3ml Pre-filled Injection Pen",
            author = "HualinXMN",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Ozempic%C2%AE_3ml.jpg",
        ),

        // mermaid
        ImageCredit(
            questionId = "mermaid",
            fileName = "harbor.jpg",
            title = "Copenhagen Harbor Shoreline (Illustration)",
            author = "Danmark Quiz (AI-generated illustration)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),
        ImageCredit(
            questionId = "mermaid",
            fileName = "statue.jpg",
            title = "The Little Mermaid Statue from Copenhagen Harbor",
            author = "Gary Todd",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Expo_2010_Denmark_Pavilion-_Little_Mermaid_Statue_from_Copenhagen_Harbor_01.jpg",
        ),

        // currency
        ImageCredit(
            questionId = "currency",
            fileName = "coins.jpg",
            title = "Scandinavian Coins with Center Hole (Illustration)",
            author = "Danmark Quiz (AI-generated illustration)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),

        // size
        ImageCredit(
            questionId = "size",
            fileName = "denmark_perspective.jpg",
            title = "A Danish Perspective (ISS Satellite View)",
            author = "NASA",
            license = "Public Domain",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:A_Danish_Perspective.jpg",
        ),
        ImageCredit(
            questionId = "size",
            fileName = "greenland.jpg",
            title = "Iceberg in the Ilulissat Icefjord, Greenland",
            author = "Christoph Strässler",
            license = "CC BY-SA 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Iceberg_in_the_Ilulissat_Icefjord,_Greenland_(54066377302).jpg",
        ),

        // coast
        ImageCredit(
            questionId = "coast",
            fileName = "skagen_beach.jpg",
            title = "Lifeguard Hut at Summer Beach, Skagen, Denmark",
            author = "Ciara Ní Riain",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Lifeguard_hut_beach_Summer_Skagen_Denmark.jpg",
        ),
        ImageCredit(
            questionId = "coast",
            fileName = "rubjerg_knude.jpg",
            title = "Rubjerg Knude Fyr, Hjørring, Denmark",
            author = "Ansgar Koreng",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Rubjerg_Knude_Fyr,_Hj%C3%B8rring,_Denmark,_1807072231,_ako.jpg",
        ),

        // mountain
        ImageCredit(
            questionId = "mountain",
            fileName = "countryside.jpg",
            title = "Bjerre Windmill, Stenderup, Denmark Landscape",
            author = "Giuseppe Milo",
            license = "CC BY 3.0",
            licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Bjerre_Windmill_Stenderup_Denmark_Landscape_Photography_(108270769).jpeg",
        ),
        ImageCredit(
            questionId = "mountain",
            fileName = "mollehoj.jpg",
            title = "Møllehøj viewed from Ejer Bavnehøj",
            author = "JMiall",
            license = "CC BY-SA 3.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/3.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:M%C3%B8lleh%C3%B8j_from_Ejer_Bavneh%C3%B8j.jpg",
        ),

        // hotdog
        ImageCredit(
            questionId = "hotdog",
            fileName = "plain_hotdog.jpg",
            title = "Plain Hot Dog (Bread and Sausage Only)",
            author = "Danmark Quiz (AI-generated illustration)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),
        ImageCredit(
            questionId = "hotdog",
            fileName = "danish_hotdog.jpg",
            title = "Danish Hot Dog and Beer at Copenhagen Airport",
            author = "Ypsilon",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Danish_hot_dog_and_beer_at_Copenhagen_Airport.JPG",
        ),

        // julefrokost
        ImageCredit(
            questionId = "julefrokost",
            fileName = "table.jpg",
            title = "Scandinavian Christmas Buffet Table (Julbord)",
            author = "David Castor (User:dcastor)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Privat_julbord.JPG",
        ),
        ImageCredit(
            questionId = "julefrokost",
            fileName = "snaps.jpg",
            title = "Snaps at a Festive Dinner",
            author = "JIP",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Snaps_at_a_sittning.jpg",
        ),

        // matchgirl
        ImageCredit(
            questionId = "matchgirl",
            fileName = "copenhagen_winter.jpg",
            title = "Biking in the Snow, Copenhagen",
            author = "Kristoffer Trolle",
            license = "CC BY 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Biking_in_the_Snow,_Copenhagen_(50975670647).jpg",
        ),
        ImageCredit(
            questionId = "matchgirl",
            fileName = "matchgirl.jpg",
            title = "The Little Match Girl (Illustration)",
            author = "Anne Anderson",
            license = "Public Domain",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Little_Match_Girl_-_Anne_Anderson.jpg",
        ),

        // snake
        ImageCredit(
            questionId = "snake",
            fileName = "snakes.jpg",
            title = "Snakes in Grass (Illustration)",
            author = "Danmark Quiz (AI-generated illustration)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),
        ImageCredit(
            questionId = "snake",
            fileName = "cykelslangen.jpg",
            title = "Cykelslangen (The Bicycle Snake), Copenhagen",
            author = "kallerna",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Cykelslangen_2026_3.jpg",
        ),

        // smorrebrod
        ImageCredit(
            questionId = "smorrebrod",
            fileName = "letter_o.svg",
            title = "The Danish Letter Ø",
            author = "Danmark Quiz (SVG graphic)",
            license = "CC0 1.0",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sourceName = "Danmark Quiz",
        ),
        ImageCredit(
            questionId = "smorrebrod",
            fileName = "swedish_chef.png",
            title = "The Swedish Chef (The Muppets)",
            author = "The Muppets Studio",
            license = "CC BY 3.0",
            licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Swedish_Chef.png",
        ),
        ImageCredit(
            questionId = "smorrebrod",
            fileName = "smorrebrod.jpg",
            title = "Smørrebrød in Copenhagen",
            author = "Kritzolina",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Sm%C3%B8rrebr%C3%B8d_in_Copenhagen_01.jpg",
        ),

        // birthday25
        ImageCredit(
            questionId = "birthday25",
            fileName = "cake.jpg",
            title = "Birthday Cake with Candles",
            author = "Francesca Cesa Bianchi",
            license = "CC BY-SA 3.0 IT",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/3.0/it/deed.en",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Italy_-_birthday_cake_with_candles_3.jpg",
        ),
        ImageCredit(
            questionId = "birthday25",
            fileName = "cinnamon.jpg",
            title = "Ground Cinnamon Powder and a Cinnamon Stick",
            author = "formulatehealth",
            license = "CC BY 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Ground_Cinnamon_Powder_and_a_Cinnamon_Stick.jpg",
        ),

        // fashion
        ImageCredit(
            questionId = "fashion",
            fileName = "viking_museum.jpg",
            title = "View of Viking Ship Museum from Roskilde Fjord",
            author = "Jami430",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:View_of_Viking_Ship_Museum_from_Roskilde_Fjord.jpg",
        ),
        ImageCredit(
            questionId = "fashion",
            fileName = "egtved.jpg",
            title = "Egtvedpigen (Egtved Girl Reconstruction)",
            author = "Nationalmuseet – The National Museum of Denmark",
            license = "CC BY-SA 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Egtvedpigen_(5084657688).jpg",
        ),
        ImageCredit(
            questionId = "fashion",
            fileName = "viking_helmet_real.jpg",
            title = "Gjermundbu Viking Helmet (Museum of Cultural History, Oslo)",
            author = "Petter Ulleland",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Gjermundbuhjelmen_(1).jpg",
        ),
        ImageCredit(
            questionId = "fashion",
            fileName = "viking_helmet_wagner.jpg",
            title = "Josef Niering as Hunding in Wagner's Die Walküre (Bayreuth, 1876)",
            author = "Josef Albert (Costume design by Carl Emil Doepler)",
            license = "Public Domain",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Niering_%22Hunding%22_1876_-_DPLA_-_87f2bbcbb952221e77406ee07903911a_(page_1).jpg",
        ),

        // rundetaarn
        ImageCredit(
            questionId = "rundetaarn",
            fileName = "exterior.jpg",
            title = "Kopenhagen (DK), Runder Turm -- 2017 -- 1614",
            author = "Dietmar Rabich",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Kopenhagen_(DK),_Runder_Turm_--_2017_--_1614.jpg",
        ),
        ImageCredit(
            questionId = "rundetaarn",
            fileName = "interior.jpg",
            title = "The Round Tower (Rundetaarn) Spiral Ramp, Copenhagen",
            author = "Marek Ślusarczyk",
            license = "CC BY 3.0",
            licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:002_Copenhagen_landmark_-_The_Round_Tower_(Rundetaarn)_spiral_ramp.jpg",
        ),

        // partner-lifecycle
        ImageCredit(
            questionId = "partner-lifecycle",
            fileName = "orestad.jpg",
            title = "Ferring Building, Ørestad, Copenhagen",
            author = "News Oresund",
            license = "CC BY 2.0",
            licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Ferring_Neroport_Orestad_20100810_0179F_(8370660268).jpg",
        ),
    )

    fun find(questionId: String, fileName: String): ImageCredit? =
        all.firstOrNull { it.questionId == questionId && it.fileName == fileName }
}
