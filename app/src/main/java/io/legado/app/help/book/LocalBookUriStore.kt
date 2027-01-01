package io.legado.app.help.book

import android.content.Context
import android.net.Uri
import java.security.MessageDigest

/** Persistent user-selected file URI mapping, keyed by the immutable Legado book identity. */
internal object LocalBookUriStore {
    private const val PREFS_NAME = "badcat_local_book_uri_v1"

    private fun key(bookUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(bookUrl.toByteArray(Charsets.UTF_8))
        return "uri_" + digest.joinToString("") { "%02x".format(it) }
    }

    fun get(context: Context, bookUrl: String): Uri? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key(bookUrl), null)
            ?.takeIf(String::isNotBlank)
            ?.let { Uri.parse(it) }

    fun put(context: Context, bookUrl: String, uri: Uri) {
        check(bookUrl.isNotBlank()) { "bookUrl identity must not be blank" }
        check(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(key(bookUrl), uri.toString()).commit()) {
            "无法保存本地书籍文件位置"
        }
    }

    fun remove(context: Context, bookUrl: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(key(bookUrl)).commit()
    }
}
