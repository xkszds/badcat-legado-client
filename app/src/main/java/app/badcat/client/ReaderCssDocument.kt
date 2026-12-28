package app.badcat.client

import android.content.Context
import org.json.JSONArray
import app.badcat.client.runtime.ReadAloudTextMap

/** Builds a local, script-free reader document and applies bounded user CSS profiles. */
internal object ReaderCssDocument {
    // 100 profiles × 120 child selectors; keep rendering bounded without truncating valid saved profiles.
    private const val MAX_ACTIVE_RULES = 12_000
    private const val MAX_ACTIVE_CSS_CHARS = 1_000_000
    private const val MAX_PROFILE_JSON_CHARS = 8 * 1024 * 1024
    private val allowedProperties = setOf(
        "color", "background-color", "background-image", "background-repeat", "background-position", "background-size", "background-attachment", "background-origin", "background-clip", "font-size", "font-weight", "font-style",
        "font-family", "font-variant", "font-variant-caps", "font-feature-settings", "line-height", "letter-spacing", "word-spacing",
        "text-align", "text-indent", "text-decoration", "text-decoration-line", "text-decoration-color", "text-decoration-style", "text-decoration-thickness", "text-underline-offset", "text-transform",
        "margin", "margin-top", "margin-right", "margin-bottom", "margin-left",
        "padding", "padding-top", "padding-right", "padding-bottom", "padding-left",
        "width", "min-width", "max-width", "height", "min-height", "max-height",
        "display", "visibility", "vertical-align", "list-style", "list-style-type",
        "border", "border-top", "border-right", "border-bottom", "border-left",
        "border-color", "border-width", "border-style", "border-radius", "box-shadow",
        "box-sizing", "overflow", "overflow-x", "overflow-y", "text-overflow",
        "flex", "flex-grow", "flex-shrink", "flex-basis", "flex-direction", "flex-wrap",
        "justify-content", "align-items", "align-content", "align-self",
        "gap", "row-gap", "column-gap", "border-collapse", "border-spacing",
        "outline", "outline-color", "outline-style", "outline-width", "text-shadow",
        "hyphens", "direction", "writing-mode", "text-orientation", "text-align-last", "text-emphasis-style", "unicode-bidi",
        "white-space", "word-break", "overflow-wrap", "tab-size", "opacity",
    )

    fun build(
        context: Context,
        text: String,
        textSizeSp: Float,
        lineSpacing: Float,
        background: Int,
        foreground: Int,
        bookTitle: String = "",
        chapterTitle: String = "",
        bodyMarkup: String? = null,
        chapterTitleMarkup: String? = null,
        paragraphIndentHandled: Boolean = false,
        documentBaseUrl: String? = null,
    ): String {
        val css = activeCss(context)
        val paragraphs = bodyMarkup ?: ReadAloudTextMap.paragraphs(text)
            .joinToString("") { paragraph ->
                "<p class=\"reader-paragraph\" data-read-aloud-id=\"${paragraph.id}\" " +
                    "data-read-aloud-start=\"${paragraph.startUtf16}\" " +
                    "data-read-aloud-end=\"${paragraph.endUtf16}\">${escape(paragraph.text)}</p>"
            }
        val bg = String.format("#%06X", 0xFFFFFF and background)
        val fg = String.format("#%06X", 0xFFFFFF and foreground)
        val safeDocumentBaseUrl = documentBaseUrl
            ?.takeIf(::isSafeDocumentBaseUrl)
            ?.substringBefore('#')
            ?.let(::escape)
        val baseMarkup = safeDocumentBaseUrl?.let { """<base href="$it">""" }.orEmpty()
        val bookTitleMarkup = bookTitle.takeIf(String::isNotBlank)?.let {
            """<div class="reader-book-title">${escape(it)}</div>"""
        }.orEmpty()
        val chapterTitleContent = chapterTitleMarkup ?: chapterTitle.takeIf(String::isNotBlank)?.let(::escape).orEmpty()
        val chapterHeadingMarkup = chapterTitleContent.takeIf { chapterTitle.isNotBlank() }?.let {
            """<h1 class="reader-chapter-title">$it</h1>"""
        }.orEmpty()
        return """
            <!doctype html><html><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
            $baseMarkup
            <style>
            html,body{margin:0;padding:0;background:$bg;color:$fg}
            body{font-size:${textSizeSp * context.resources.displayMetrics.scaledDensity}px;line-height:$lineSpacing;font-family:sans-serif}
            .reader-root{padding:16px 20px 28px;overflow-wrap:anywhere}
            .reader-header{margin:0 0 1.5em}
            .reader-book-title{font-size:.78em;color:inherit;opacity:.72;margin-bottom:.5em}
            .reader-chapter-title{font-size:1.25em;line-height:1.4;font-weight:600;margin:0 0 1em;text-indent:0}
            .reader-content{min-width:0}
            .reader-paragraph{margin:0 0 1.15em 0;text-indent:${if (paragraphIndentHandled) "0" else "2em"};white-space:normal}
            .reader-paragraph.read-aloud-active{background-color:rgba(255,196,64,.18);border-radius:4px}
            .reader-footer{margin-top:2em;padding:1em 0;text-align:center;font-size:.8em;opacity:.6}
            $css
            </style></head><body><main class="reader-root">
            <header class="reader-header">$bookTitleMarkup$chapterHeadingMarkup</header>
            <article class="reader-content">$paragraphs</article>
            <footer class="reader-footer">本章结束</footer>
            </main></body></html>
        """.trimIndent()
    }

