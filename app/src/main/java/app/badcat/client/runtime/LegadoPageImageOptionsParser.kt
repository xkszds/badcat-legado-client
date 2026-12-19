package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

/** One inline image that has been resolved without performing image/cache I/O. */
internal data class LegadoPageInlineImage(
    val reference: LegadoPageChapterContentPlan.ImageReference,
    val placeholderChar: Char,
    val click: String?,
    val imageSize: LegadoPageImageSize?,
)

/**
 * Parses the pinned AnalyzeUrl URL-option suffix and resolves only inline styles.
 * Non-inline styles are left to the dedicated page-image producer.
 */
internal object LegadoPageImageOptionsParser {

    private data class Options(
        val style: String?,
        val width: String?,
        val click: String?,
    )

    fun resolveInline(
        image: LegadoPageChapterContentPlan.ImageReference,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageInlineImage? {
        require(visibleWidthPx > 0)
        val capturedSize = imageSizes[image.source]
        if (globalImageStyle.equals("TEXT", ignoreCase = true)) {
            // Pinned global TEXT mode bypasses per-image URL options and uses srcReplaceChar.
            return LegadoPageInlineImage(
                reference = image,
                placeholderChar = SRC_REPLACE_CHAR,
                click = null,
                imageSize = capturedSize,
            )
        }

        val options = parseOptions(image.source)
        if (!options.width.isNullOrBlank() && capturedSize == null) return null
        val scaledSize = applyWidth(capturedSize, options.width, visibleWidthPx)
        if (!options.width.isNullOrBlank() && scaledSize == null) return null
        val resolvedStyle = options.style ?: if (
            scaledSize != null && scaledSize.widthPx < SMALL_IMAGE_LIMIT_PX &&
            scaledSize.heightPx < SMALL_IMAGE_LIMIT_PX
        ) {
            "text"
        } else {
            globalImageStyle
        }

        val placeholder = when (resolvedStyle) {
            "text" -> SRC_REPLACE_CHAR
            "TEXT" -> REVIEW_CHAR
            else -> return null
        }
        return LegadoPageInlineImage(
            reference = image,
            placeholderChar = placeholder,
            click = options.click,
            imageSize = scaledSize,
        )
    }

    private fun parseOptions(source: String): Options {
        val matcher = AnalyzeUrl.paramPattern.matcher(source)
        if (!matcher.find()) return Options(null, null, null)
        val optionMap = runCatching {
            GSON.fromJsonObject<Map<String, String>>(source.substring(matcher.end())).getOrNull()
        }.getOrNull()
        return Options(
            style = optionMap?.get("style"),
            width = optionMap?.get("width"),
            click = optionMap?.get("click"),
        )
    }

    private fun applyWidth(
        size: LegadoPageImageSize?,
        widthValue: String?,
        visibleWidthPx: Int,
    ): LegadoPageImageSize? {
        if (size == null || widthValue.isNullOrBlank()) return size
        val widthPx = if (widthValue.endsWith("%")) {
            widthValue.dropLast(1).toIntOrNull()?.let { visibleWidthPx * it / 100 }
        } else {
            widthValue.toIntOrNull()
        } ?: return size
        val heightPx = (size.heightPx.toLong() * widthPx / size.widthPx).toInt()
        return if (widthPx > 0 && heightPx > 0) {
            LegadoPageImageSize(widthPx, heightPx)
        } else {
            null
        }
    }

    private const val SMALL_IMAGE_LIMIT_PX = 80
    private const val SRC_REPLACE_CHAR = '袮'
    private const val REVIEW_CHAR = '꧁'
}
