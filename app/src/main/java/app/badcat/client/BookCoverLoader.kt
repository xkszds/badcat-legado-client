package app.badcat.client

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.ImageView
import app.badcat.client.runtime.SharedPreferencesSourceHttpSettings
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions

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
        val context = target.context.applicationContext
        val settings = SharedPreferencesSourceHttpSettings(context)
        val model = SourceCoverModel(
            sourceId,
            rawUrl,
            engine,
            context.cacheDir,
            wifiConnectedProvider = { isWifiConnected(context) },
        )
        val options = RequestOptions().set(
            SourceCoverModelLoader.loadOnlyWifiOption,
            settings.loadCoverOnlyWifi(),
        )
        Glide.with(target)
            .load(model)
            .apply(options)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_gallery)
            .into(target)
    }

    private fun isWifiConnected(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
