package dk.quiz.staticgen

import dk.quiz.engine.QuizEngine
import dk.quiz.model.MultipleChoiceQuestion
import dk.quiz.model.Question
import dk.quiz.questions.ImageCredit
import dk.quiz.questions.ImageCredits
import dk.quiz.questions.QuizRegistry
import dk.quiz.web.ImageLinkSpec
import dk.quiz.web.MarkdownRenderer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

data class StaticSiteReport(
    val outputDir: Path,
    val questionCount: Int,
    val creditCount: Int,
    val copiedImageCount: Int,
)

object StaticSiteGenerator {
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun generate(
        outputDir: Path,
        questions: List<Question> = QuizRegistry.allQuestions,
        credits: List<ImageCredit> = ImageCredits.all,
        classLoader: ClassLoader = StaticSiteGenerator::class.java.classLoader,
    ): StaticSiteReport {
        require(questions.isNotEmpty()) { "Quiz must contain at least one question" }

        Files.createDirectories(outputDir)
        val dataDir = outputDir.resolve("data")
        val assetsDir = outputDir.resolve("assets")
        Files.createDirectories(dataDir)
        Files.createDirectories(assetsDir)

        val questionsById = questions.associateBy { it.id }
        val creditsByKey = credits.associateBy { it.questionId to MarkdownRenderer.normalizeRelativePath(it.fileName) }

        fun buildImageLinkSpec(questionId: String, rawPath: String): ImageLinkSpec {
            val normalized = MarkdownRenderer.normalizeRelativePath(rawPath)
            val credit = creditsByKey[questionId to normalized]
            return if (credit != null) {
                val anchorId = MarkdownRenderer.creditAnchorId(credit.questionId, credit.fileName)
                ImageLinkSpec(
                    href = "credits.html#$anchorId",
                    title = "View image attribution: ${credit.title} — ${credit.author} (${credit.license})",
                )
            } else {
                ImageLinkSpec(
                    href = "credits.html",
                    title = "View image attributions",
                )
            }
        }

        val imagesToCopy = LinkedHashSet<Pair<Question, String>>()

        val staticQuestions = questions.mapIndexed { idx, question ->
            val promptImages = MarkdownRenderer.extractRelativeImagePaths(question.prompt)
            val explanationImages = MarkdownRenderer.extractRelativeImagePaths(question.explanation)

            val (optionDtos, optionImages, correctAnswers) = when (question) {
                is MultipleChoiceQuestion -> {
                    val dtos = question.options.mapIndexed { optIdx, opt ->
                        val normalizedOptImg = opt.image?.let { MarkdownRenderer.normalizeRelativePath(it) }
                        val optCredit = normalizedOptImg?.let { creditsByKey[question.id to it] }
                        if (normalizedOptImg != null) {
                            imagesToCopy += question to normalizedOptImg
                        }
                        StaticOptionDto(
                            index = optIdx,
                            text = opt.text,
                            imageUrl = normalizedOptImg?.let { MarkdownRenderer.resolveStaticAssetUrl(question.id, it) },
                            creditAnchor = optCredit?.let { MarkdownRenderer.creditAnchorId(it.questionId, it.fileName) },
                            creditTitle = optCredit?.let { "${it.title} — ${it.author} (${it.license})" },
                            isCorrect = opt.isCorrect,
                        )
                    }
                    val optImgs = question.options.mapNotNull { it.image?.let(MarkdownRenderer::normalizeRelativePath) }
                    val correct = question.options.filter { it.isCorrect }.map { it.text }
                    Triple(dtos, optImgs, correct)
                }
            }

            val allQuestionImagePaths = LinkedHashSet<String>().apply {
                addAll(promptImages)
                addAll(explanationImages)
                addAll(optionImages)
            }
            for (relPath in allQuestionImagePaths) {
                imagesToCopy += question to relPath
            }

            val promptHtml = MarkdownRenderer.render(
                markdown = question.prompt,
                questionId = question.id,
                assetUrlResolver = MarkdownRenderer::resolveStaticAssetUrl,
                imageLinkProvider = ::buildImageLinkSpec,
            )
            val explanationHtml = MarkdownRenderer.render(
                markdown = question.explanation,
                questionId = question.id,
                assetUrlResolver = MarkdownRenderer::resolveStaticAssetUrl,
                imageLinkProvider = ::buildImageLinkSpec,
            )

            val imageDtos = allQuestionImagePaths.map { relPath ->
                val credit = creditsByKey[question.id to relPath]
                StaticQuestionImageDto(
                    fileName = relPath,
                    imageUrl = MarkdownRenderer.resolveStaticAssetUrl(question.id, relPath),
                    creditAnchor = credit?.let { MarkdownRenderer.creditAnchorId(it.questionId, it.fileName) },
                )
            }

            StaticQuestionDto(
                id = question.id,
                index = idx,
                title = question.title,
                type = question.type,
                durationSeconds = question.durationSeconds,
                prompt = question.prompt,
                promptHtml = promptHtml,
                explanation = question.explanation,
                explanationHtml = explanationHtml,
                correctAnswers = correctAnswers,
                options = optionDtos,
                images = imageDtos,
            )
        }

        val staticCredits = credits.map { credit ->
            val normalizedFile = MarkdownRenderer.normalizeRelativePath(credit.fileName)
            val question = questionsById[credit.questionId]
            if (question != null) {
                imagesToCopy += question to normalizedFile
            }
            StaticImageCreditDto(
                anchorId = MarkdownRenderer.creditAnchorId(credit.questionId, normalizedFile),
                questionId = credit.questionId,
                questionTitle = question?.title ?: credit.questionId,
                fileName = normalizedFile,
                imageUrl = MarkdownRenderer.resolveStaticAssetUrl(credit.questionId, normalizedFile),
                title = credit.title,
                author = credit.author,
                license = credit.license,
                licenseUrl = credit.licenseUrl,
                sourceName = credit.sourceName,
                sourceUrl = credit.sourceUrl,
            )
        }

        // Copy all question image assets to assets/questions/<questionId>/<relativePath>
        var copiedImageCount = 0
        for ((question, relativePath) in imagesToCopy) {
            val loaded = MarkdownRenderer.loadQuestionAsset(question, relativePath, classLoader)
                ?: error("Missing image asset '$relativePath' for question '${question.id}' (package '${question.assetPackage}')")
            val targetPath = assetsDir
                .resolve("questions")
                .resolve(question.id)
                .resolve(relativePath)
                .normalize()
            check(targetPath.startsWith(assetsDir.normalize())) {
                "Refusing to write image asset outside assets directory: $relativePath"
            }
            Files.createDirectories(targetPath.parent)
            Files.write(targetPath, loaded.first)
            copiedImageCount++
        }

        // Copy shared stylesheet
        val sharedStyles = classLoader.getResourceAsStream("static/shared/styles.css")?.use { it.readBytes() }
            ?: error("Shared stylesheet static/shared/styles.css not found on classpath")
        Files.write(assetsDir.resolve("styles.css"), sharedStyles)

        // Write question metadata JSON
        val quizData = StaticQuizDataDto(
            title = "Danmark Quiz",
            defaultDurationSeconds = QuizEngine.DEFAULT_QUESTION_DURATION_SECONDS,
            totalQuestions = staticQuestions.size,
            quips = StaticQuizQuipsDto(
                correct = QuizEngine.DANISH_CORRECT_ANSWER_QUIPS,
                wrong = QuizEngine.DANISH_WRONG_ANSWER_QUIPS,
            ),
            questions = staticQuestions,
        )
        Files.writeString(dataDir.resolve("quiz.json"), prettyJson.encodeToString(quizData) + "\n")

        // Write image credits JSON
        Files.writeString(dataDir.resolve("credits.json"), prettyJson.encodeToString(staticCredits) + "\n")

        // Write static attribution HTML page
        Files.writeString(outputDir.resolve("credits.html"), renderCreditsHtml(staticCredits))

        // Add .nojekyll for GitHub Pages compatibility
        Files.writeString(outputDir.resolve(".nojekyll"), "")

        return StaticSiteReport(
            outputDir = outputDir,
            questionCount = staticQuestions.size,
            creditCount = staticCredits.size,
            copiedImageCount = copiedImageCount,
        )
    }

