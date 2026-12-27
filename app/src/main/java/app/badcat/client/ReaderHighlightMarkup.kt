package app.badcat.client

import io.legado.app.data.entities.HighlightRule
import io.legado.app.help.HighlightRuleMatcher
import io.legado.app.help.HighlightStyle
import app.badcat.client.runtime.ReadAloudTextMap
import app.badcat.client.runtime.LegadoPageHighlightSourceRange
import java.util.Locale

/** Converts pinned highlight matches into escaped inline markup for the existing WebView reader. */
internal object ReaderHighlightMarkup {
    data class Markup(
        val titleHtml: String,
        val bodyHtml: String,
        val completed: Boolean,
        val hasHighlights: Boolean = false,
        val highlightRanges: List<LegadoPageHighlightSourceRange> = emptyList(),
    ) {
        val hasNativeCompatibleHighlights: Boolean
            get() = true
    }

    data class SelectionRange(
        val startUtf16: Int,
        val endUtf16: Int,
        val style: HighlightStyle,
        val note: String? = null,
        val selectedText: String? = null,
    )

    private data class StyledRange(
        val start: Int,
        val end: Int,
        val style: HighlightStyle,
        val isSelection: Boolean = false,
        val ruleId: Long? = null,
    )

    fun build(
        chapterTitle: String,
        bodyText: String,
        rules: List<HighlightRule>,
        selectionHighlights: List<SelectionRange> = emptyList(),
        shouldContinue: () -> Boolean = { true }
    ): Markup {
        val title = chapterTitle
        val body = ReadAloudTextMap.normalizeText(bodyText)
        val bodyStart = title.length + 1
        val matcherRules = rules.map { rule ->
            HighlightRuleMatcher.Rule(
                id = rule.id,
                pattern = rule.pattern,
                isRegex = rule.isRegex,
                style = rule.styleObj(),
                timeoutMs = rule.timeoutMillisecond,
                applyToTitle = rule.applyToTitle,
                applyToBody = rule.applyToBody
            )
        }
        val result = HighlightRuleMatcher.matchDetailed(
            text = title + "\n" + body,
            rules = matcherRules,
            shouldContinue = shouldContinue,
            maxMatches = HighlightRuleMatcher.DEFAULT_MAX_MATCHES,
            titleLength = title.length
        )
        // Do not display a partial result when cancellation or a regex deadline occurs.
        val ranges = buildList {
            if (result.completed) {
                result.matches.forEach { add(StyledRange(it.start, it.end, it.style, ruleId = it.ruleId)) }
            }
            selectionHighlights.forEach { selection ->
                if (selection.startUtf16 >= 0 && selection.endUtf16 > selection.startUtf16 &&
                    selection.endUtf16 <= body.length && !selection.style.isEmpty
                ) {
                    add(StyledRange(
                        bodyStart + selection.startUtf16,
                        bodyStart + selection.endUtf16,
                        selection.style.normalized(),
                        true,
                    ))
                }
            }
        }
        val titleHtml = if (title.isBlank()) "" else renderStyled(title, 0, ranges)
        val bodyHtml = buildString {
            ReadAloudTextMap.paragraphs(body).forEach { paragraph ->
                append("<p class=\"reader-paragraph\" data-read-aloud-id=\"")
                    .append(paragraph.id)
                    .append("\" data-read-aloud-start=\"")
                    .append(paragraph.startUtf16)
                    .append("\" data-read-aloud-end=\"")
                    .append(paragraph.endUtf16)
                    .append("\">")
                append(renderStyled(paragraph.text, bodyStart + paragraph.startUtf16, ranges))
                append("</p>")
            }
        }
        return Markup(
            titleHtml = titleHtml,
            bodyHtml = bodyHtml,
            completed = result.completed,
            hasHighlights = ranges.isNotEmpty(),
            highlightRanges = ranges.map {
                LegadoPageHighlightSourceRange(it.start, it.end, it.style, it.isSelection, it.ruleId)
            },
        )
    }

    private fun renderStyled(text: String, absoluteStart: Int, ranges: List<StyledRange>): String {
        if (text.isEmpty()) return ""
        val boundaries = sortedSetOf(0, text.length)
        ranges.forEach { range ->
            val start = (range.start - absoluteStart).coerceIn(0, text.length)
            val end = (range.end - absoluteStart).coerceIn(0, text.length)
            if (end > start) {
                boundaries += start
                boundaries += end
            }
        }
        val points = boundaries.toList()
        return buildString {
            for (index in 0 until points.lastIndex) {
                val start = points[index]
                val end = points[index + 1]
                if (end <= start) continue
                var style: HighlightStyle? = null
                ranges.forEach { range ->
                    if (absoluteStart + start < range.end && absoluteStart + end > range.start) {
                        style = HighlightStyle.merge(style, range.style)
                    }
                }
                val segment = escape(text.substring(start, end))
                val declarations = style?.let(::cssStyle).orEmpty()
                if (declarations.isEmpty()) append(segment)
                else append("<span style=\"").append(declarations).append("\">")
                    .append(segment).append("</span>")
            }
        }
    }

