package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookChapter
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import com.bumptech.glide.Glide
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourceCoverGlideIntegrationTest {
    @Test
    fun clearingGlideRequestCancelsSourceCoverTransport() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val started = java.util.concurrent.CountDownLatch(1)
        val cancelled = java.util.concurrent.CountDownLatch(1)
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(emptyList<app.badcat.engine.BookSource>())
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                started.countDown()
                try {
                    kotlinx.coroutines.awaitCancellation()
                } finally {
                    cancelled.countDown()
                }
            }
        }
        val target = object : com.bumptech.glide.request.target.CustomTarget<android.graphics.drawable.Drawable>() {
            override fun onResourceReady(
                resource: android.graphics.drawable.Drawable,
                transition: com.bumptech.glide.request.transition.Transition<in android.graphics.drawable.Drawable>?,
            ) = Unit

            override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) = Unit
        }
        Glide.with(context)
            .load(SourceCoverModel("source-cancel", "https://img.example/pending.png", engine, context.cacheDir))
            .into(target)

        assertTrue("cover fetch should start", started.await(5, TimeUnit.SECONDS))
        Glide.with(context).clear(target)
        assertTrue("Glide clear should cancel source transport", cancelled.await(5, TimeUnit.SECONDS))
    }

    @Test
    fun registeredSourceModelStreamsImageIntoGlideDecoder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII="
        )
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(emptyList<app.badcat.engine.BookSource>())
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                assertEquals("source-1", sourceId)
                assertEquals("https://img.example/cover.png", imageUrl)
                ByteArrayInputStream(png).use(consumeBody)
                return EngineResult.Success(Unit)
            }
        }

        val target = Glide.with(context)
            .load(SourceCoverModel("source-1", "https://img.example/cover.png", engine, context.cacheDir))
            .submit()
        try {
            val drawable = target.get(15, TimeUnit.SECONDS)
            assertEquals(1, drawable.intrinsicWidth)
            assertEquals(1, drawable.intrinsicHeight)
        } finally {
            Glide.with(context).clear(target)
        }
    }

    @Test
    fun identicalUrlFromDifferentSourcesUsesDistinctGlideDiskCacheEntries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII="
        )
        val fetchedSources = java.util.concurrent.ConcurrentLinkedQueue<String>()
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(emptyList<app.badcat.engine.BookSource>())
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                fetchedSources += sourceId
                ByteArrayInputStream(png).use(consumeBody)
                return EngineResult.Success(Unit)
            }
        }
        val url = "https://img.example/shared-cover-cache-1254.png"
        val first = Glide.with(context)
            .load(SourceCoverModel("source-1", url, engine, context.cacheDir))
            .submit()
        val second = Glide.with(context)
            .load(SourceCoverModel("source-2", url, engine, context.cacheDir))
            .submit()
        try {
            first.get(15, TimeUnit.SECONDS)
            second.get(15, TimeUnit.SECONDS)
            assertEquals(setOf("source-1", "source-2"), fetchedSources.toSet())
        } finally {
            Glide.with(context).clear(first)
            Glide.with(context).clear(second)
        }
    }

    @Test
    fun transientCoverTransportFailureDoesNotPoisonFailedUrlCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val requests = java.util.concurrent.atomic.AtomicInteger()
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(emptyList<app.badcat.engine.BookSource>())
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                requests.incrementAndGet()
                throw java.io.IOException("temporary network interruption")
            }
        }
        val url = "https://img.example/transient-cover-1255.png"
        repeat(2) {
            val target = Glide.with(context)
                .load(SourceCoverModel("source-transient", url, engine, context.cacheDir))
                .submit()
            try {
                runCatching { target.get(15, TimeUnit.SECONDS) }
            } finally {
                Glide.with(context).clear(target)
            }
        }
        assertEquals(2, requests.get())
    }

    @Test
    fun loadOnlyWifiSkipsTransportWhenCurrentNetworkIsNotWifi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val requests = java.util.concurrent.atomic.AtomicInteger()
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII="
        )
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(emptyList<app.badcat.engine.BookSource>())
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(app.badcat.engine.EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                requests.incrementAndGet()
                ByteArrayInputStream(png).use(consumeBody)
                return EngineResult.Success(Unit)
            }
        }
        val target = Glide.with(context)
            .load(SourceCoverModel(
                "source-wifi-only",
                "https://img.example/wifi-only-cover-1259.png",
                engine,
                context.cacheDir,
                wifiConnectedProvider = { false },
            ))
            .apply(
                com.bumptech.glide.request.RequestOptions()
                    .set(SourceCoverModelLoader.loadOnlyWifiOption, true)
            )
            .submit()
        try {
            runCatching { target.get(10, TimeUnit.SECONDS) }
        } finally {
            Glide.with(context).clear(target)
        }
        assertEquals(0, requests.get())

        // A Wi-Fi-only skip must not poison the URL's failed-request cache.
        val retry = Glide.with(context)
            .load(SourceCoverModel(
                "source-wifi-only",
                "https://img.example/wifi-only-cover-1259.png",
                engine,
                context.cacheDir,
                wifiConnectedProvider = { false },
            ))
            .submit()
        try {
            retry.get(10, TimeUnit.SECONDS)
        } finally {
            Glide.with(context).clear(retry)
        }
        assertEquals(1, requests.get())
    }

    @Test
    fun loadCoverOnlyWifiPreferencePersists() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = app.badcat.client.runtime.SharedPreferencesSourceHttpSettings(context)
        settings.setLoadCoverOnlyWifi(true)
        assertTrue(settings.loadCoverOnlyWifi())
        settings.setLoadCoverOnlyWifi(false)
    }
}
