package app.badcat.engine

import java.net.URI

/** Static HTML projection for the existing Legado Canvas parser, with a UTF-16 boundary map. */
class BadcatWapCanvasDocument private constructor(
    val html: String,
    sourceToHtmlOffsets: IntArray,
) {
    private val offsets = sourceToHtmlOffsets.copyOf()
    val sourceLengthUtf16: Int get() = offsets.size - 1
    fun htmlOffsetForSource(sourceOffsetUtf16: Int): Int? =
        offsets.getOrNull(sourceOffsetUtf16)?.takeIf { it in 0..html.length }

    companion object {
        internal fun create(html: String, offsets: IntArray) = BadcatWapCanvasDocument(html, offsets)
    }
}

/**
 * Projects the already parsed WAP text/image structure into the same static HTML
 * input accepted by the pinned Canvas parser. This is not a WebView renderer.
 */
object BadcatWapCanvasDocumentProjection {
    private const val MAX_SOURCE_CHARS = 1024 * 1024
    private const val MAX_HTML_CHARS = 2 * 1024 * 1024
    private const val MAX_IMAGE_URL_CHARS = 16 * 1024
    private const val MAX_ALT_CHARS = 4096
    private const val MAX_DATA_IMAGE_CHARS = 512 * 1024

    fun project(content: ChapterContent): EngineResult<BadcatWapCanvasDocument> {
        if (content.text.length > MAX_SOURCE_CHARS || content.imageAnchors.size > 8192 || content.linkAnchors.size > 8192 || content.documentAnchors.size > 8192) {
            return unsupported("WAP chapter exceeds the Canvas projection limit")
        }
        if (!content.imageAnchorsComplete) {
            return unsupported("One or more WAP image anchors are incomplete")
        }
        if (!content.linkAnchorsComplete) {
            return unsupported("One or more WAP link anchors are incomplete")
        }
        if (!content.documentAnchorsComplete) {
            return unsupported("One or more WAP document anchors are incomplete")
        }
        val anchors = content.imageAnchors.withIndex()
            .sortedWith(compareBy<IndexedValue<ChapterImageAnchor>> { it.value.textOffsetUtf16 }.thenBy { it.index })
            .map { it.value }
        var previousOffset = -1
        for (anchor in anchors) {
            val offset = anchor.textOffsetUtf16
            if (offset !in 0..content.text.length || offset < previousOffset) {
                return unsupported("WAP image anchor has an invalid UTF-16 source offset")
            }
            if (offset in 1 until content.text.length &&
                content.text[offset - 1].isHighSurrogate() && content.text[offset].isLowSurrogate()
            ) {
                return unsupported("WAP image anchor splits a UTF-16 surrogate pair")
            }
            previousOffset = offset
            val url = anchor.sourceUrl
            if (url.isNullOrBlank() || !isSafeImageUrl(url)) {
                return unsupported("WAP image URL is missing or outside the allowed HTTP(S)/raster-data schemes")
            }
            if (!anchor.imageClickScript.isNullOrBlank()) {
                return unsupported("WAP image click scripts are not yet represented by Canvas interactions")
            }
            if (LEGADO_IMAGE_URL_OPTION_PATTERN.containsMatchIn(anchor.sourceExpression.orEmpty())) {
                return unsupported("WAP image URL options are not represented by the Canvas image request context")
            }
            if (anchor.altText.orEmpty().length > MAX_ALT_CHARS) {
                return unsupported("WAP image alternative text exceeds the projection limit")
            }
        }

        val documentAnchors = content.documentAnchors.sortedBy { it.textOffsetUtf16 }
        for (anchor in documentAnchors) {
            if (anchor.id.isBlank() || anchor.id.length > MAX_ALT_CHARS ||
                anchor.textOffsetUtf16 !in 0..content.text.length ||
                splitsSurrogate(content.text, anchor.textOffsetUtf16)
            ) return unsupported("WAP document anchor has an invalid ID or UTF-16 offset")
        }
        val links = content.linkAnchors.sortedBy { it.startOffsetUtf16 }
        var previousLinkEnd = -1
        for (link in links) {
            if (link.startOffsetUtf16 !in 0 until content.text.length ||
                link.endOffsetUtf16 !in 1..content.text.length ||
                link.endOffsetUtf16 <= link.startOffsetUtf16 || link.startOffsetUtf16 < previousLinkEnd ||
                !isSafeLinkUrl(link.targetUrl) || splitsSurrogate(content.text, link.startOffsetUtf16) ||
                splitsSurrogate(content.text, link.endOffsetUtf16)
            ) return unsupported("WAP link anchor has an invalid UTF-16 range or unsafe URL")
            previousLinkEnd = link.endOffsetUtf16
        }
        val html = StringBuilder((content.text.length + 64).coerceAtMost(MAX_HTML_CHARS))
        val offsets = IntArray(content.text.length + 1)
        fun append(value: String) {
            if (html.length + value.length > MAX_HTML_CHARS) throw ProjectionLimitException()
            html.append(value)
        }
        return try {
            append("<div class=\"reader-paragraph\">")
            var anchorIndex = 0
            var linkIndex = 0
            var documentAnchorIndex = 0
            for (offset in 0..content.text.length) {
                while (documentAnchorIndex < documentAnchors.size && documentAnchors[documentAnchorIndex].textOffsetUtf16 == offset) {
                    append("<span id=\"")
                    append(escapeAttribute(documentAnchors[documentAnchorIndex].id))
                    append("\"></span>")
                    documentAnchorIndex++
                }
                while (linkIndex < links.size && links[linkIndex].endOffsetUtf16 == offset) {
                    append("</a>")
                    linkIndex++
                }
                if (linkIndex < links.size && links[linkIndex].startOffsetUtf16 == offset) {
                    append("<a href=\"")
                    append(escapeAttribute(links[linkIndex].targetUrl!!))
                    append("\">")
                }
                offsets[offset] = html.length
                while (anchorIndex < anchors.size && anchors[anchorIndex].textOffsetUtf16 == offset) {
                    val anchor = anchors[anchorIndex++]
                    append("<img src=\"")
                    append(escapeAttribute(anchor.sourceUrl!!))
                    append("\"")
                    anchor.altText?.let {
                        append(" alt=\"")
                        append(escapeAttribute(it))
                        append("\"")
                    }
                    append(" />")
                }
                if (offset < content.text.length) {
                    when (val character = content.text[offset]) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        '"' -> append("&quot;")
                        '\'' -> append("&#39;")
                        '\n' -> append("<br/>")
                        '\r' -> append("&#13;")
                        else -> append(character.toString())
                    }
                }
            }
            append("</div>")
            if (anchorIndex != anchors.size) unsupported("WAP image anchor could not be projected")
            else if (documentAnchorIndex != documentAnchors.size) unsupported("WAP document anchor could not be projected")
            else EngineResult.Success(BadcatWapCanvasDocument.create(html.toString(), offsets))
        } catch (_: ProjectionLimitException) {
            unsupported("WAP Canvas HTML projection exceeds the output limit")
        }
    }

    private val LEGADO_IMAGE_URL_OPTION_PATTERN = Regex("""\s*,\s*(?=\{)""")

    private fun splitsSurrogate(text: String, offset: Int): Boolean =
        offset in 1 until text.length && text[offset - 1].isHighSurrogate() && text[offset].isLowSurrogate()

    private fun isSafeLinkUrl(value: String?): Boolean {
        if (value.isNullOrBlank() || value.length > MAX_IMAGE_URL_CHARS) return false
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }

    private fun isSafeImageUrl(value: String): Boolean {
        if (value.length > MAX_IMAGE_URL_CHARS) return false
        if (value.startsWith("data:", true)) {
            return value.startsWith("data:image/", true) && value.length <= MAX_DATA_IMAGE_CHARS
        }
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return uri.scheme?.lowercase() in setOf("http", "https") &&
            !uri.host.isNullOrBlank() && uri.userInfo == null
    }

    private fun escapeAttribute(value: String): String = buildString(value.length) {
        value.forEach { character ->
            append(when (character) {
                '&' -> "&amp;"
                '<' -> "&lt;"
                '>' -> "&gt;"
                '"' -> "&quot;"
                '\'' -> "&#39;"
                else -> character.toString()
            })
        }
    }

    private fun unsupported(message: String) =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, message)

    private class ProjectionLimitException : RuntimeException()
}
