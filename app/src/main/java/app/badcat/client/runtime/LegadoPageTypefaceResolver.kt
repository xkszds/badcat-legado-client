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

    /** Pinned ChapterProvider uses additive titleSize and legacy titleBold fallback semantics. */
    fun titleTextSizeSp(bodySizeSp: Float, titleSizeOffsetSp: Int): Float =
        bodySizeSp + titleSizeOffsetSp

    internal fun bodyWeightValue(textBold: Int): Int = when (textBold) {
        1 -> Typeface.BOLD
        2 -> LIGHT_WEIGHT
        else -> Typeface.NORMAL
    }

    internal fun titleWeightValue(titleBold: Int, textBold: Int): Int = when (titleBold) {
        0 -> Typeface.NORMAL
        1 -> Typeface.BOLD
        2 -> LIGHT_WEIGHT
        else -> if (textBold == 2) Typeface.NORMAL else Typeface.BOLD
    }

    fun bodyWeight(base: Typeface, textBold: Int): Typeface =
        applyWeight(base, bodyWeightValue(textBold))

    fun titleWeight(base: Typeface, titleBold: Int, textBold: Int): Typeface =
        applyWeight(base, titleWeightValue(titleBold, textBold))

    private fun applyWeight(base: Typeface, weight: Int): Typeface =
        if (weight == LIGHT_WEIGHT) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(base, LIGHT_WEIGHT, false)
            } else {
                Typeface.create(base, Typeface.NORMAL)
            }
        } else {
            Typeface.create(base, weight)
        }

    private const val LIGHT_WEIGHT = 300
}
