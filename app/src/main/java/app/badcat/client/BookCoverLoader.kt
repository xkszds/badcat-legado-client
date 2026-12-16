package app.badcat.client

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.FutureTask
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

/** Source-aware bounded loader for book covers. Requests use the reading engine's AnalyzeUrl path. */
object BookCoverLoader {
    private val worker = createBookCoverExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pending = java.util.Collections.synchronizedMap(WeakHashMap<ImageView, FutureTask<Unit>>())

    fun load(target: ImageView, sourceId: String, rawUrl: String?, engine: ReadingEngine) {
        val token = Any()
        val reference = WeakReference(target)
        synchronized(pending) {
            pending.remove(target)?.cancel(true)
            target.tag = token
        }
        target.setImageResource(android.R.drawable.ic_menu_gallery)
        if (sourceId.isBlank() || rawUrl.isNullOrBlank()) return

        lateinit var task: FutureTask<Unit>
        task = FutureTask {
            try {
                val bytes = when (val result = runBlocking { engine.coverImage(sourceId, rawUrl) }) {
                    is EngineResult.Failure -> null
                    is EngineResult.Success -> result.value
                } ?: return@FutureTask
                if (bytes.isEmpty() || bytes.size > MAX_BYTES) return@FutureTask
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
                    bounds.outWidth > MAX_DIMENSION || bounds.outHeight > MAX_DIMENSION
                ) return@FutureTask
                val sample = maxOf(
                    1,
                    Integer.highestOneBit(maxOf(bounds.outWidth / 720, bounds.outHeight / 960)),
                )
                val bitmap = BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                ) ?: return@FutureTask
                mainHandler.post {
                    val imageView = reference.get()
                    if (imageView != null && imageView.tag === token) {
                        imageView.setImageBitmap(bitmap)
                    } else {
                        bitmap.recycle()
                    }
                }
            } catch (_: Exception) {
                // A failed/unsupported source image leaves the neutral placeholder in place.
            } finally {
                synchronized(pending) {
                    val imageView = reference.get()
                    if (imageView != null && pending[imageView] === task) pending.remove(imageView)
                }
            }
        }
        synchronized(pending) { pending[target] = task }
        worker.execute(task)
    }

    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_DIMENSION = 8_000
}

/** Keeps bursts of rapid scrolling from accumulating an unbounded number of cover requests. */
internal fun createBookCoverExecutor(): ThreadPoolExecutor = ThreadPoolExecutor(
    WORKER_COUNT,
    WORKER_COUNT,
    0L,
    TimeUnit.MILLISECONDS,
    ArrayBlockingQueue(MAX_PENDING_REQUESTS),
    ThreadPoolExecutor.DiscardOldestPolicy(),
)

private const val WORKER_COUNT = 3
private const val MAX_PENDING_REQUESTS = 48
