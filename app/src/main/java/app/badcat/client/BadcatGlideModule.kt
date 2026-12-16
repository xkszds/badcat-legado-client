package app.badcat.client

import android.content.Context
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.bumptech.glide.module.AppGlideModule
import java.io.File

@GlideModule
class BadcatGlideModule : AppGlideModule() {
    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        registry.append(
            SourceCoverModel::class.java,
            File::class.java,
            SourceCoverModelLoader.Factory(),
        )
    }

    override fun applyOptions(context: Context, builder: GlideBuilder) {
        super.applyOptions(context, builder)
        builder.setDiskCache(InternalCacheDiskCacheFactory(context, DISK_CACHE_BYTES))
    }

    companion object {
        private const val DISK_CACHE_BYTES = 1024L * 1024L * 1000L
    }
}
