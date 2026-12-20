package io.legado.app.help

import android.content.Context
import java.io.File
import java.security.MessageDigest
import io.legado.app.modelruntime.host.RuleBigDataStore
import io.legado.app.modelruntime.host.RuleBigDataStoreProvider

/**
 * Android host adapter for the pinned Book/BaseBook/BookChapter large-variable paths.
 *
 * The Book and Chapter file layout follows Legado's externalFiles/ruleData tree. Database
 * orphan cleanup and RSS-owner cleanup remain separate host integration work.
 */
object RuleBigDataHelp : RuleBigDataStore {
    private val accessLock = Any()
    @Volatile private var bookData: File? = null
    @Volatile private var rssData: File? = null

    fun install(context: Context) {
        val appContext = context.applicationContext
        val externalFiles = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        val root = File(externalFiles, "ruleData")
        val book = File(root, "book")
        val rss = File(root, "rss")
        check((book.exists() || book.mkdirs()) && (rss.exists() || rss.mkdirs())) {
            "Unable to create Legado rule-data directories"
        }
        synchronized(accessLock) {
            bookData = book
            rssData = rss
        }
        RuleBigDataStoreProvider.install(this)
    }

    override fun putBookVariable(bookUrl: String, key: String, value: String?) {
        synchronized(accessLock) {
            val directory = bookDirectory(bookUrl)
            val file = File(directory, "${md5(key)}.txt")
            if (value == null) {
                file.delete()
            } else {
                check(directory.exists() || directory.mkdirs()) { "Unable to create book rule-data directory" }
                file.writeText(value)
                val marker = File(directory, "bookUrl.txt")
                if (!marker.exists()) marker.writeText(bookUrl)
            }
        }
    }

    fun hasBookVariable(bookUrl: String, key: String): Boolean = synchronized(accessLock) {
        File(bookDirectory(bookUrl), "${md5(key)}.txt").isFile
    }

    override fun getBookVariable(bookUrl: String, key: String?): String? = synchronized(accessLock) {
        File(bookDirectory(bookUrl), "${md5(key)}.txt").takeIf { it.isFile }?.readText()
    }

    override fun putChapterVariable(bookUrl: String, chapterUrl: String, key: String, value: String?) {
        synchronized(accessLock) {
            val bookDirectory = bookDirectory(bookUrl)
            val directory = File(bookDirectory, md5(chapterUrl))
            val file = File(directory, "${md5(key)}.txt")
            if (value == null) {
                file.delete()
            } else {
                check(directory.exists() || directory.mkdirs()) { "Unable to create chapter rule-data directory" }
                file.writeText(value)
                val marker = File(bookDirectory, "bookUrl.txt")
                if (!marker.exists()) marker.writeText(bookUrl)
            }
        }
    }

    override fun getChapterVariable(bookUrl: String, chapterUrl: String, key: String): String? =
        synchronized(accessLock) {
            File(File(bookDirectory(bookUrl), md5(chapterUrl)), "${md5(key)}.txt")
                .takeIf { it.isFile }
                ?.readText()
        }

    fun getDanmakuFile(bookUrl: String, chapterUrl: String): File? =
        synchronized(accessLock) {
            File(File(bookDirectory(bookUrl), md5(chapterUrl)), "${md5("danmaku")}.txt")
                .takeIf { it.isFile }
        }

    fun putRssVariable(origin: String, link: String, key: String, value: String?) {
        synchronized(accessLock) {
            val originDirectory = File(requireRssData(), md5(origin))
            val linkDirectory = File(originDirectory, md5(link))
            val file = File(linkDirectory, "${md5(key)}.txt")
            if (value == null) {
                file.delete()
            } else {
                check(linkDirectory.exists() || linkDirectory.mkdirs()) { "Unable to create RSS rule-data directory" }
                file.writeText(value)
                val originMarker = File(originDirectory, "origin.txt")
                if (!originMarker.exists()) originMarker.writeText(origin)
                val linkMarker = File(linkDirectory, "origin.txt")
                if (!linkMarker.exists()) linkMarker.writeText(link)
            }
        }
    }

    fun getRssVariable(origin: String, link: String, key: String): String? =
        synchronized(accessLock) {
            File(File(File(requireRssData(), md5(origin)), md5(link)), "${md5(key)}.txt")
                .takeIf { it.isFile }
                ?.readText()
        }

    private fun bookDirectory(bookUrl: String): File = File(requireBookData(), md5(bookUrl))
    private fun requireBookData(): File = checkNotNull(bookData) { "RuleBigDataHelp.install(context) must be called first" }
    private fun requireRssData(): File = checkNotNull(rssData) { "RuleBigDataHelp.install(context) must be called first" }

    private fun md5(value: String?): String =
        MessageDigest.getInstance("MD5")
            .digest(value.orEmpty().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
