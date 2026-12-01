package app.badcat.client

/** Builds a non-executable reader diagnostic document from untrusted source messages. */
object ReaderErrorDocument {
    fun build(message: String): String {
        val escaped = message
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
        return """
            <!doctype html>
            <html><head><meta charset="utf-8"></head>
            <body style="padding:24px;font-family:sans-serif;line-height:1.7;color:#777">
              <p>$escaped</p>
            </body></html>
        """.trimIndent()
    }
}