    fun preview(context: Context, selectorRaw: String, declarationsRaw: String): String =
        previewRules(context, listOf(selectorRaw to declarationsRaw))

    fun previewRules(context: Context, rules: List<Pair<String, String>>): String {
        val css = buildString {
            rules.take(120).forEach { (selectorRaw, declarationsRaw) ->
                val selector = sanitizeSelector(selectorRaw) ?: return@forEach
                val declarations = sanitizeDeclarations(declarationsRaw)
                if (declarations.isEmpty()) return@forEach
                append(scopeSelector(selector)).append('{').append(declarations).append("}\n")
            }
        }
        val bg = String.format("#%06X", 0xFFFFFF and android.graphics.Color.WHITE)
        val fg = String.format("#%06X", 0xFFFFFF and android.graphics.Color.rgb(35, 35, 35))
        val previewFontSize = 18f * context.resources.displayMetrics.scaledDensity
        return """
            <!doctype html><html><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
            html,body{margin:0;padding:0;background:$bg;color:$fg}
            body{font-size:${previewFontSize}px;line-height:1.7;font-family:sans-serif}
            .reader-root{padding:16px 20px}
            .reader-header{margin:0 0 1.5em}
            .reader-book-title{font-size:.78em;opacity:.72;margin-bottom:.5em}
            .reader-chapter-title{font-size:1.25em;line-height:1.4;margin:0 0 1em}
            .reader-paragraph{margin:0 0 1em;text-indent:2em}
            .reader-footer{margin-top:2em;padding:1em 0;text-align:center;font-size:.8em;opacity:.6}
            $css
            </style></head><body><main class="reader-root">
            <header class="reader-header"><div class="reader-book-title">示例小说名称</div><h1 class="reader-chapter-title">第一章 示例章节标题</h1></header>
            <article class="reader-content">
            <p class="reader-paragraph">这是阅读页面样式预览。你可以观察字体、颜色、行距和段落效果。</p>
            <p class="reader-paragraph">第二段示例文字，用于测试 nth-child 选择器和局部样式。</p>
            <p class="reader-paragraph">第三段示例文字，方便比较不同段落的显示差异。</p>
            </article><footer class="reader-footer">本章结束</footer></main></body></html>
        """.trimIndent()
    }

    internal fun hasActiveCss(context: Context): Boolean = activeCss(context).isNotBlank()

