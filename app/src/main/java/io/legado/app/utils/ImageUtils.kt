package io.legado.app.utils

import io.legado.app.constant.AppLog
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.RssSource
import java.io.ByteArrayInputStream
import java.io.InputStream

/** Pinned Legado image decryption dispatch for cover and manga content images. */
object ImageUtils {

    fun decode(
        src: String,
        bytes: ByteArray,
        isCover: Boolean,
        source: BaseSource?,
        book: Book? = null,
    ): ByteArray? {
        val ruleJs = getRuleJs(source, isCover)
        if (ruleJs.isNullOrBlank()) return bytes
        return runCatching {
            source?.evalJS(ruleJs) {
                put("book", book)
                put("result", bytes)
                put("src", src)
            } as ByteArray
        }.onFailure {
            AppLog.putDebug("$src 解密错误", it)
        }.getOrNull()
    }

    fun decode(
        src: String,
        inputStream: InputStream,
        isCover: Boolean,
        source: BaseSource?,
        book: Book? = null,
    ): InputStream? {
        val ruleJs = getRuleJs(source, isCover)
        if (ruleJs.isNullOrBlank()) return inputStream
        return runCatching {
            val bytes = source?.evalJS(ruleJs) {
                put("book", book)
                put("result", inputStream)
                put("src", src)
            } as ByteArray
            ByteArrayInputStream(bytes)
        }.onFailure {
            AppLog.putDebug("$src 解密错误", it)
        }.getOrNull()
    }

    fun skipDecode(source: BaseSource?, isCover: Boolean): Boolean =
        getRuleJs(source, isCover).isNullOrBlank()

    private fun getRuleJs(source: BaseSource?, isCover: Boolean): String? =
        when (source) {
            is BookSource -> if (isCover) source.coverDecodeJs else source.getContentRule().imageDecode
            is RssSource -> source.coverDecodeJs
            else -> null
        }
}
