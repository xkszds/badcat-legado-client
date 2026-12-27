package io.legado.app.utils

import android.graphics.Canvas
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.drawable.PictureDrawable
import android.util.Size
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.io.InputStream
import com.caverock.androidsvg.SVG
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val MAX_SVG_BITMAP_DIMENSION = 4096
private const val MAX_SVG_BITMAP_PIXELS = 4_194_304L
private const val MAX_SVG_TEXT_LENGTH = 512 * 1024

internal fun calculateSvgIntrinsicSize(
    documentWidthPx: Float,
    documentHeightPx: Float,
    viewBoxWidthPx: Float?,
    viewBoxHeightPx: Float?,
): Pair<Int, Int>? {
    fun resolveDimension(document: Float, viewBox: Float?): Int? {
        val value = document.takeIf { it.isFinite() && it > 0f }
            ?: viewBox?.takeIf { it.isFinite() && it > 0f }
            ?: return null
        return ceil(value.toDouble()).toInt().takeIf { it > 0 }
    }

    val width = resolveDimension(documentWidthPx, viewBoxWidthPx) ?: return null
    val height = resolveDimension(documentHeightPx, viewBoxHeightPx) ?: return null
    return width to height
}

internal fun calculateSvgBitmapSize(
    sourceWidth: Int,
    sourceHeight: Int,
    targetWidth: Int? = null,
    targetHeight: Int? = null,
): Pair<Int, Int> {
    require(sourceWidth > 0 && sourceHeight > 0)
    require(targetWidth == null || targetWidth > 0)
    require(targetHeight == null || targetHeight > 0)
    val widthScale = targetWidth?.let { it.toFloat() / sourceWidth }
    val heightScale = targetHeight?.let { it.toFloat() / sourceHeight }
    val requestedScale = when {
        widthScale != null && heightScale != null -> min(widthScale, heightScale)
        widthScale != null -> widthScale
        heightScale != null -> heightScale
        else -> 1f
    }
    val dimensionScale = min(
        MAX_SVG_BITMAP_DIMENSION.toFloat() / sourceWidth,
        MAX_SVG_BITMAP_DIMENSION.toFloat() / sourceHeight,
    )
    val pixelScale = sqrt(
        MAX_SVG_BITMAP_PIXELS.toDouble() / (sourceWidth.toLong() * sourceHeight).toDouble()
    ).toFloat()
    val scale = min(requestedScale, min(dimensionScale, pixelScale))
    return Pair(
        (sourceWidth * scale).roundToInt().coerceAtLeast(1),
        (sourceHeight * scale).roundToInt().coerceAtLeast(1),
    )
}

@Suppress("WeakerAccess", "MemberVisibilityCanBePrivate")
object SvgUtils {

    private const val INLINE_SOURCE_PREFIX = "badcat-inline-svg:"
    private const val INLINE_SOURCE_MAX_ENCODED_LENGTH = 700 * 1024

    fun inlineSvgSource(svgText: String): String? {
        if (svgText.isEmpty() || svgText.length > MAX_SVG_TEXT_LENGTH) return null
        val bytes = svgText.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > MAX_SVG_TEXT_LENGTH) return null
        return INLINE_SOURCE_PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun isInlineSvgSource(source: String): Boolean =
        source.startsWith(INLINE_SOURCE_PREFIX) &&
            source.length <= INLINE_SOURCE_PREFIX.length + INLINE_SOURCE_MAX_ENCODED_LENGTH

    private fun decodeInlineSvgSource(source: String): String? {
        if (!isInlineSvgSource(source)) return null
        val encoded = source.removePrefix(INLINE_SOURCE_PREFIX)
        if (encoded.isEmpty()) return null
        val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return null
        if (bytes.isEmpty() || bytes.size > MAX_SVG_TEXT_LENGTH) return null
        return runCatching { String(bytes, Charsets.UTF_8) }.getOrNull()
            ?.takeIf { it.isNotEmpty() && it.length <= MAX_SVG_TEXT_LENGTH }
    }

    fun getSizeFromInlineSvgSource(source: String): Size? =
        decodeInlineSvgSource(source)?.let(::getSizeFromSvgText)

