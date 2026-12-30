package io.legado.app.help

import app.badcat.engine.SourceRequestRateLimiter
import io.legado.app.data.entities.BookSource
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConcurrentRateLimiterTest {

    @Test
    fun batchAndBlockingHelpersUseTheSharedSourceLimiterContracts() = runBlocking {
        val calls = mutableListOf<String>()
        val source = BookSource(
            bookSourceUrl = "https://rate-limit.example/source.json",
            concurrentRate = "2/100",
        )
        val delegate = object : SourceRequestRateLimiter {
            override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
                calls += "request:$sourceKey:$concurrentRate"
            }

            override suspend fun reserveBatch(sourceKey: String, concurrentRate: String?) {
                calls += "batch:$sourceKey:$concurrentRate"
            }

            override fun acquireBlocking(sourceKey: String, concurrentRate: String?) {
                calls += "blocking:$sourceKey:$concurrentRate"
            }
        }
        val limiter = ConcurrentRateLimiter.withDelegate(source, delegate)

        limiter.getConcurrentRecord()
        delegate.acquire(source.getKey(), source.concurrentRate)
        limiter.withLimit { calls += "suspend-body" }
        limiter.getConcurrentRecordBlocking()
        limiter.withLimitBlocking { calls += "blocking-body" }

        assertEquals(
            listOf(
                "batch:${source.getKey()}:2/100",
                "request:${source.getKey()}:2/100",
                "batch:${source.getKey()}:2/100",
                "suspend-body",
                "blocking:${source.getKey()}:2/100",
                "blocking:${source.getKey()}:2/100",
                "blocking-body",
            ),
            calls,
        )
    }
    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")

    @Test
    fun bothPinnedBatchContentEntrypointsReserveTheirOwnSourceSlot() {
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/BookContent.kt").readText()
        val jsBook = projectFile("src/main/java/io/legado/app/model/jsSource/JsSourceBook.kt").readText()

        assertTrue(webBook.contains("ConcurrentRateLimiter(bookSource).getConcurrentRecord()"))
        assertTrue(jsBook.contains("ConcurrentRateLimiter(source).getConcurrentRecord()"))
    }

}
