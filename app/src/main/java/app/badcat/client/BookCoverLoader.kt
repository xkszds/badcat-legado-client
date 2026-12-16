package app.badcat.client

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import java.io.File
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.FutureTask
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

/** Source-aware cover loader. The response is streamed to a temporary file and decoded off-main-thread. */
object BookCoverLoader {
    private val worker = createBookCoverExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pending = java.util.Collections.synchronizedMap(WeakHashMap<ImageView, FutureTask<Unit>>())

    fun load(target: ImageView, sourceId: String, rawUrl: String?, engine: ReadingEngine) {
        val token = Any()
        val reference = WeakReference(target)
        val cacheDir = target.context.cacheDir
        synchronized(pending) {
            pending.remove(target)?.cancel(true)
            target.tag = token
        }
        target.setImageResource(android.R.drawable.ic_menu_gallery)
        if (sourceId.isBlank() || rawUrl.isNullOrBlank()) return

        lateinit var task: FutureTask<Unit>
        task = FutureTask {
            val imageFile = runCatching { File.createTempFile("badcat-cover-", ".img", cacheDir) }.getOrNull()
                ?: return@FutureTask
            try {
                val result = runBlocking {
                    engine.fetchCoverImage(sourceId, rawUrl) { input ->
                        imageFile.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (result !is EngineResult.Success || !imageFile.isFile || imageFile.length() == 0L) {
                    return@FutureTask
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(imageFile.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@FutureTask
                val sample = maxOf(
                    1,
                    Integer.highestOneBit(maxOf(bounds.outWidth / 720, bounds.outHeight / 960)),
                )
                val bitmap = BitmapFactory.decodeFile(
                    imageFile.absolutePath,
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
                imageFile.delete()
                synchronized(pending) {
                    val imageView = reference.get()
                    if (imageView != null && pending[imageView] === task) pending.remove(imageView)
                }
            }
        }
        synchronized(pending) { pending[target] = task }
        worker.execute(task)
    }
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