    /** Native pagination accepts text spans and the bounded block-inset subset. */
    internal fun nativeCss(context: Context): String? = runCatching {
        val prefs = context.getSharedPreferences("reader_css_profiles", Context.MODE_PRIVATE)
        val raw = prefs.getString("profiles_v1", "[]") ?: "[]"
        require(raw.length <= MAX_PROFILE_JSON_CHARS)
        val profiles = JSONArray(raw)
        val rules = buildList {
            for (i in 0 until profiles.length()) {
                if (size >= MAX_ACTIVE_RULES) break
                val profile = profiles.optJSONObject(i) ?: continue
                if (!profile.optBoolean("enabled", false)) continue
                val entries = profile.optJSONArray("rules") ?: continue
                for (j in 0 until entries.length()) {
                    if (size >= MAX_ACTIVE_RULES) break
                    val rule = entries.optJSONObject(j) ?: continue
                    add(rule.optString("selector") to rule.optString("css"))
                }
            }
        }
        renderNativeRules(rules)
    }.getOrNull()

    internal fun renderNativeRules(rules: List<Pair<String, String>>, maxRules: Int = MAX_ACTIVE_RULES, maxChars: Int = MAX_ACTIVE_CSS_CHARS): String? {
        if (rules.isEmpty()) return ""
        if (maxRules <= 0 || maxChars <= 0 || rules.size > maxRules) return null
        val supported = setOf("color", "background-color", "font-size", "font-weight", "font-style",
            "font-family", "font-variant", "font-variant-caps", "font-feature-settings", "line-height", "letter-spacing",
            "text-align", "text-indent", "text-decoration", "text-decoration-line", "text-decoration-color", "text-decoration-style", "text-decoration-thickness", "text-underline-offset", "text-transform", "direction", "writing-mode", "hyphens", "text-orientation", "text-align-last", "text-emphasis-style", "unicode-bidi", "background-image", "background-repeat", "background-position", "background-size", "background-attachment", "background-origin", "background-clip", "box-shadow", "border-radius", "border-width", "visibility", "opacity", "overflow", "overflow-x", "overflow-y", "box-sizing", "text-overflow", "border", "border-top", "border-right", "border-bottom", "border-left", "border-style", "outline", "outline-style", "vertical-align", "word-spacing",
            "margin", "margin-left", "margin-right", "padding", "padding-left", "padding-right", "margin-top", "padding-top", "margin-bottom", "padding-bottom", "text-shadow", "white-space", "word-break", "overflow-wrap", "tab-size", "ruby-position", "ruby-align")
        val declaredProperties = rules.flatMap { (_, rawDeclarations) ->
            sanitizeDeclarations(rawDeclarations).split(';').filter(String::isNotBlank).map { declaration ->
                declaration.substringBefore(':').trim().lowercase()
            }
        }
        val hasVariantCaps = declaredProperties.any { it == "font-variant" || it == "font-variant-caps" }
        if (hasVariantCaps && "font-feature-settings" in declaredProperties) return null
        return buildString {
            for ((rawSelector, rawDeclarations) in rules) {
                val selector = sanitizeSelector(rawSelector) ?: return null
                val declarations = sanitizeDeclarations(rawDeclarations)
                if (declarations.isEmpty()) return null
                val declarationParts = declarations.split(';').filter(String::isNotBlank)
                if (declarationParts.any { declaration ->
                    val property = declaration.substringBefore(':').trim().lowercase()
                    val priorityValue = parseImportantPriority(declaration.substringAfter(':', ""))
                    val value = priorityValue.value
                    property !in supported ||
                        (property == "white-space" && value.lowercase() !in setOf("normal", "pre", "pre-wrap", "pre-line", "nowrap", "break-spaces")) ||
                        (property == "tab-size" && value.toIntOrNull()?.let { it in 1..32 } != true) ||
                        (property in setOf("word-break", "overflow-wrap") && !value.equals("normal", ignoreCase = true)) ||
                        ((property == "font-variant" || property == "font-variant-caps") &&
                            value.lowercase() !in setOf("normal", "small-caps", "all-small-caps", "petite-caps", "all-petite-caps", "unicase", "titling-caps")) ||
                        (property == "text-align" && value.lowercase() !in setOf("left", "right", "start", "end", "center", "justify")) ||
                        (property == "text-transform" && !value.equals("none", ignoreCase = true)) ||
                        (property == "direction" && !value.equals("ltr", ignoreCase = true)) ||
                        (property == "writing-mode" && !value.equals("horizontal-tb", ignoreCase = true)) ||
                        (property == "hyphens" && !value.equals("manual", ignoreCase = true)) ||
                        (property == "text-orientation" && !value.equals("mixed", ignoreCase = true)) ||
                        (property == "text-align-last" && !value.equals("auto", ignoreCase = true)) ||
                        (property == "unicode-bidi" && !value.equals("normal", ignoreCase = true)) ||
                        (property == "text-emphasis-style" && !value.equals("none", ignoreCase = true)) ||
                         (property == "ruby-position" && !value.equals("over", ignoreCase = true)) ||
                         (property == "ruby-align" && !value.equals("center", ignoreCase = true)) ||
                        (property == "box-shadow" && !value.equals("none", ignoreCase = true)) ||
                        (property == "background-clip" && !value.equals("border-box", ignoreCase = true)) ||
                        (property == "border-radius" && !Regex("""^0(?:px|pt|%)?$""", RegexOption.IGNORE_CASE).matches(value)) ||
                        (property == "border-width" && !Regex("""^0(?:px|pt)?$""", RegexOption.IGNORE_CASE).matches(value)) ||
                        (property == "background-image" && !value.equals("none", ignoreCase = true)) ||
                        (property == "background-repeat" && !value.equals("repeat", ignoreCase = true)) ||
                        (property == "background-position" && !value.equals("0% 0%", ignoreCase = true)) ||
                        (property == "background-size" && !value.equals("auto", ignoreCase = true)) ||
                        (property == "background-attachment" && !value.equals("scroll", ignoreCase = true)) ||
                        (property == "background-origin" && !value.equals("padding-box", ignoreCase = true)) ||
                        (property == "visibility" && !value.equals("visible", ignoreCase = true)) ||
                        (property == "opacity" && value.toFloatOrNull() != 1f) ||
                        (property in setOf("overflow", "overflow-x", "overflow-y") &&
                            !value.equals("visible", ignoreCase = true)) ||
                        (property == "box-sizing" && !value.equals("content-box", ignoreCase = true)) ||
                        (property == "text-overflow" && !value.equals("clip", ignoreCase = true)) ||
                        (property in setOf("border", "border-top", "border-right", "border-bottom",
                            "border-left", "border-style", "outline", "outline-style") &&
                            !value.equals("none", ignoreCase = true)) ||
                        (property == "font-style" && !isNativeFontStyleValue(value)) ||
                        (property == "text-shadow" && !isNativeTextShadowValue(value)) ||
                        (property == "text-decoration" && !isNativeTextDecorationShorthandValue(value)) ||
                        (property == "text-decoration-line" && !isNativeTextDecorationValue(value)) ||
                        (property == "text-decoration-style" && value.lowercase() !in setOf("solid", "double", "dotted", "dashed", "wavy")) ||
                        (property == "text-decoration-thickness" &&
                            !Regex("""^(?:auto|0|(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+)(?:px|pt|em|%))$""", RegexOption.IGNORE_CASE).matches(value)) ||
                        (property == "text-underline-offset" && !isNativeTextUnderlineOffsetValue(value)) ||
                        (property == "text-indent" && !isNativeTextIndentValue(value)) ||
                        (property in NATIVE_ZERO_BOX_INSET_PROPERTIES &&
                            !isNativeBoxInsetShorthandValue(value)) ||
                        (property in NATIVE_BOX_INSET_PROPERTIES && !isNativeBoxInsetValue(value)) ||
                        (property in NATIVE_TRAILING_BOX_INSET_PROPERTIES && !isNativeTrailingBoxInsetValue(value))
                }) return null
                val nativeSelectors = splitSelectorGroups(scopeSelector(selector)).map { group ->
                    var value = group.trim()
                    if (!value.startsWith(".reader-root")) return null
                    value = value.removePrefix(".reader-root").trimStart()
                    if (value == "body" || value == "html" || value == ":root") return null
                    value = value.replaceFirst(
                        Regex("""^(?:body|html|:root)(?:\s*[>+~]\s*|\s+)"""), "",
                    )
                    if (value == ".reader-content") return null
                    if (value.startsWith(".reader-content")) {
                        value = value.removePrefix(".reader-content")
                            .replaceFirst(Regex("""^\s*[>+~]?\s*"""), "")
                    }
                    if (value.isBlank() || value.contains(".reader-content") ||
                        listOf(".reader-header", ".reader-book-title", ".reader-chapter-title", ".reader-footer")
                            .any(value::contains)
                    ) return null
                    value
                }
                val rendered = "${nativeSelectors.joinToString(", ")}{$declarations}\n"
                if (length + rendered.length > maxChars) return null
                append(rendered)
            }
        }
    }


