package io.legado.app.help.webView

import java.util.UUID

/** Pinned WebView JavaScript interface names, retained for safe pool cleanup. */
object WebViewJavascriptInterfaceNames {
    private fun randomLetter(): Char = "abcdefghijklmnopqrstuvwxyz".random()

    private val uuid by lazy { UUID.randomUUID().toString().replace('-', randomLetter()).chunked(6) }
    private val uuid2 by lazy { UUID.randomUUID().toString().replace('-', randomLetter()).chunked(6) }

    val nameJava by lazy { randomLetter() + uuid[1] + uuid2[1] }
    val nameCache by lazy { randomLetter() + uuid[2] + uuid2[2] }
    val nameSource by lazy { randomLetter() + uuid[3] + uuid2[3] }
    val nameBasic by lazy { randomLetter() + uuid[4] + uuid2[4] }
    val jsBridgeResult by lazy { randomLetter() + uuid[5] + uuid2[5] }
}
