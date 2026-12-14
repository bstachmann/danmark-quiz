package dk.quiz.staticgen

import dk.quiz.questions.ImageCredits
import dk.quiz.questions.QuizRegistry
import kotlinx.serialization.json.Json
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StaticSiteGeneratorTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `generates complete static site data, images, and attribution links`() {
        val tempDir = Files.createTempDirectory("danmark-quiz-static-test")
        try {
            val report = StaticSiteGenerator.generate(tempDir)

            assertEquals(QuizRegistry.allQuestions.size, report.questionCount)
            assertEquals(ImageCredits.all.size, report.creditCount)
            assertTrue(report.copiedImageCount >= ImageCredits.all.size)

            val quizJsonPath = tempDir.resolve("data/quiz.json")
            val creditsJsonPath = tempDir.resolve("data/credits.json")
            val creditsHtmlPath = tempDir.resolve("credits.html")
            val stylesPath = tempDir.resolve("assets/styles.css")
            val noJekyllPath = tempDir.resolve(".nojekyll")

            assertTrue(Files.isRegularFile(quizJsonPath), "Expected data/quiz.json")
            assertTrue(Files.isRegularFile(creditsJsonPath), "Expected data/credits.json")
            assertTrue(Files.isRegularFile(creditsHtmlPath), "Expected credits.html")
            assertTrue(Files.isRegularFile(stylesPath), "Expected assets/styles.css")
            assertTrue(Files.isRegularFile(noJekyllPath), "Expected .nojekyll")

            val quizData = json.decodeFromString<StaticQuizDataDto>(Files.readString(quizJsonPath))
            val credits = json.decodeFromString<List<StaticImageCreditDto>>(Files.readString(creditsJsonPath))
            val creditsHtml = Files.readString(creditsHtmlPath)

            assertEquals(QuizRegistry.allQuestions.size, quizData.questions.size)
            assertEquals(ImageCredits.all.size, credits.size)
            assertTrue(quizData.quips.correct.isNotEmpty())
            assertTrue(quizData.quips.wrong.isNotEmpty())

            val creditAnchors = credits.map { it.anchorId }.toSet()
            assertEquals(credits.size, creditAnchors.size, "Credit anchor IDs must be unique")
            assertTrue(
                creditsHtml.contains("""href="impressum.html""""),
                "Expected credits.html to link to the Impressum & Datenschutz page",
            )

            // Every credit image exists on disk and appears with its anchor in credits.html
            for (credit in credits) {
                val imgPath = tempDir.resolve(credit.imageUrl)
                assertTrue(Files.isRegularFile(imgPath), "Expected copied image at ${credit.imageUrl}")
                assertTrue(
                    creditsHtml.contains("""id="${credit.anchorId}""""),
                    "Expected credits.html to contain anchor id ${credit.anchorId}",
                )
                assertTrue(
                    creditsHtml.contains("""src="${credit.imageUrl}""""),
                    "Expected credits.html to reference ${credit.imageUrl}",
                )
            }

            // Every question's images exist on disk, have attribution anchors, and are wrapped in clickable links
            for (question in quizData.questions) {
                for (img in question.images) {
                    val imgPath = tempDir.resolve(img.imageUrl)
                    assertTrue(
                        Files.isRegularFile(imgPath),
                        "Expected copied image for question ${question.id}: ${img.imageUrl}",
                    )
                    val anchor = img.creditAnchor
                    assertTrue(
                        anchor != null && anchor in creditAnchors,
                        "Expected credit anchor for ${question.id}/${img.fileName}",
                    )
                }

                // Every <img> in rendered HTML must be wrapped inside an attribution link to credits.html
                for (html in listOf(question.promptHtml, question.explanationHtml)) {
                    val imgCount = Regex("<img\\b").findAll(html).count()
                    val linkMatches = Regex("""<a\b[^>]*><img\b[^>]*></a>""").findAll(html).toList()
                    val validAttributionLinks = linkMatches.count { match ->
                        val snippet = match.value
                        snippet.contains("""href="credits.html#credit-""") &&
                            snippet.contains("""class="md-image-link"""")
                    }
                    assertEquals(
                        imgCount,
                        validAttributionLinks,
                        "Every rendered image in question '${question.id}' should be wrapped in an attribution link. HTML was:\n$html",
                    )
                }
            }
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