    private fun isNativeTextIndentValue(value: String): Boolean {
        val tokens = splitCssWhitespaceTokens(value)
        if (tokens.isEmpty() || tokens.size > 2 || tokens.count { it.equals("hanging", true) } > 1) return false
        val dimension = tokens.singleOrNull { !it.equals("hanging", true) } ?: return false
        val match = Regex("""^(-?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(dimension) ?: return false
        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
            it.isFinite() && kotlin.math.abs(it) <= 4096f
        } ?: return false
        return when (match.groupValues[2].lowercase()) {
            "px", "pt" -> true
            "em", "%" -> kotlin.math.abs(number) <= 16f
            "" -> number == 0f
            else -> false
        }
    }

    private fun isNativeBoxInsetValue(value: String): Boolean {
        val match = Regex("""^([0-9]+(?:\.[0-9]+)?|\.[0-9]+)(px|pt)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(value.trim()) ?: return false
        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
            it.isFinite() && it >= 0f && it <= 4096f
        } ?: return false
        return match.groupValues[2].isNotEmpty() || number == 0f
    }

    private fun isNativeBoxInsetShorthandValue(value: String): Boolean {
        val tokens = splitCssWhitespaceTokens(value)
        return tokens.size in 1..4 && tokens.all { token ->
            token.trim().equals("0%", ignoreCase = true) || isNativeBoxInsetValue(token)
        }
    }

