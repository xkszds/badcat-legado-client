package app.badcat.client.runtime

import android.content.Context
import app.badcat.engine.LegadoSharedJsLibHttpFetcher
import io.legado.app.lib.icu4j.CharsetDetector

/**
 * Creates the pinned SharedJsScope HTTP path for every Android Rhino runtime
 * composition root (reading engine, source catalog and Login UI v2).
 */
internal fun createSharedJsLibFetcher(context: Context): (String) -> String {
    val appContext = context.applicationContext
    val settings = SharedPreferencesSourceHttpSettings(appContext)
    val responseCharsetDetector: (ByteArray) -> String? = { bytes ->
        CharsetDetector().setText(bytes).detect()?.name
    }
    val fetcher = LegadoSharedJsLibHttpFetcher(
        userAgentProvider = settings::userAgent,
        responseCharsetDetector = responseCharsetDetector,
    )
    return fetcher::fetch
}
