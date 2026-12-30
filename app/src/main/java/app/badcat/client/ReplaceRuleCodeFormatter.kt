package app.badcat.client

import android.util.Base64
import io.legado.app.constant.AppPattern
import io.legado.app.help.http.BackstageWebView
import splitties.init.appCtx

/**
 * Pinned Legado-compatible JavaScript formatting for replacement-rule scripts.
 *
 * The formatter is bundled in the APK and evaluated in a local-only WebView document.
 * No formatter CDN, source URL, user HTML, or user-controlled resource is loaded.
 */
internal object ReplaceRuleCodeFormatter {
    private val beautifyJs: String by lazy {
        appCtx.assets.open("scripts/beautify.min.js").bufferedReader().use { it.readText() }
    }

    suspend fun format(text: String): String =
        formatReplaceRuleScript(text, ::formatJavaScript)

    private suspend fun formatJavaScript(source: String): String? {
        if (source.isBlank()) return source
        val encoded = Base64.encodeToString(
            source.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP,
        )
        val html = """
            <!doctype html>
            <html><head><meta charset="utf-8">
            <meta http-equiv="Content-Security-Policy"
                content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'none'; img-src 'none'; font-src 'none'; media-src 'none'; frame-src 'none'; object-src 'none'; base-uri 'none'; form-action 'none'">
            </head><body>
            <script>$beautifyJs</script>
            <script>
                (function() {
                    var binary = atob("$encoded");
                    var bytes = new Uint8Array(binary.length);
                    for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
                    var source = new TextDecoder("utf-8").decode(bytes);
                    window.result = js_beautify(source, {
                        indent_size: 4,
                        indent_char: " ",
                        preserve_newlines: true,
                        max_preserve_newlines: 5,
                        brace_style: "collapse",
                        space_before_conditional: true,
                        unescape_strings: false,
                        jslint_happy: false,
                        end_with_newline: false,
                        wrap_line_length: 0,
                        comma_first: false
                    });
                })();
            </script></body></html>
        """.trimIndent()
        return BackstageWebView(
            html = html,
            javaScript = "window.result",
            timeout = 5_000L,
            isRule = false,
        ).getStrResponse().body
    }
}

internal suspend fun formatReplaceRuleScript(
    text: String,
    formatter: suspend (String) -> String?,
): String {
    if (text.isBlank()) return text
    formatRuleExpression(text, formatter)?.let { return it }

    val result = StringBuilder()
    var cursor = 0
    var foundWrapper = false
    while (cursor < text.length) {
        val jsTagStart = text.indexOf("<js>", cursor)
        val atJsStart = text.indexOf("@js:", cursor)
        val atWebJsStart = text.indexOf("@webjs:", cursor)
        val nextStart = listOf(jsTagStart, atJsStart, atWebJsStart)
            .filter { it >= 0 }
            .minOrNull() ?: break

        if (nextStart > cursor) {
            val prefix = text.substring(cursor, nextStart).trim()
            if (prefix.isNotEmpty()) {
                if (result.isNotEmpty()) result.append('\n')
                result.append(prefix)
            }
        }
        when (nextStart) {
            jsTagStart -> {
                val jsTagEnd = text.indexOf("</js>", jsTagStart + 4)
                if (jsTagEnd < 0) return text
                val formatted = formatter(text.substring(jsTagStart + 4, jsTagEnd)) ?: return text
                if (result.isNotEmpty()) result.append('\n')
                result.append("<js>\n").append(formatted).append("\n</js>")
                cursor = jsTagEnd + 5
            }
            atJsStart -> {
                val formatted = formatter(text.substring(atJsStart + 4)) ?: return text
                if (result.isNotEmpty()) result.append('\n')
                result.append("@js:\n").append(formatted)
                cursor = text.length
            }
            else -> {
                val formatted = formatter(text.substring(atWebJsStart + 7)) ?: return text
                if (result.isNotEmpty()) result.append('\n')
                result.append("@webjs:\n").append(formatted)
                cursor = text.length
            }
        }
        foundWrapper = true
    }

    if (!foundWrapper) return formatter(text) ?: text
    if (cursor < text.length) {
        val suffix = text.substring(cursor).trim()
        if (suffix.isNotEmpty()) {
            if (result.isNotEmpty()) result.append('\n')
            result.append(suffix)
        }
    }
    return result.toString()
}

internal suspend fun formatRuleExpression(
    text: String,
    formatter: suspend (String) -> String?,
): String? {
    val matcher = AppPattern.EXP_PATTERN.matcher(text.trim())
    if (!matcher.matches()) return null
    val body = matcher.group(1).trim()
    val formattedBody = if (body.isEmpty()) body else formatter(body) ?: body
    return "{{$formattedBody}}"
}