    private fun cssStyle(style: HighlightStyle): String = buildList {
        if (style.fill != 0) {
            val fill = cssColor(style.fill)
            when (style.resolvedFillShape) {
                HighlightStyle.FillShape.MARKER ->
                    add("background-image:linear-gradient(to bottom,transparent 55%,$fill 55%)")
                HighlightStyle.FillShape.HALF ->
                    add("background-image:linear-gradient(to top,$fill 50%,transparent 50%)")
                HighlightStyle.FillShape.BASELINE ->
                    add("background-image:linear-gradient(to bottom,transparent calc(100% - 2px),$fill 0)")
                else -> {
                    add("background-color:$fill")
                    when (style.resolvedFillShape) {
                        HighlightStyle.FillShape.ROUNDED -> add("border-radius:0.25em")
                        HighlightStyle.FillShape.PILL -> add("border-radius:999px")
                        else -> Unit
                    }
                }
            }
        }
        // Match native explicitPaddingBounds without changing line advance when the
        // caller requested visual-only padding. Negative inline margins cancel the
        // inline padding's layout width while keeping its fill/decoration bounds.
        val pillFill = style.fill != 0 &&
            style.resolvedFillShape == HighlightStyle.FillShape.PILL
        val useAutomaticPillPadding = pillFill && style.resolvedHorizontalPadding == null
        if (useAutomaticPillPadding) {
            // Pinned PILL padding expands visual bounds, but non-explicit padding
            // does not reserve text advance. Cancel the CSS padding in inline flow.
            val scale = style.resolvedPillPaddingScale
            val em = 1.06f * scale / 2f
            val px = 2f * scale
            add("-webkit-box-decoration-break:clone")
            add("box-decoration-break:clone")
            add("padding-inline:calc(${em}em + ${px}px)")
            add("margin-inline:calc(-${em}em - ${px}px)")
        } else {
            style.resolvedHorizontalPadding?.let { padding ->
                add("-webkit-box-decoration-break:clone")
                add("box-decoration-break:clone")
                add("padding-inline:$padding" + "px")
                if (!style.reserveTextSpace) add("margin-inline:-$padding" + "px")
            }
        }
        if (style.textColor != 0) add("color:" + cssColor(style.textColor))
        if (style.bold) add("font-weight:700")
        if (style.italic) add("font-style:italic")
        style.resolvedFontSize?.let { add("font-size:$it" + "px") }
        style.resolvedLetterSpacing?.let { add("letter-spacing:$it" + "px") }
        val decorationLines = buildList {
            if (style.underline != null) add("underline")
            if (style.strike != null) add("line-through")
        }
        if (decorationLines.isNotEmpty()) {
            add("text-decoration-line:" + decorationLines.joinToString(" "))
            val decorationColor = style.underline?.color?.takeIf { it != 0 }
                ?: style.strike?.color?.takeIf { it != 0 }
            decorationColor?.let { add("text-decoration-color:" + cssColor(it)) }
            style.underline?.let { underline ->
                val kind = when (underline.kind) {
                    HighlightStyle.Kind.WAVY -> "wavy"
                    HighlightStyle.Kind.DASHED -> "dashed"
                    HighlightStyle.Kind.DOTTED -> "dotted"
                    HighlightStyle.Kind.DOUBLE -> "double"
                    else -> "solid"
                }
                add("text-decoration-style:$kind")
                if (underline.width > 0f) add("text-decoration-thickness:" + underline.width + "px")
                if (underline.distance > 0f) add("text-underline-offset:" + underline.distance + "px")
            }
        }
        style.box?.let { add("outline:1px solid " + cssColor(it.color)) }
        style.emphasis?.let { add("text-emphasis:filled dot " + cssColor(it.color)) }
        style.shadow?.normalized()?.let {
            add("text-shadow:" + it.dx + "px " + it.dy + "px " + it.radius + "px " + cssColor(it.color))
        }
    }.joinToString(";")

    private fun cssColor(color: Int): String {
        val alpha = (color ushr 24 and 0xFF) / 255f
        val red = color ushr 16 and 0xFF
        val green = color ushr 8 and 0xFF
        val blue = color and 0xFF
        return "rgba($red,$green,$blue," + String.format(Locale.US, "%.3f", alpha) + ")"
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;")
        .replace("'", "&#39;")
}
