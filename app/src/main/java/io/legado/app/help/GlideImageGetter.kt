package io.legado.app.help

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.text.Html
import android.util.Size
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import app.badcat.client.MangaImageContext
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import io.legado.app.data.entities.BookSource
import io.legado.app.help.glide.OkHttpModelLoader
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.analyzeRule.AnalyzeUrl.Companion.paramPattern
import io.legado.app.utils.GSON
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.lifecycle
import java.io.ByteArrayInputStream
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.encoding.Base64

/** Pinned HTML ImageGetter using the app's installed manga BookSource context. */
class GlideImageGetter(
    context: Context,
    textView: TextView,
    private val lifecycle: Lifecycle,
    private val availableWidth: Int,
    private val sourceOrigin: String? = null,
) : Html.ImageGetter, Drawable.Callback {
    private val textViewRef = WeakReference(textView)
    private val contextRef = WeakReference(context)
    private val cacheDrawable = ConcurrentHashMap<String, GlideUrlDrawable>()
    private val pendingImages = mutableSetOf<String>()
    private val emptyDrawable by lazy { Color.TRANSPARENT.toDrawable() }
    private val bookSource: BookSource? by lazy {
        val source = MangaImageContext.snapshot()?.bookSource
        source?.takeIf { sourceOrigin == null || it.getKey() == sourceOrigin }
    }

    override fun getDrawable(source: String?): Drawable {
        val context = contextRef.get()
        if (context == null || source.isNullOrBlank()) return emptyDrawable

        var urlOption: Map<String, String>? = null
        if (source.startsWith("data")) {
            var data: String? = null
            val urlMatcher = paramPattern.matcher(source)
            if (urlMatcher.find()) {
                val urlOptionStr = source.substring(urlMatcher.end())
                urlOption = GSON.fromJsonObject<Map<String, String>>(urlOptionStr).getOrNull()
                data = if (source.startsWith("data:image/svg")) {
                    source.take(urlMatcher.start())
                } else {
                    AnalyzeUrl(source, source = bookSource).url
                }
            }
            val inputStream = ByteArrayInputStream(
                Base64.decode((data ?: source).substringAfter(",")),
            )
            val (pictureDrawable, size) = SvgUtils.createDrawable(inputStream) ?: return emptyDrawable
            pictureDrawable.bounds = getDrawableRect(size, urlOption)
            return pictureDrawable
        }

        cacheDrawable[source]?.let { return it }
        val urlDrawable = GlideUrlDrawable()
        cacheDrawable[source] = urlDrawable
        pendingImages.add(source)
        val urlMatcher = paramPattern.matcher(source)
        if (urlMatcher.find()) {
            val urlOptionStr = source.substring(urlMatcher.end())
            urlOption = GSON.fromJsonObject<Map<String, String>>(urlOptionStr).getOrNull()
        }
        val target = ImageTarget(urlDrawable, source, urlOption)
        var options = RequestOptions()
        if (sourceOrigin != null) {
            options = options.set(OkHttpModelLoader.sourceOriginOption, sourceOrigin)
        }
        Glide.with(context).lifecycle(lifecycle)
            .load(source)
            .apply(options)
            .into(target)
        return urlDrawable
    }

    private fun getDrawableRect(size: Size, urlOption: Map<String, String>?): Rect {
        val drawableWidth = size.width.coerceAtLeast(1)
        val drawableHeight = size.height.coerceAtLeast(1)
        if (urlOption == null) return Rect(0, 0, drawableWidth, drawableHeight)
        val styleWidth = urlOption["width"]
        val styleType = urlOption["style"]
        if (styleWidth == null && styleType == null) return Rect(0, 0, drawableWidth, drawableHeight)
        val imgWidth = if (styleWidth?.endsWith("%") == true) {
            val sWidth = styleWidth.dropLast(1).toIntOrNull() ?: 80
            availableWidth * sWidth / 100
        } else {
            val sWidth = styleWidth?.toIntOrNull() ?: 0
            if (sWidth > 0) sWidth else drawableWidth
        }
        val showWidth = availableWidth.takeIf { it in 1..<imgWidth } ?: imgWidth
        val showHeight = (drawableHeight * showWidth / drawableWidth.toFloat()).toInt()
        val left = when (styleType) {
            "center" -> (availableWidth - showWidth) / 2
            "right" -> availableWidth - showWidth
            else -> 0
        }
        return Rect(left, 0, left + showWidth, showHeight)
    }

    private fun notifyImageLoaded(source: String) {
        pendingImages.remove(source)
        if (pendingImages.isEmpty()) {
            val textView = textViewRef.get() ?: return
            textView.text = textView.text
        }
    }

    override fun invalidateDrawable(who: Drawable) {
        textViewRef.get()?.invalidate()
    }

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) = Unit

    override fun unscheduleDrawable(who: Drawable, what: Runnable) = Unit

    private inner class GlideUrlDrawable : Drawable(), Animatable {
        private var drawable: Drawable? = null
        private var gifDrawable: GifDrawable? = null

        fun setDrawable(value: Drawable?) {
            if (value is GifDrawable) {
                gifDrawable?.apply {
                    callback = null
                    stop()
                }
                gifDrawable = value.apply {
                    if (!isRunning) {
                        callback = this@GlideImageGetter
                        start()
                    }
                }
                drawable = null
            } else {
                gifDrawable?.apply {
                    callback = null
                    stop()
                }
                gifDrawable = null
                drawable = value
            }
        }

        fun clear() {
            gifDrawable?.apply {
                callback = null
                stop()
            }
            gifDrawable = null
            drawable = null
        }

        override fun draw(canvas: Canvas) {
            (drawable ?: gifDrawable)?.draw(canvas)
        }

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            (drawable ?: gifDrawable)?.bounds = bounds
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int {
            val current = drawable ?: gifDrawable
            return if (current != null) {
                when {
                    current.alpha == 0 -> PixelFormat.TRANSPARENT
                    current.alpha == 255 -> PixelFormat.OPAQUE
                    else -> PixelFormat.TRANSLUCENT
                }
            } else {
                PixelFormat.TRANSLUCENT
            }
        }

        override fun setAlpha(alpha: Int) {
            drawable?.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            drawable?.colorFilter = colorFilter
        }

        override fun getIntrinsicWidth(): Int = (drawable ?: gifDrawable)?.intrinsicWidth ?: 0

        override fun getIntrinsicHeight(): Int = (drawable ?: gifDrawable)?.intrinsicHeight ?: 0

        override fun isRunning(): Boolean = gifDrawable?.isRunning == true

        override fun start() {
            gifDrawable?.start()
        }

        override fun stop() {
            gifDrawable?.stop()
        }
    }

    private inner class ImageTarget(
        private val urlDrawable: GlideUrlDrawable,
        private val source: String,
        private val urlOption: Map<String, String>?,
    ) : CustomTarget<Drawable>() {
        override fun onResourceReady(drawable: Drawable, transition: Transition<in Drawable>?) {
            urlDrawable.setDrawable(drawable)
            urlDrawable.bounds = getDrawableRect(
                Size(drawable.intrinsicWidth, drawable.intrinsicHeight),
                urlOption,
            )
            notifyImageLoaded(source)
        }

        override fun onLoadCleared(placeholder: Drawable?) {
            urlDrawable.clear()
            cacheDrawable.remove(source)
        }

        override fun onLoadFailed(errorDrawable: Drawable?) {
            urlDrawable.setDrawable(errorDrawable)
            notifyImageLoaded(source)
        }
    }

    fun start() {
        cacheDrawable.values.forEach { it.start() }
    }

    fun stop() {
        cacheDrawable.values.forEach { it.stop() }
    }

    fun clear() {
        cacheDrawable.values.forEach { it.clear() }
        cacheDrawable.clear()
        pendingImages.clear()
        contextRef.clear()
        textViewRef.clear()
    }
}