    private fun isNativeTextDecorationShorthandValue(value: String): Boolean {
        val tokens = splitCssWhitespaceTokens(value)
        if (tokens.isEmpty()) return false
        val lines = mutableSetOf<String>()
        var lineNone = false
        var style: String? = null
        var color = false
        var thickness = false
        for (token in tokens) {
            val lower = token.lowercase()
            when {
                lower == "none" -> {
                    if (lineNone || lines.isNotEmpty()) return false
                    lineNone = true
                }
                lower in setOf("underline", "line-through", "overline") -> {
                    if (lineNone || !lines.add(lower)) return false
                }
                lower in setOf("solid", "double", "dotted", "dashed", "wavy") -> {
                    if (style != null) return false
                    style = lower
                }
                lower == "auto" || Regex("""^(?:0|(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+)(?:px|pt|%))$""", RegexOption.IGNORE_CASE).matches(token) -> {
                    if (thickness) return false
                    if (lower != "auto") {
                        val match = Regex("""^([0-9]+(?:\.[0-9]+)?|\.[0-9]+)(px|pt|%)?$""", RegexOption.IGNORE_CASE)
                            .matchEntire(token) ?: return false
                        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                            it.isFinite() && it >= 0f && it <= 4096f
                        } ?: return false
                        if (match.groupValues[2].equals("%", ignoreCase = true) && number > 1600f) return false
                    }
                    thickness = true
                }
                else -> {
                    if (color || !isNativeDecorationColorToken(token)) return false
                    color = true
                }
            }
        }
        return true
    }

    private fun isNativeDecorationColorToken(token: String): Boolean {
        if (token.equals("currentColor", ignoreCase = true)) return true
        if (runCatching { android.graphics.Color.parseColor(token) }.isSuccess) return true
        val match = Regex("""(?i)^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*((?:\d+(?:\.\d*)?|\.\d+)))?\s*\)$""")
            .matchEntire(token) ?: return false
        if ((1..3).any { match.groupValues[it].toIntOrNull()?.let { channel -> channel in 0..255 } != true }) {
            return false
        }
        val alpha = match.groupValues[4]
        return alpha.isBlank() || alpha.toFloatOrNull()?.let { it.isFinite() && it in 0f..1f } == true
    }

    private fun isNativeFontStyleValue(value: String): Boolean {
        val normalized = value.trim().lowercase()
        if (normalized in setOf("normal", "italic", "oblique")) return true
        val match = Regex("""^oblique\s+([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))deg$""")
            .matchEntire(normalized) ?: return false
        val angle = match.groupValues[1].toFloatOrNull() ?: return false
        return angle.isFinite() && kotlin.math.abs(angle) <= 30f
    }

    private fun isNativeTextShadowValue(value: String): Boolean {
        if (value.equals("none", ignoreCase = true)) return true
        val layers = splitCssCommaSeparated(value)
        return layers.size in 1..4 && layers.all(::isNativeTextShadowLayerValue)
    }

    private fun isNativeTextShadowLayerValue(value: String): Boolean {
        val tokens = splitCssWhitespaceTokens(value)
        if (tokens.isEmpty()) return false
        var colorSeen = false
        val lengths = ArrayList<Float>(3)
        for (token in tokens) {
            if (isNativeDecorationColorToken(token)) {
                if (colorSeen) return false
                colorSeen = true
                continue
            }
            val match = Regex("""^([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em)?$""", RegexOption.IGNORE_CASE)
                .matchEntire(token) ?: return false
            val unit = match.groupValues[2].lowercase()
            val limit = if (unit == "em") MAX_CSS_RELATIVE_SCALE else 4096f
            val number = match.groupValues[1].toFloatOrNull()
                ?.takeIf { it.isFinite() && kotlin.math.abs(it) <= limit } ?: return false
            if (unit.isEmpty() && number != 0f) return false
            if (lengths.size >= 3) return false
            if (lengths.size == 2 && number < 0f) return false
            lengths += number
        }
        return lengths.size in 2..3
    }

    private fun splitCssCommaSeparated(value: String): List<String> {
        val parts = ArrayList<String>()
        var depth = 0
        var quote: Char? = null
        var escaped = false
        var start = 0
        for (index in value.indices) {
            val char = value[index]
            if (escaped) { escaped = false; continue }
            if (char == '\\') { escaped = true; continue }
            if (quote != null) { if (char == quote) quote = null; continue }
            when (char) {
                '\'', '"' -> quote = char
                '(' -> depth++
                ')' -> { if (depth == 0) return emptyList(); depth-- }
                ',' -> if (depth == 0) {
                    val part = value.substring(start, index).trim()
                    if (part.isEmpty()) return emptyList()
                    parts += part
                    start = index + 1
                }
            }
        }
        if (depth != 0 || quote != null || escaped) return emptyList()
        val last = value.substring(start).trim()
        if (last.isEmpty()) return emptyList()
        parts += last
        return parts
    }

    private fun splitCssWhitespaceTokens(value: String): List<String> {
        val tokens = ArrayList<String>()
        var depth = 0
        var start = -1
        value.forEachIndexed { index, char ->
            if (start < 0 && !char.isWhitespace()) start = index
            when (char) {
                '(' -> depth++
                ')' -> { if (depth == 0) return emptyList(); depth-- }
                else -> if (char.isWhitespace() && depth == 0 && start >= 0) {
                    tokens += value.substring(start, index)
                    start = -1
                }
            }
        }
        if (depth != 0) return emptyList()
        if (start >= 0) tokens += value.substring(start)
        return tokens
    }

    private fun isNativeTextDecorationValue(value: String): Boolean {
        val tokens = value.lowercase()
            .split(Regex("""[\t\n\u000C\r ]+"""))
            .filter(String::isNotEmpty)
        if (tokens.isEmpty()) return false
        if ("none" in tokens) return tokens.size == 1
        return tokens.size == tokens.toSet().size &&
            tokens.all { it == "underline" || it == "line-through" || it == "overline" }
    }

    private fun isNativeTextUnderlineOffsetValue(value: String): Boolean {
        if (value.equals("auto", ignoreCase = true)) return true
        val match = Regex("""^([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(value.trim()) ?: return false
        val number = match.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() && kotlin.math.abs(it) <= 4096f }
            ?: return false
        return when (match.groupValues[2].lowercase()) {
            "px", "pt" -> true
            "em" -> kotlin.math.abs(number) <= 16f
            "%" -> kotlin.math.abs(number) <= 1600f
            "" -> number == 0f
            else -> false
        }
    }

    private val NATIVE_BOX_INSET_PROPERTIES = setOf(
        "margin-left", "padding-left", "margin-top", "padding-top", "margin-bottom", "padding-bottom",
    )
    private val NATIVE_TRAILING_BOX_INSET_PROPERTIES = setOf("margin-right", "padding-right")
    private val NATIVE_ZERO_BOX_INSET_PROPERTIES = setOf("margin", "padding")
    private val NATIVE_ZERO_BOX_INSET_VALUES = setOf("0", "0px", "0pt", "0%")

    private fun isNativeTrailingBoxInsetValue(value: String): Boolean =
        value.trim().lowercase() in NATIVE_ZERO_BOX_INSET_VALUES || isNativeBoxInsetValue(value)

    private fun activeCss(context: Context): String = runCatching {
        val prefs = context.getSharedPreferences("reader_css_profiles", Context.MODE_PRIVATE)
        val rawProfiles = prefs.getString("profiles_v1", "[]") ?: "[]"
        require(rawProfiles.length <= MAX_PROFILE_JSON_CHARS) { "Reader CSS profile data exceeds the safe read limit" }
        val profiles = JSONArray(rawProfiles)
        val rules = buildList {
            for (i in 0 until profiles.length()) {
                if (size >= MAX_ACTIVE_RULES) break
                val profile = profiles.optJSONObject(i) ?: continue
                if (!profile.optBoolean("enabled", false)) continue
                val profileRules = profile.optJSONArray("rules") ?: continue
                for (j in 0 until profileRules.length()) {
                    if (size >= MAX_ACTIVE_RULES) break
                    val rule = profileRules.optJSONObject(j) ?: continue
                    add(rule.optString("selector") to rule.optString("css"))
                }
            }
        }
        renderRules(rules)
    }.getOrDefault("")

    /** Applies valid rules in profile/list order; rejected rules do not consume the render budget. */
    internal fun renderRules(
        rules: List<Pair<String, String>>,
        maxRules: Int = MAX_ACTIVE_RULES,
        maxChars: Int = MAX_ACTIVE_CSS_CHARS,
    ): String {
        if (maxRules <= 0 || maxChars <= 0) return ""
        return buildString {
            var applied = 0
            for ((selectorRaw, declarationsRaw) in rules) {
                if (applied >= maxRules) break
                val selector = sanitizeSelector(selectorRaw) ?: continue
                val declarations = sanitizeDeclarations(declarationsRaw)
                if (declarations.isEmpty()) continue
                val renderedRule = "${scopeSelector(selector)}{$declarations}\n"
                if (length + renderedRule.length > maxChars) break
                append(renderedRule)
                applied++
            }
        }
    }

    internal fun duplicateSelectorGroups(selectorLabels: List<Pair<String, String>>): Map<String, List<String>> {
        return selectorLabels.mapNotNull { (rawSelector, label) ->
            val selector = sanitizeSelector(rawSelector) ?: return@mapNotNull null
            selector to label
        }.groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }
    }

    internal fun scopeSelector(selector: String): String {
        // Scope each top-level selector independently. A comma inside :not(...)
        // or an attribute value is not a selector-group separator.
        return splitSelectorGroups(selector).joinToString(", ") { group ->
            val value = group.trim()
            val rootPrefix = ".reader-root"
            val isRootSelector = value.startsWith(rootPrefix) &&
                (value.length == rootPrefix.length ||
                    value[rootPrefix.length] in charArrayOf(' ', '.', '#', ':', '[', '>', '+', '~'))
            if (isRootSelector) value else "$rootPrefix $value"
        }
    }

    private fun hasBalancedSelectorSyntax(selector: String): Boolean {
        var parentheses = 0
        var brackets = 0
        var quote: Char? = null
        selector.forEach { char ->
            if (quote != null) {
                if (char == quote) quote = null
            } else {
                when (char) {
                    '\'', '"' -> quote = char
                    '(' -> parentheses++
                    ')' -> {
                        if (parentheses == 0) return false
                        parentheses--
                    }
                    '[' -> brackets++
                    ']' -> {
                        if (brackets == 0) return false
                        brackets--
                    }
                    // Group emptiness is checked after splitting below.
                    ',' -> Unit
                }
            }
        }
        if (quote != null || parentheses != 0 || brackets != 0) return false
        val groups = splitSelectorGroups(selector)
        return groups.isNotEmpty() && groups.all { it.isNotBlank() }
    }

    private fun splitSelectorGroups(selector: String): List<String> {
        val groups = mutableListOf<String>()
        var start = 0
        var parentheses = 0
        var brackets = 0
        var quote: Char? = null
        selector.forEachIndexed { index, char ->
            if (quote != null) {
                if (char == quote && (index == 0 || selector[index - 1] != '\\')) quote = null
            } else {
                when {
                    char.code == 39 || char == '"' -> quote = char
                    char == '(' -> parentheses++
                    char == ')' -> parentheses--
                    char == '[' -> brackets++
                    char == ']' -> brackets--
                    char == ',' && parentheses == 0 && brackets == 0 -> {
                        groups += selector.substring(start, index)
                        start = index + 1
                    }
                }
            }
        }
        groups += selector.substring(start)
        return groups
    }
    internal fun sanitizeSelector(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty() || value.length > 240) return null
        if (value.contains('<') || value.contains("</")) return null
        if (!value.matches(Regex("""[A-Za-z0-9_#.*,\s>+~:()\[\]='\-]+"""))) return null
        if (!hasBalancedSelectorSyntax(value)) return null
        if (value.contains("url", true) || value.contains("expression", true) ||
            value.contains("@") || value.contains("{") || value.contains("}")) return null
        return value
    }

    private data class ImportantPriorityValue(val value: String, val important: Boolean)

    /**
     * Extract only a terminal CSS priority marker. The keyword is case-insensitive and
     * may be separated from ! by CSS whitespace; values containing the word elsewhere
     * remain subject to the existing conservative value sanitizer.
     */
    private fun parseImportantPriority(raw: String): ImportantPriorityValue {
        val value = raw.trim()
        var cursor = value.length
        while (cursor > 0 && value[cursor - 1].isWhitespace()) cursor--
        val keywordStart = cursor - "important".length
        if (keywordStart < 0 ||
            !value.regionMatches(keywordStart, "important", 0, "important".length, ignoreCase = true)
        ) return ImportantPriorityValue(value, false)

        cursor = keywordStart
        while (cursor > 0 && value[cursor - 1].isWhitespace()) cursor--
        if (cursor == 0 || value[cursor - 1] != '!') return ImportantPriorityValue(value, false)

        val declarationValue = value.substring(0, cursor - 1).trimEnd()
        if (declarationValue.isEmpty()) return ImportantPriorityValue(value, false)
        return ImportantPriorityValue(declarationValue, true)
    }

    internal fun sanitizeDeclarations(raw: String): String {
        if (raw.length > 4000) return ""
        return raw.split(';').mapNotNull { declaration ->
            val colon = declaration.indexOf(':')
            if (colon <= 0) return@mapNotNull null
            val property = declaration.substring(0, colon).trim().lowercase()
            val priorityValue = parseImportantPriority(declaration.substring(colon + 1))
            val value = priorityValue.value
            if (property !in allowedProperties || value.isEmpty() || value.length > 160) return@mapNotNull null
            if (!value.matches(Regex("""[A-Za-z0-9_#%.*,\s>+~:()\[\]='\-]+"""))) return@mapNotNull null
            if (value.contains("url", true) || value.contains("expression", true) ||
                value.contains("javascript", true) || value.contains("important", true)) return@mapNotNull null
            "$property:$value${if (priorityValue.important) " !important" else ""}"
        }.joinToString(";")
    }

    private fun isSafeDocumentBaseUrl(value: String): Boolean = runCatching {
        val uri = java.net.URI(value)
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)

    private fun escape(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;")
        .replace("'", "&#39;")
}
