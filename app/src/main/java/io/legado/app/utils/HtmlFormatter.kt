package io.legado.app.utils

import app.badcat.engine.LegadoAnalyzeRuleUrl
import java.net.URL
import java.util.regex.Pattern

@Suppress("RegExpRedundantEscape")
object HtmlFormatter {
    private val nbspRegex = "(&nbsp;)+".toRegex()
    private val espRegex = "(&ensp;|&emsp;)".toRegex()
    private val noPrintRegex = "(&thinsp;|&zwnj;|&zwj;|\\u2009|\\u200C|\\u200D)".toRegex()
    private val wrapHtmlRegex = "</?(?:div|p|br|hr|h\\d|article|dd|dl)[^>]*>".toRegex()
    private val safePpRuleBlockWrapHtmlRegex =
        "</?(?:div|p|br|hr|h\\d|article|section|main|header|footer|nav|aside|figure|figcaption|blockquote|pre|address|form|fieldset|details|summary|ul|ol|li|dl|dt|dd|table|caption|thead|tbody|tfoot|tr|td|th)(?=[\\s/>])(?:[^>\"']|\"[^\"]*\"|'[^']*')*>".toRegex(RegexOption.IGNORE_CASE)
    private val commentRegex = "<!--[^>]*-->".toRegex()
    private val safePpRuleCommentRegex = "<!--.*?(?:-->|$)".toRegex(RegexOption.DOT_MATCHES_ALL)
    private val notImgHtmlRegex = "</?(?!img)[a-zA-Z]+(?=[ >])[^<>]*>".toRegex()
    // EPUB reader content carries head-level CSS resources into the Canvas CSS scanner.
    private val notImgCssResourcesHtmlRegex =
        "</?(?!(?:img|link|style|base)(?:[\\s/>]))[a-zA-Z]+(?=[\\s/>])(?:[^>\"']|\"[^\"]*\"|'[^']*')*>".toRegex(RegexOption.IGNORE_CASE)
    private val notImgOrAnchorHtmlRegex = "</?(?!(?:img|a)(?:[\\s/>]))[a-zA-Z]+(?=[\\s/>])(?:[^>\"']|\"[^\"]*\"|'[^']*')*>".toRegex(RegexOption.IGNORE_CASE)
    private val otherHtmlRegex = "</?[a-zA-Z]+(?=[ >])[^<>]*>".toRegex()
    private val formatImagePattern = Pattern.compile(
        "<img[^>]*\\ssrc\\s*=\\s*['\"]([^'\"{>]*\\{(?:[^{}]|\\{[^}>]+\\})+\\})['\"][^>]*>|<img[^>]*\\sdata-(?:src|original|srcset)\\s*=\\s*['\"]([^'\">]+)['\"][^>]*>|<img[^>]*\\ssrc\\s*=\\s*\"([^\">]+)\"[^>]*>|<img[^>]*\\s(?:data-[^=>]*|src)=\\s*['\"]([^'\">]*)['\"][^>]*>",
        Pattern.CASE_INSENSITIVE
    )
    private val optionPattern = Regex("\\s*,\\s*(?=\\{)")
    private val indent1Regex = "\\s*\\n+\\s*".toRegex()
    private val indent2Regex = "^[\\n\\s]+".toRegex()
    private val lastRegex = "[\\n\\s　]+$".toRegex()

    private fun normalizeEscapedLineBreaks(text: String) = text
        .replace("\\r\\n", "\n").replace("\\n", "\n").replace("\\r", "\n")

    fun format(html: String?, otherRegex: Regex = otherHtmlRegex): String =
        formatText(html, otherRegex, "　　")

    fun formatIntro(html: String?): String = formatText(html, otherHtmlRegex, "")

    private fun formatText(
        html: String?,
        otherRegex: Regex,
        paragraphIndent: String,
        blockWrapRegex: Regex = wrapHtmlRegex,
        commentStripRegex: Regex = commentRegex,
    ): String {
        html ?: return ""
        return normalizeEscapedLineBreaks(html).replace(nbspRegex, " ").replace(espRegex, " ")
            .replace(noPrintRegex, "").replace(commentStripRegex, "").replace(blockWrapRegex, "\n")
            .replace(otherRegex, "").replace(indent2Regex, paragraphIndent)
            .replace(indent1Regex, "\n$paragraphIndent").replace(lastRegex, "")
    }

    fun formatKeepImg(html: String?, redirectUrl: URL? = null): String =
        formatKeepMedia(html, redirectUrl, notImgHtmlRegex)

    /**
     * EPUB-only projection: preserve CSS resource declarations for native layout.
     */
    fun formatKeepImgAndCssResources(html: String?): String =
        formatKeepMedia(html, null, notImgCssResourcesHtmlRegex)

