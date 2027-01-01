package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.AnalyzeUrl
import com.google.gson.JsonParser

/** Compatibility view for callers that consume only an inline placeholder. */
internal data class LegadoPageInlineImage(
    val reference: LegadoPageChapterContentPlan.ImageReference,
    val placeholderChar: Char,
    val click: String?,
    val imageSize: LegadoPageImageSize?,
    val reviewCount: Int? = null,
)

/** One image resolved only from immutable request inputs; no image/cache I/O occurs here. */
internal data class LegadoPageResolvedImage(
    val reference: LegadoPageChapterContentPlan.ImageReference,
    val style: String,
    val click: String?,
    val imageSize: LegadoPageImageSize?,
    val placeholderChar: Char?,
    val reviewCount: Int? = null,
) {
    val isInline: Boolean get() = placeholderChar != null
}

/** Pinned title-image option result; title dispatch differs from ordinary body-image dispatch. */
internal data class LegadoPageResolvedTitleImage(
    val source: String,
    val style: String?,
    val click: String?,
    val imageSize: LegadoPageImageSize?,
    val placeholderChar: Char?,
    val reviewCount: Int? = null,
) {
    val isInline: Boolean get() = placeholderChar != null
}

internal const val LEGADO_PAGE_REVIEW_CHAR_WIDTH_SCALE = 1.5556f

/** Parses the pinned AnalyzeUrl URL-option suffix and resolves image placement semantics. */
internal object LegadoPageImageOptionsParser {

    private data class Options(
        val style: String?,
        val width: String?,
        val click: String?,
        val reviewCount: String?,
    )

