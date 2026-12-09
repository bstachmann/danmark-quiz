package dk.quiz.web

import dk.quiz.model.Question
import io.ktor.http.*
import org.commonmark.node.Image
import org.commonmark.node.Node
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer

object MarkdownRenderer {
    private val parser: Parser = Parser.builder().build()

    fun render(markdown: String, questionId: String): String {
        if (markdown.isBlank()) return ""
        val document = parser.parse(markdown)
        val renderer = HtmlRenderer.builder()
            .escapeHtml(true)
            .sanitizeUrls(true)
            .attributeProviderFactory {
                AttributeProvider { node: Node, _: String, attributes: MutableMap<String, String> ->
                    if (node is Image) {
                        val src = attributes["src"]
                        if (src != null) {
                            attributes["src"] = resolveAssetUrl(questionId, src)
                        }
                        attributes["loading"] = "lazy"
                        attributes["class"] = "md-image"
                    }
                }
            }
            .build()
        return renderer.render(document).trim()
    }

    fun resolveAssetUrl(questionId: String, rawPath: String): String {
        val trimmed = rawPath.trim()
        if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("/") ||
            trimmed.startsWith("data:", ignoreCase = true)
        ) {
            return trimmed
        }
        val normalized = trimmed.removePrefix("./")
        val encodedSegments = normalized.split("/")
            .filter { it.isNotEmpty() && it != "." }
            .joinToString("/") { it.encodeURLPathPart() }
        return "/api/questions/${questionId.encodeURLPathPart()}/assets/$encodedSegments"
    }

    fun loadQuestionAsset(
        question: Question,
        relativePath: String,
        classLoader: ClassLoader,
    ): Pair<ByteArray, ContentType>? {
        val sanitized = relativePath.trim().removePrefix("/")
        if (
            sanitized.isEmpty() ||
            sanitized.contains("..") ||
            sanitized.contains("\\") ||
            question.assetPackage.isBlank()
        ) {
            return null
        }
        val resourcePath = "${question.assetPackage.replace('.', '/')}/$sanitized"
        val bytes = classLoader.getResourceAsStream(resourcePath)?.use { it.readBytes() }
            ?: return null
        return bytes to contentTypeForFile(sanitized)
    }

    private fun contentTypeForFile(fileName: String): ContentType =
        when (fileName.substringAfterLast('.', "").lowercase()) {
            "png" -> ContentType.Image.PNG
            "jpg", "jpeg" -> ContentType.Image.JPEG
            "svg" -> ContentType.Image.SVG
            "gif" -> ContentType.Image.GIF
            "webp" -> ContentType("image", "webp")
            else -> ContentType.Application.OctetStream
        }
}
