package dk.quiz.web

import dk.quiz.model.Question
import io.ktor.http.*
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer

data class ImageLinkSpec(
    val href: String,
    val title: String? = null,
)

object MarkdownRenderer {
    private val parser: Parser = Parser.builder().build()

    fun render(markdown: String, questionId: String): String =
        render(
            markdown = markdown,
            questionId = questionId,
            assetUrlResolver = ::resolveAssetUrl,
            imageLinkProvider = null,
        )

    fun render(
        markdown: String,
        questionId: String,
        assetUrlResolver: (questionId: String, rawPath: String) -> String,
        imageLinkProvider: ((questionId: String, rawPath: String) -> ImageLinkSpec?)? = null,
    ): String {
        if (markdown.isBlank()) return ""
        val document = parser.parse(markdown)

        val attributionLinks = mutableSetOf<Link>()
        if (imageLinkProvider != null) {
            val imagesToWrap = mutableListOf<Pair<Image, ImageLinkSpec>>()
            document.accept(
                object : AbstractVisitor() {
                    override fun visit(image: Image) {
                        if (image.parent !is Link) {
                            val rawDestination = image.destination
                            if (!rawDestination.isNullOrBlank()) {
                                val spec = imageLinkProvider(questionId, rawDestination)
                                if (spec != null) {
                                    imagesToWrap += image to spec
                                }
                            }
                        }
                        visitChildren(image)
                    }
                },
            )
            for ((image, spec) in imagesToWrap) {
                val link = Link(spec.href, spec.title)
                image.insertBefore(link)
                link.appendChild(image)
                attributionLinks += link
            }
        }

        val renderer = HtmlRenderer.builder()
            .escapeHtml(true)
            .sanitizeUrls(true)
            .attributeProviderFactory {
                AttributeProvider { node: Node, _: String, attributes: MutableMap<String, String> ->
                    if (node is Image) {
                        val src = attributes["src"]
                        if (src != null) {
                            attributes["src"] = assetUrlResolver(questionId, src)
                        }
                        attributes["loading"] = "lazy"
                        attributes["class"] = "md-image"
                    } else if (node is Link && node in attributionLinks) {
                        attributes["class"] = "md-image-link"
                        attributes["target"] = "_blank"
                        attributes["rel"] = "noopener noreferrer"
                    }
                }
            }
            .build()
        return renderer.render(document).trim()
    }

    fun extractRelativeImagePaths(markdown: String): List<String> {
        if (markdown.isBlank()) return emptyList()
        val document = parser.parse(markdown)
        val paths = LinkedHashSet<String>()
        document.accept(
            object : AbstractVisitor() {
                override fun visit(image: Image) {
                    val raw = image.destination?.trim().orEmpty()
                    if (raw.isNotEmpty() && !isExternalOrAbsoluteUrl(raw)) {
                        paths += normalizeRelativePath(raw)
                    }
                    visitChildren(image)
                }
            },
        )
        return paths.toList()
    }

    fun resolveAssetUrl(questionId: String, rawPath: String): String {
        val trimmed = rawPath.trim()
        if (isExternalOrAbsoluteUrl(trimmed)) {
            return trimmed
        }
        val encodedSegments = encodeRelativePath(trimmed)
        return "/api/questions/${questionId.encodeURLPathPart()}/assets/$encodedSegments"
    }

    fun resolveStaticAssetUrl(questionId: String, rawPath: String): String {
        val trimmed = rawPath.trim()
        if (isExternalOrAbsoluteUrl(trimmed)) {
            return trimmed
        }
        val encodedSegments = encodeRelativePath(trimmed)
        return "assets/questions/${questionId.encodeURLPathPart()}/$encodedSegments"
    }

    fun creditAnchorId(questionId: String, rawPath: String): String {
        val normalizedPath = normalizeRelativePath(rawPath)
        val combined = "$questionId-$normalizedPath".lowercase()
        val slug = combined.replace(Regex("[^a-z0-9]+"), "-").trim('-')
        return "credit-$slug"
    }

    fun normalizeRelativePath(rawPath: String): String =
        rawPath.trim().removePrefix("./").removePrefix("/")

    private fun isExternalOrAbsoluteUrl(rawPath: String): Boolean =
        rawPath.startsWith("http://", ignoreCase = true) ||
            rawPath.startsWith("https://", ignoreCase = true) ||
            rawPath.startsWith("/") ||
            rawPath.startsWith("data:", ignoreCase = true)

    private fun encodeRelativePath(rawPath: String): String =
        normalizeRelativePath(rawPath).split("/")
            .filter { it.isNotEmpty() && it != "." }
            .joinToString("/") { it.encodeURLPathPart() }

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