    fun resolve(
        image: LegadoPageChapterContentPlan.ImageReference,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageResolvedImage? {
        require(visibleWidthPx > 0)
        val capturedSize = imageSizes[image.source]
        if (globalImageStyle.equals("TEXT", ignoreCase = true)) {
            // Pinned global TEXT mode bypasses per-image URL options and image sizing.
            return LegadoPageResolvedImage(image, "TEXT", null, capturedSize, SRC_REPLACE_CHAR)
        }

        val options = parseOptions(image.source)
        val scaledSize = applyWidth(capturedSize, options.width, visibleWidthPx)
        val resolvedStyle = (options.style ?: if (
            scaledSize != null && scaledSize.widthPx < SMALL_IMAGE_LIMIT_PX &&
            scaledSize.heightPx < SMALL_IMAGE_LIMIT_PX
        ) {
            "text"
        } else {
            globalImageStyle
        }) ?: "DEFAULT"

        // Pinned per-image dispatch is case-sensitive: only exact "text" and "TEXT"
        // select inline placeholders. Mixed-case values fall through to standalone layout.
        val inlinePlaceholder = when (resolvedStyle) {
            "text" -> SRC_REPLACE_CHAR
            "TEXT" -> REVIEW_CHAR
            else -> null
        }
        if (inlinePlaceholder != null) {
            return LegadoPageResolvedImage(
                image, resolvedStyle, options.click, scaledSize, inlinePlaceholder,
                reviewCount = resolveReviewCount(options.style ?: "", options),
            )
        }

        // Standalone image layout requires dimensions already captured by the resolver.
        val size = scaledSize ?: return null
        return LegadoPageResolvedImage(image, resolvedStyle, options.click, size, null)
    }

    /** HTML image dispatch uses the pinned case-insensitive TEXT branch and retains click options. */
    fun resolveHtml(
        image: LegadoPageChapterContentPlan.ImageReference,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageResolvedImage? {
        require(visibleWidthPx > 0)
        val capturedSize = imageSizes[image.source]
        val options = parseOptions(image.source)
        val scaledSize = applyWidth(capturedSize, options.width, visibleWidthPx)
        val style = options.style ?: if (
            scaledSize != null && scaledSize.widthPx < SMALL_IMAGE_LIMIT_PX &&
            scaledSize.heightPx < SMALL_IMAGE_LIMIT_PX
        ) "text" else globalImageStyle
        // A missing global style is the upstream default standalone-image style.
        val effectiveStyle = style ?: "DEFAULT"
        return if (effectiveStyle.equals("TEXT", ignoreCase = true)) {
            LegadoPageResolvedImage(
                image, effectiveStyle, options.click, scaledSize, SRC_REPLACE_CHAR,
                reviewCount = resolveReviewCount(options.style ?: "", options),
            )
        } else {
            val size = scaledSize ?: return null
            LegadoPageResolvedImage(image, effectiveStyle, options.click, size, null)
        }
    }

    /**
     * Resolves a chapter title image using TextChapterLayout's distinct title branch.
     *
     * Unlike ordinary body images, title images always parse URL options (including
     * click) before applying the global style. Only exact "text"/"TEXT" values become
     * inline title placeholders; a missing default style remains the upstream null
     * style and is consumed by the standalone image producer's default branch.
     */
    fun resolveTitle(
        source: String,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageResolvedTitleImage? {
        require(source.isNotBlank())
        require(visibleWidthPx > 0)
        val options = parseOptions(source)
        val size = applyWidth(imageSizes[source], options.width, visibleWidthPx)
        val resolvedStyle = options.style ?: if (
            size != null && size.widthPx < SMALL_IMAGE_LIMIT_PX &&
            size.heightPx < SMALL_IMAGE_LIMIT_PX
        ) {
            "text"
        } else {
            globalImageStyle
        }
        val placeholder = when (resolvedStyle) {
            "text" -> SRC_REPLACE_CHAR
            "TEXT" -> REVIEW_CHAR
            else -> null
        }
        if (placeholder == null && size == null) return null
        return LegadoPageResolvedTitleImage(
            source = source,
            style = resolvedStyle,
            click = options.click,
            imageSize = size,
            placeholderChar = placeholder,
            reviewCount = resolveReviewCount(options.style ?: "", options),
        )
    }

    /** Intrinsic dimensions supplied to Html.ImageGetter before StaticLayout shaping. */
    fun resolveHtmlImageSize(
        source: String,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageImageSize? {
        require(visibleWidthPx > 0)
        return applyWidth(imageSizes[source], parseOptions(source).width, visibleWidthPx)
    }

    fun resolveInline(
        image: LegadoPageChapterContentPlan.ImageReference,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
    ): LegadoPageInlineImage? {
        val resolved = resolve(image, globalImageStyle, imageSizes, visibleWidthPx)
            ?.takeIf { it.isInline } ?: return null
        return LegadoPageInlineImage(
            reference = resolved.reference,
            placeholderChar = requireNotNull(resolved.placeholderChar),
            click = resolved.click,
            imageSize = resolved.imageSize,
            reviewCount = resolved.reviewCount,
        )
    }

    private fun parseOptions(source: String): Options {
        val matcher = AnalyzeUrl.paramPattern.matcher(source)
        if (!matcher.find()) return Options(null, null, null, null)
        val optionObject = runCatching { JsonParser.parseString(source.substring(matcher.end())) }
            .getOrNull()
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
        fun scalar(name: String): String? {
            val value = optionObject?.get(name) ?: return null
            if (!value.isJsonPrimitive) return null
            val primitive = value.asJsonPrimitive
            return if (primitive.isString || primitive.isNumber || primitive.isBoolean) primitive.asString else null
        }
        return Options(
            style = scalar("style"),
            width = scalar("width"),
            click = scalar("click")?.takeIf { optionObject?.get("click")?.asJsonPrimitive?.isString == true },
            reviewCount = scalar("reviewCount"),
        )
    }

    private fun resolveReviewCount(style: String, options: Options): Int? {
        if (style != "text" && style != "TEXT") return null
        if (options.click.isNullOrBlank()) return null
        return options.reviewCount?.toIntOrNull()?.takeIf { it > 0 }
    }

    private fun applyWidth(
        size: LegadoPageImageSize?,
        widthValue: String?,
        visibleWidthPx: Int,
    ): LegadoPageImageSize? {
        if (size == null || widthValue.isNullOrBlank()) return size
        // Pinned upstream leaves the original dimensions unchanged when the option
        // cannot be parsed; valid values are scaled with integer arithmetic.
        val widthPx = if (widthValue.endsWith("%")) {
            widthValue.dropLast(1).toIntOrNull()?.let { visibleWidthPx * it / 100 }
        } else {
            widthValue.toIntOrNull()
        } ?: return size
        val heightPx = (size.heightPx.toLong() * widthPx / size.widthPx).toInt()
        return if (widthPx > 0 && heightPx > 0) {
            LegadoPageImageSize(widthPx, heightPx)
        } else {
            size
        }
    }

    private const val SMALL_IMAGE_LIMIT_PX = 80
    private const val SRC_REPLACE_CHAR = '袮'
    private const val REVIEW_CHAR = '꧁'
}
