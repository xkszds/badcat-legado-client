package io.legado.app.help.http

import io.legado.app.utils.EncodingDetect
import io.legado.app.utils.Utf8BomUtils
import okhttp3.MediaType
import okhttp3.ResponseBody
import okio.BufferedSource
import okio.buffer
import okio.source
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

/**
 * Pinned Legado ResponseBody helpers. Body consumption remains caller-owned.
 */
fun ResponseBody.text(encode: String? = null): String {
    val responseBytes = Utf8BomUtils.removeUTF8BOM(bytes())
    var charsetName: String? = encode

    charsetName?.let {
        return String(responseBytes, Charset.forName(it))
    }

    contentType()?.charset()?.let { charset ->
        return String(responseBytes, charset)
    }

    charsetName = EncodingDetect.getHtmlEncode(responseBytes)
    return String(responseBytes, Charset.forName(charsetName))
}

fun ResponseBody.decompressed(): ResponseBody {
    if (contentType()?.toString() != "application/zip") return this

    val zipStream = ZipInputStream(byteStream())
    try {
        zipStream.nextEntry
    } catch (failure: Exception) {
        zipStream.close()
        throw failure
    }
    val decompressedSource = zipStream.source().buffer()
    return object : ResponseBody() {
        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = -1
        override fun source(): BufferedSource = decompressedSource
    }
}
