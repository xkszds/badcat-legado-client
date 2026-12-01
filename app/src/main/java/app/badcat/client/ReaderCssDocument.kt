package app.badcat.client

import android.content.Context
import org.json.JSONArray

/** Builds a local, script-free reader document and applies bounded user CSS profiles. */
internal object ReaderCssDocument {
    // 100 profiles × 120 child selectors; keep rendering bounded without truncating valid saved profiles.
    private const val MAX_ACTIVE_RULES = 12_000
    private const val MAX_ACTIVE_CSS_CHARS = 1_000_000
    private const val MAX_PROFILE_JSON_CHARS = 8 * 1024 * 1024
    private val allowedProperties = setOf(
        "color", "background-color", "font-size", "font-weight", "font-style",
        "font-family", "font-variant", "line-height", "letter-spacing", "word-spacing",
        "text-align", "text-indent", "text-decoration", "text-transform",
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
        "hyphens", "direction", "writing-mode",
        "white-space", "word-break", "overflow-wrap", "opacity",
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
    ): String {
        val css = activeCss(context)
        val layoutPrefs = context.getSharedPreferences("badcat_reading_progress", Context.MODE_PRIVATE)
        val layout = ReaderLayoutOptions.normalize(
            fontFamily = layoutPrefs.getString("reader_font_family", "sans").orEmpty(),
            textAlignment = layoutPrefs.getString("reader_text_alignment", "justify").orEmpty(),
            textIndentEm = layoutPrefs.getFloat("reader_text_indent", 2f),
            paragraphSpacingEm = layoutPrefs.getFloat("reader_paragraph_spacing", 1.15f),
            horizontalPaddingDp = layoutPrefs.getInt("reader_horizontal_padding", 20),
        )
        val horizontalPaddingPx = (layout.horizontalPaddingDp * context.resources.displayMetrics.density).toInt()
        val paragraphs = text.replace("\r\n", "\n").replace('\r', '\n')
            .lineSequence()
            .map(String::trim)
            .filter(String::isNotBlank)
            .joinToString("") { "<p class=\"reader-paragraph\">${escape(it)}</p>" }
        val bg = String.format("#%06X", 0xFFFFFF and background)
        val fg = String.format("#%06X", 0xFFFFFF and foreground)
        val bookTitleMarkup = bookTitle.takeIf(String::isNotBlank)?.let {
            """<div class="reader-book-title">${escape(it)}</div>"""
        }.orEmpty()
        val chapterTitleMarkup = chapterTitle.takeIf(String::isNotBlank)?.let {
            """<h1 class="reader-chapter-title">${escape(it)}</h1>"""
        }.orEmpty()
        return """
            <!doctype html><html><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
            <style>
            html,body{margin:0;padding:0;background:$bg;color:$fg}
            body{font-size:${textSizeSp * context.resources.displayMetrics.scaledDensity}px;line-height:$lineSpacing;font-family:${layout.fontFamilyCss}}
            .reader-root{padding:16px ${horizontalPaddingPx}px 28px;overflow-wrap:anywhere}
            .reader-header{margin:0 0 1.5em}
            .reader-book-title{font-size:.78em;color:inherit;opacity:.72;margin-bottom:.5em}
            .reader-chapter-title{font-size:1.25em;line-height:1.4;font-weight:600;margin:0 0 1em;text-indent:0}
            .reader-content{min-width:0;text-align:${layout.textAlignCss}}
            .reader-paragraph{margin:0 0 ${layout.paragraphSpacingEm}em 0;text-indent:${layout.textIndentEm}em;white-space:normal}
            .reader-footer{margin-top:2em;padding:1em 0;text-align:center;font-size:.8em;opacity:.6}
            $css
            </style></head><body><main class="reader-root">
            <header class="reader-header">$bookTitleMarkup$chapterTitleMarkup</header>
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

    internal fun sanitizeDeclarations(raw: String): String {
        if (raw.length > 4000) return ""
        return raw.split(';').mapNotNull { declaration ->
            val colon = declaration.indexOf(':')
            if (colon <= 0) return@mapNotNull null
            val property = declaration.substring(0, colon).trim().lowercase()
            val value = declaration.substring(colon + 1).trim()
            if (property !in allowedProperties || value.isEmpty() || value.length > 160) return@mapNotNull null
            if (!value.matches(Regex("""[A-Za-z0-9_#%.*,\s>+~:()\[\]='\-]+"""))) return@mapNotNull null
            if (value.contains("url", true) || value.contains("expression", true) ||
                value.contains("javascript", true) || value.contains("important", true)) return@mapNotNull null
            "$property:$value"
        }.joinToString(";")
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;")
        .replace("'", "&#39;")
}
