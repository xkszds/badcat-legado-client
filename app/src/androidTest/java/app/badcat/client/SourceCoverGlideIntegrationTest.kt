package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookChapter
import app.badcat.engine.BookDetail
import app.badcat.engine.ChapterContent
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import com.bumptech.glide.Glide
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourceCoverGlideIntegrationTest {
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
}