    fun createBitmapFromInlineSvgSource(source: String, width: Int, height: Int? = null): Bitmap? =
        decodeInlineSvgSource(source)?.let { createBitmapFromSvgText(it, width, height) }

    fun getSizeFromSvgText(svgText: String): Size? {
        if (svgText.isEmpty() || svgText.length > MAX_SVG_TEXT_LENGTH) return null
        return runCatching {
            ByteArrayInputStream(svgText.toByteArray(Charsets.UTF_8)).use { inputStream ->
                val intrinsic = getSize(SVG.getFromInputStream(inputStream))
                val bounded = calculateSvgBitmapSize(intrinsic.width, intrinsic.height)
                Size(bounded.first, bounded.second)
            }
        }.getOrNull()
    }

    /**
     * 从Svg中解码bitmap
     */
    
    fun createBitmap(filePath: String, width: Int, height: Int? = null): Bitmap? {
        return kotlin.runCatching {
            FileInputStream(filePath).use { inputStream ->
                createBitmap(inputStream, width, height)
            }
        }.getOrNull()
    }

    fun createBitmap(inputStream: InputStream, width: Int, height: Int? = null): Bitmap? {
        return kotlin.runCatching {
            val svg = SVG.getFromInputStream(inputStream)
            createBitmap(svg, width, height)
        }.getOrNull()
    }

    fun createBitmapFromSvgText(svgText: String, width: Int, height: Int? = null): Bitmap? {
        if (svgText.length > MAX_SVG_TEXT_LENGTH) return null
        return ByteArrayInputStream(svgText.toByteArray(Charsets.UTF_8)).use { inputStream ->
            createBitmap(inputStream, width, height)
        }
    }

    fun getAspectRatioFromSvgText(svgText: String): Float? {
        if (svgText.length > MAX_SVG_TEXT_LENGTH) return null
        return kotlin.runCatching {
            ByteArrayInputStream(svgText.toByteArray(Charsets.UTF_8)).use { inputStream ->
                val size = getSize(SVG.getFromInputStream(inputStream))
                size.width.toFloat() / size.height.toFloat()
            }
        }.getOrNull()?.takeIf { it.isFinite() && it > 0f }
    }

    fun createDrawable(inputStream: InputStream): Pair<PictureDrawable, Size>? {
        return kotlin.runCatching {
            val svg = SVG.getFromInputStream(inputStream)
            val size = getSize(svg)
            val picture = svg.renderToPicture()
            Pair(PictureDrawable(picture), size)
        }.getOrNull()
    }

    //获取svg图片大小
    fun getSize(filePath: String): Size? {
        return kotlin.runCatching {
            FileInputStream(filePath).use { inputStream ->
                getSize(inputStream)
            }
        }.getOrNull()
    }

    fun getSize(inputStream: InputStream): Size? {
        return kotlin.runCatching {
            val svg = SVG.getFromInputStream(inputStream)
            getSize(svg)
        }.getOrNull()
    }

    /////// private method
    private fun createBitmap(svg: SVG, width: Int? = null, height: Int? = null): Bitmap {
        val size = getSize(svg)
        val viewBox: RectF? = svg.documentViewBox
        if (viewBox == null && size.width > 0 && size.height > 0) {
            svg.setDocumentViewBox(0f, 0f, svg.documentWidth, svg.documentHeight)
        }

        svg.setDocumentWidth("100%")
        svg.setDocumentHeight("100%")

        val (bitmapWidth, bitmapHeight) = calculateSvgBitmapSize(
            size.width,
            size.height,
            width,
            height,
        )
        val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)

        svg.renderToCanvas(Canvas(bitmap))
        return bitmap
    }

    private fun getSize(svg: SVG): Size {
        val viewBox = svg.documentViewBox
        val dimensions = calculateSvgIntrinsicSize(
            documentWidthPx = svg.documentWidth,
            documentHeightPx = svg.documentHeight,
            viewBoxWidthPx = viewBox?.width(),
            viewBoxHeightPx = viewBox?.height(),
        ) ?: throw IllegalArgumentException("SVG has no usable intrinsic dimensions")
        return Size(dimensions.first, dimensions.second)
    }

}
