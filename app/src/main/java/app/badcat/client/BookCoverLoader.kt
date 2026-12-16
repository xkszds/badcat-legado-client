package app.badcat.client

import android.widget.ImageView
import com.bumptech.glide.Glide

/**
 * Source-aware Glide cover loader. Glide owns view reuse, lifecycle cancellation,
 * decoded-resource caching and animated image decoding; the custom model fetcher
 * supplies the source-aware AnalyzeUrl response as a temporary file.
 */
object BookCoverLoader {
    fun load(target: ImageView, sourceId: String, rawUrl: String?, engine: app.badcat.engine.ReadingEngine) {
        if (sourceId.isBlank() || rawUrl.isNullOrBlank()) {
            Glide.with(target).clear(target)
            target.setImageResource(android.R.drawable.ic_menu_gallery)
            return
        }
        Glide.with(target)
            .load(SourceCoverModel(sourceId, rawUrl, engine, target.context.cacheDir))
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_gallery)
            .into(target)
    }
}