    internal fun renderCreditsHtml(credits: List<StaticImageCreditDto>): String = buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html lang=\"en\">")
        appendLine("<head>")
        appendLine("  <meta charset=\"UTF-8\" />")
        appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />")
        appendLine("  <title>Image Credits &amp; Licenses — Danmark Quiz</title>")
        appendLine("  <link rel=\"stylesheet\" href=\"assets/styles.css\" />")
        appendLine("  <link rel=\"stylesheet\" href=\"assets/static-quiz.css\" />")
        appendLine("</head>")
        appendLine("<body>")
        appendLine("  <header class=\"topbar\">")
        appendLine("    <div class=\"topbar-inner\">")
        appendLine("      <div class=\"brand\">")
        appendLine("        <span class=\"flag-badge\" aria-hidden=\"true\"></span>")
        appendLine("        <span>Danmark Quiz</span>")
        appendLine("        <span class=\"role-tag\">Credits</span>")
        appendLine("      </div>")
        appendLine("      <div class=\"header-meta\">")
        appendLine("        <a href=\"./\" class=\"btn btn-secondary\">← Back to Quiz</a>")
        appendLine("      </div>")
        appendLine("    </div>")
        appendLine("  </header>")
        appendLine()
        appendLine("  <main class=\"participant-container\">")
        appendLine("    <section class=\"card\">")
        appendLine("      <div class=\"card-header\">")
        appendLine("        <div>")
        appendLine("          <h1 class=\"card-title\">Image Credits &amp; Licenses</h1>")
        appendLine("          <p class=\"subtitle\">Attribution (BY) and licensing information for every image used in Danmark Quiz.</p>")
        appendLine("        </div>")
        appendLine("        <span id=\"credits-count-pill\" class=\"pill\">${credits.size} Images</span>")
        appendLine("      </div>")
        appendLine()
        appendLine("      <div id=\"credits-grid\" class=\"credits-grid\">")
        for (item in credits) {
            appendLine("        <article id=\"${escapeHtml(item.anchorId)}\" class=\"credit-card\" data-question-id=\"${escapeHtml(item.questionId)}\" data-file-name=\"${escapeHtml(item.fileName)}\">")
            appendLine("          <div class=\"credit-thumb-wrap\">")
            if (!item.sourceUrl.isNullOrBlank()) {
                appendLine("            <a class=\"credit-thumb-link\" href=\"${escapeHtml(item.sourceUrl)}\" target=\"_blank\" rel=\"noopener noreferrer\" title=\"Open original image source\">")
                appendLine("              <img class=\"credit-thumb\" src=\"${escapeHtml(item.imageUrl)}\" alt=\"${escapeHtml(item.title)}\" loading=\"lazy\" />")
                appendLine("            </a>")
            } else {
                appendLine("            <img class=\"credit-thumb\" src=\"${escapeHtml(item.imageUrl)}\" alt=\"${escapeHtml(item.title)}\" loading=\"lazy\" />")
            }
            appendLine("          </div>")
            appendLine("          <div class=\"credit-body\">")
            appendLine("            <div class=\"eyebrow\">${escapeHtml(item.questionTitle)}</div>")
            appendLine("            <h2 class=\"credit-title\">${escapeHtml(item.title)}</h2>")
            appendLine("            <p class=\"credit-meta\"><strong>By:</strong> ${escapeHtml(item.author)}</p>")
            append("            <p class=\"credit-meta\"><strong>License:</strong> ")
            if (!item.licenseUrl.isNullOrBlank()) {
                append("<a href=\"${escapeHtml(item.licenseUrl)}\" target=\"_blank\" rel=\"noopener noreferrer\">${escapeHtml(item.license)}</a>")
            } else {
                append(escapeHtml(item.license))
            }
            appendLine("</p>")
            append("            <p class=\"credit-meta\"><strong>Source:</strong> ")
            if (!item.sourceUrl.isNullOrBlank()) {
                append("<a href=\"${escapeHtml(item.sourceUrl)}\" target=\"_blank\" rel=\"noopener noreferrer\">${escapeHtml(item.sourceName)}</a>")
            } else {
                append(escapeHtml(item.sourceName))
            }
            appendLine("</p>")
            appendLine("          </div>")
            appendLine("        </article>")
        }
        appendLine("      </div>")
        appendLine("    </section>")
        appendLine("  </main>")
        appendLine()
        appendLine("  <footer class=\"site-footer\">")
        appendLine("    <a href=\"impressum.html\">Impressum &amp; Datenschutz</a>")
        appendLine("  </footer>")
        appendLine("</body>")
        appendLine("</html>")
    }

    private fun escapeHtml(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }
}

fun main(args: Array<String>) {
    var outputPath: Path? = null
    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--output", "-o" -> {
                require(i + 1 < args.size) { "Missing path argument after ${args[i]}" }
                outputPath = Path.of(args[i + 1])
                i += 2
            }
            else -> {
                if (outputPath == null) {
                    outputPath = Path.of(args[i])
                    i += 1
                } else {
                    error("Unexpected argument: ${args[i]}")
                }
            }
        }
    }
    val resolvedOutput = outputPath ?: Path.of("build/static-site")
    val report = StaticSiteGenerator.generate(resolvedOutput)
    println(
        "Generated static site data in ${report.outputDir.toAbsolutePath()}: " +
            "${report.questionCount} questions, ${report.creditCount} image credits, ${report.copiedImageCount} images.",
    )
}
