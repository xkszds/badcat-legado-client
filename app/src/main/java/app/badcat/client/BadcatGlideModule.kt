package app.badcat.client

import android.content.Context
import android.util.Log
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator
import com.bumptech.glide.load.model.GlideUrl
import java.io.File
import java.io.InputStream
import io.legado.app.help.glide.LegadoDataUrlLoader
import io.legado.app.help.glide.OkHttpModeLoaderFactory
import io.legado.app.help.glide.AsyncRecycleBitmapPool
import io.legado.app.constant.AppConst
import io.legado.app.help.config.AppConfig
import io.legado.app.help.glide.FilePathLoader
import com.bumptech.glide.module.AppGlideModule

@GlideModule
class BadcatGlideModule : AppGlideModule() {
    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        registry.replace(
            GlideUrl::class.java,
            InputStream::class.java,
            OkHttpModeLoaderFactory,
        )
        registry.prepend(
            String::class.java,
            InputStream::class.java,
            LegadoDataUrlLoader.Factory(),
        )
        registry.prepend(
            String::class.java,
            File::class.java,
            FilePathLoader.Factory(),
        )
        registry.append(
            SourceCoverModel::class.java,
            File::class.java,
            SourceCoverModelLoader.Factory(),
        )
    }

    override fun applyOptions(context: Context, builder: GlideBuilder) {
        super.applyOptions(context, builder)
        AppConst.install(context.applicationContext)
        AppConfig.install(context.applicationContext)
        val calculator = MemorySizeCalculator.Builder(context).build()
        builder.setMemorySizeCalculator(calculator)
        builder.setBitmapPool(AsyncRecycleBitmapPool(calculator.bitmapPoolSize))
        builder.setImageDecoderEnabledForBitmaps(true)
        builder.setDiskCache(InternalCacheDiskCacheFactory(context, DISK_CACHE_BYTES))
        if (!BuildConfig.DEBUG && !AppConfig.recordLog) {
            builder.setLogLevel(Log.ERROR)
        }
    }

    companion object {
        private const val DISK_CACHE_BYTES = 1024L * 1024L * 1000L
    }
}
