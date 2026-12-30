package app.badcat.client.runtime

import android.content.Context
import app.badcat.engine.BadcatPpRuleAssetDecoder
import app.badcat.engine.BadcatPpRuleCatalog
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Process-wide owner of the pinned, offline Badcat PPRule catalog.
 *
 * The catalog is loaded from the packaged asset on an IO startup path. The
 * decoder enforces compressed/decompressed bounds and the APK-derived SHA-256
 * before any host rule can be selected. A failed load is not cached, so a
 * transient asset-access failure can be retried by a later caller.
 */
object BadcatPpRuleCatalogStore {
    const val ASSET_PATH = "pprule/trans.proto.br"

    private val loadMutex = Mutex()

    @Volatile
    private var cachedCatalog: BadcatPpRuleCatalog? = null

    suspend fun load(context: Context): EngineResult<BadcatPpRuleCatalog> = withContext(Dispatchers.IO) {
        val requestContext = currentCoroutineContext()
        requestContext.ensureActive()
        cachedCatalog?.let { return@withContext EngineResult.Success(it) }
        loadMutex.withLock {
            cachedCatalog?.let { return@withLock EngineResult.Success(it) }
            val appContext = context.applicationContext
            val result = try {
                BadcatPpRuleAssetDecoder.decodeCatalogAsset(
                    input = appContext.assets.open(ASSET_PATH),
                    coroutineContext = requestContext,
                )
            } catch (error: IOException) {
                EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "Packaged Badcat PPRule asset could not be opened",
                    error,
                )
            } catch (error: SecurityException) {
                EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Packaged Badcat PPRule asset access was denied",
                    error,
                )
            }
            if (result is EngineResult.Success) cachedCatalog = result.value
            result
        }
    }

    fun current(): BadcatPpRuleCatalog? = cachedCatalog
}