    /**
     * PPRule-selected fragments have already passed the safe-anchor validator.
     * Keep those anchors intact for the native Canvas link/source-map parser.
     */
    fun formatKeepImgAndSafeAnchors(html: String?, redirectUrl: URL? = null): String =
        formatKeepMedia(
            preserveDocumentAnchors(html),
            redirectUrl,
            notImgOrAnchorHtmlRegex,
            safePpRuleBlockWrapHtmlRegex,
            safePpRuleCommentRegex,
            ensureLeadingParagraphIndent = true,
        )

    /**
     * Canvas reads HTML id/name targets before converting markup to text.
     * The formatter strips most element tags, so project each validated id as
     * a retained named-anchor marker before that stripping step.
     */
    private fun preserveDocumentAnchors(html: String?): String? {
        html ?: return null
        // Remove comments before Jsoup builds the fragment tree. Otherwise markup
        // inside a comment (for example a fake <p>) is parsed as real structure
        // and can introduce separators or named anchors into the Canvas projection.
        val commentFreeHtml = safePpRuleCommentRegex.replace(html, "")
        val body = org.jsoup.Jsoup.parseBodyFragment(commentFreeHtml).body()
        body.select("[id]").toList().forEach { element ->
            val id = element.attr("id").trim()
            if (id.isNotEmpty()) {
                if (!(element.normalName() == "a" && element.attr("name") == id)) {
                    val anchor = org.jsoup.nodes.Element(org.jsoup.parser.Tag.valueOf("a"), "")
                        .attr("name", id)
                    element.before(anchor)
                }
                // The named marker is now the canonical target. Leaving id on an
                // anchor element duplicates the target and changes the retained href markup.
                element.removeAttr("id")
            }
        }
        return body.html()
    }

    private fun formatKeepMedia(
        html: String?,
        redirectUrl: URL?,
        stripTags: Regex,
        blockWrapRegex: Regex = wrapHtmlRegex,
        commentStripRegex: Regex = commentRegex,
        ensureLeadingParagraphIndent: Boolean = false,
    ): String {
        html ?: return ""
        val indentLeadingFragment = ensureLeadingParagraphIndent && shouldIndentLeadingFragment(html)
        var source = formatText(html, stripTags, "　　", blockWrapRegex, commentStripRegex)
        // Decide from the original fragment: formatText has already stripped
        // unknown/custom tags, so inspecting its output cannot distinguish an
        // inline paragraph from a custom element such as <sectional>.
        if (indentLeadingFragment && source.isNotEmpty() && !source.startsWith("　　")) {
            source = "　　$source"
        }
        val matcher = formatImagePattern.matcher(source)
        var appendPosition = 0
        val output = StringBuilder()
        while (matcher.find()) {
            val rawImageUrl = matcher.group(1) ?: matcher.group(2) ?: matcher.group(3) ?: matcher.group(4).orEmpty()
            val option = optionPattern.find(rawImageUrl)
            val cleanUrl = option?.let { rawImageUrl.substring(0, it.range.first) } ?: rawImageUrl
            val optionSuffix = option?.let { rawImageUrl.substring(it.range.first).let { suffix -> "," + suffix.trimStart(',', ' ', '\t') } }.orEmpty()
            output.append(source.substring(appendPosition, matcher.start()))
            val originalImage = org.jsoup.Jsoup.parseBodyFragment(matcher.group()).selectFirst("img")
            val normalizedImage = org.jsoup.nodes.Element(org.jsoup.parser.Tag.valueOf("img"), "")
                .attr("src", resolveImageUrl(redirectUrl, cleanUrl) + optionSuffix)
            listOf("alt", "title", "width", "height", "style", "class", "dir", "lang", "align").forEach { attribute ->
                val value = originalImage?.attr(attribute)?.trim().orEmpty()
                if (value.isNotEmpty()) normalizedImage.attr(attribute, value)
            }
            output.append(normalizedImage.outerHtml())
            appendPosition = matcher.end()
        }
        if (appendPosition < source.length) output.append(source.substring(appendPosition))
        return output.toString()
    }

    /**
     * Inline-only PPRule fragments need the first paragraph indent, but an
     * unknown/custom element is not evidence of an inline paragraph. In
     * particular, names such as <sectional> must not inherit <section>'s
     * paragraph treatment merely because the formatter strips their tags.
     */
    private fun shouldIndentLeadingFragment(source: String): Boolean {
        val firstTag = Regex("""^\s*<([a-zA-Z][a-zA-Z0-9:-]*)\b""").find(source)
            ?.groupValues?.getOrNull(1)?.lowercase()
            ?: return true
        return firstTag in INLINE_FRAGMENT_TAGS
    }

    private val INLINE_FRAGMENT_TAGS = setOf(
        "a", "abbr", "b", "bdi", "bdo", "cite", "code", "data", "del", "dfn",
        "em", "i", "ins", "kbd", "label", "mark", "q", "ruby", "s", "samp",
        "small", "span", "strong", "sub", "sup", "time", "u", "var",
    )

    private fun resolveImageUrl(base: URL?, value: String): String =
        LegadoAnalyzeRuleUrl.getAbsoluteUrl(base, value)
}
