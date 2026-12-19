package app.badcat.client.runtime

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import io.legado.app.utils.RealPathUtil

/**
 * Resolves the same user-selected TTF/OTF path and content URI as pinned ChapterProvider.
 * Font loading is completed before immutable paint metrics are captured for pagination.
 */
internal object LegadoPageTypefaceResolver {

    fun systemFallback(systemTypefaces: Int): Typeface = when (systemTypefaces) {
        1 -> Typeface.SERIF
        2 -> Typeface.MONOSPACE
        else -> Typeface.SANS_SERIF
    }

    fun resolve(
        context: Context,
        fontPath: String,
        fallback: Typeface,
        onInvalid: () -> Unit = {},
    ): Typeface {
        if (fontPath.isBlank()) return fallback
        return runCatching {
            val uri = Uri.parse(fontPath)
            when {
                uri.scheme.equals("content", ignoreCase = true) &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                        ?: error("Unable to open selected font URI")
                    descriptor.use { Typeface.Builder(it.fileDescriptor).build() }
                }
                uri.scheme.equals("content", ignoreCase = true) -> {
                    val path = RealPathUtil.getPath(context, uri)
                        ?: error("Unable to resolve selected font URI")
                    Typeface.createFromFile(path)
                }
                else -> Typeface.createFromFile(fontPath)
            }
        }.getOrElse {
            onInvalid()
            fallback
        }
    }

    fun bodyWeight(base: Typeface, textBold: Int): Typeface = when (textBold) {
        1 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, 900, false)
        } else Typeface.create(base, Typeface.BOLD)
        2 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, 300, false)
        } else Typeface.create(base, Typeface.NORMAL)
        else -> Typeface.create(base, Typeface.NORMAL)
    }

    fun titleWeight(base: Typeface, titleBold: Int, textBold: Int): Typeface = when (titleBold) {
        0 -> Typeface.create(base, Typeface.NORMAL)
        1 -> Typeface.create(base, Typeface.BOLD)
        2 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, 300, false)
        } else Typeface.create(base, Typeface.NORMAL)
        else -> when (textBold) {
            1 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(base, 900, false)
            } else Typeface.create(base, Typeface.BOLD)
            else -> Typeface.create(base, Typeface.NORMAL)
        }
    }
}
