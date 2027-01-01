package app.badcat.client

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import io.legado.app.help.glide.OkHttpModelLoader
import io.legado.app.ui.widget.image.PhotoView\nimport java.io.File

/** Full-screen, source-aware preview for images in the optional paragraph list. */
internal object ReaderImagePreview {
    fun show(
        activity: Activity,
        url: String,
        sourceId: String,
        imageDescription: String? = null,
    ) {
        if (url.isEmpty()) return
        showModel(activity, url, sourceId, imageDescription)
    }

    /** Preview the exact book-scoped file fetched with the full Legado URL expression. */
    fun showFile(
        activity: Activity,
        file: File,
        imageDescription: String? = null,
    ) {
        if (!file.isFile || file.length() <= 0L) return
        showModel(activity, file, null, imageDescription)
    }

    private fun showModel(
        activity: Activity,
        model: Any,
        sourceId: String?,
        imageDescription: String?,
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        val accessibleImageDescription = imageDescription?.takeIf(String::isNotEmpty)
        val photoView = PhotoView(activity).apply {
            setBackgroundColor(Color.BLACK)
            contentDescription = accessibleImageDescription?.let {
                "章节图片预览：$it，点击关闭"
            } ?: "章节图片预览，点击关闭"
            isClickable = true
        }
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            setContentView(
                photoView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            setCancelable(true)
            setCanceledOnTouchOutside(true)
            setOnDismissListener {
                runCatching { Glide.with(activity).clear(photoView) }
            }
        }
        photoView.setOnClickListener { dialog.dismiss() }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.BLACK))
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setDimAmount(0f)
        }
        var request = Glide.with(activity).load(model)
        if (!sourceId.isNullOrBlank()) {
            request = request.apply(RequestOptions().set(OkHttpModelLoader.sourceOriginOption, sourceId))
        }
        request
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(photoView)
    }
}
