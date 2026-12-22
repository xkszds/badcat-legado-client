package io.legado.app.ui.widget.dialog

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.request.RequestOptions
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.databinding.DialogPhotoViewBinding
import io.legado.app.help.glide.ImageLoader
import io.legado.app.help.glide.OkHttpModelLoader
import io.legado.app.model.VerificationImageCache
import io.legado.app.utils.setLayout
import io.legado.app.utils.viewbindingdelegate.viewBinding

/**
 * 显示图片
 */
class PhotoDialog() : BaseDialogFragment(R.layout.dialog_photo_view) {

    constructor(src: String, sourceOrigin: String? = null) : this() {
        arguments = Bundle().apply {
            putString("src", src)
            putString("sourceOrigin", sourceOrigin)
        }
    }

    private val binding by viewBinding(DialogPhotoViewBinding::bind)

    override fun onStart() {
        super.onStart()
        setLayout(1f, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog?.window?.apply {
            setBackgroundDrawableResource(R.color.transparent)
            setDimAmount(0f)
        }
    }

    @SuppressLint("CheckResult")
    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.root.setBackgroundResource(R.color.photo_viewer_scrim)
        binding.photoView.setOnClickListener { dismiss() }
        val arguments = arguments ?: return
        val src = arguments.getString("src") ?: return
        VerificationImageCache.get(src)?.let {
            binding.photoView.setImageBitmap(it)
            return
        }
        ImageLoader.load(requireContext(), src).apply {
            arguments.getString("sourceOrigin")?.let { sourceOrigin ->
                apply(RequestOptions().set(OkHttpModelLoader.sourceOriginOption, sourceOrigin))
            }
        }.error(R.drawable.image_loading_error)
            .dontTransform()
            .downsample(DownsampleStrategy.NONE)
            .diskCacheStrategy(DiskCacheStrategy.NONE)
            .into(binding.photoView)
    }

}
