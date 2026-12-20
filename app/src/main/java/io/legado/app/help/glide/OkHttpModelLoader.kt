package io.legado.app.help.glide

import app.badcat.client.SharedGlideUrlModelLoader
import com.bumptech.glide.load.Option
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import java.io.InputStream

/** Pinned public option/loader ABI backed by the shared-transport implementation. */
object OkHttpModelLoader : ModelLoader<GlideUrl, InputStream> {
    val loadOnlyWifiOption: Option<Boolean> = SharedGlideUrlModelLoader.loadOnlyWifiOption
    val sourceOriginOption: Option<String> = SharedGlideUrlModelLoader.sourceOriginOption
    val mangaOption: Option<Boolean> = SharedGlideUrlModelLoader.mangaOption

    private val delegate by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SharedGlideUrlModelLoader()
    }

    override fun buildLoadData(
        model: GlideUrl,
        width: Int,
        height: Int,
        options: Options,
    ): ModelLoader.LoadData<InputStream> =
        delegate.buildLoadData(model, width, height, options)

    override fun handles(model: GlideUrl): Boolean = true
}

/** Pinned factory name; it owns no transport or HTTP client. */
object OkHttpModeLoaderFactory : ModelLoaderFactory<GlideUrl, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<GlideUrl, InputStream> =
        OkHttpModelLoader

    override fun teardown() = Unit
}
