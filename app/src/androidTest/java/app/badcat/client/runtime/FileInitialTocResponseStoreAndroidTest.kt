package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceTocService
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileInitialTocResponseStoreAndroidTest {
    private val directoryName = "legado-initial-toc-response"

    @Test
    fun storedResponseCanBeConsumedOnlyOnceForItsExactUrl() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.cacheDir, directoryName)
        directory.deleteRecursively()
        val store = FileInitialTocResponseStore(context)
        val url = "https://reader.example/book/1"
        val body = """<ul><li><a href="/chapter/1">Chapter One</a></li></ul>"""

        try {
            val token = store.store(
                SourceHttpResponse(
                    statusCode = 206,
                    finalUrl = url,
                    body = body,
                    contentType = "text/html; charset=utf-8",
                ),
            )
            assertNotNull(token)

            val response = store.consume(token!!, url)
            assertNotNull(response)
            assertEquals(206, response!!.statusCode)
            assertEquals(url, response.finalUrl)
            assertEquals(body, response.body)
            assertEquals("text/html; charset=utf-8", response.contentType)
            assertNull(response.bodyBytes)
            assertNull(store.consume(token, url))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun cachedJsonTocPreservesResponseMetadataAndAvoidsAnotherNetworkRequest() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.cacheDir, directoryName)
        directory.deleteRecursively()
        val store = FileInitialTocResponseStore(context)
        val tocUrl = "https://reader.example/api/toc"
        val body = """{"chapters":[{"title":"Chapter One","url":"/chapter/1"}]}"""

        try {
            val token = store.store(
                SourceHttpResponse(
                    statusCode = 206,
                    finalUrl = tocUrl,
                    body = body,
                    contentType = "application/json; charset=utf-8",
                ),
            )
            assertNotNull(token)

            val source = BookSource(
                id = "json-toc",
                name = "JSON TOC",
                baseUrl = "https://reader.example/",
                ruleTocJson = """{
                    "chapterList":"@jsonpath:$.chapters[*]",
                    "chapterName":"$.title",
                    "chapterUrl":"$.url"
                }""",
            )
            val client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    error("The cached TOC response should avoid a network request: ${request.url}")
                }
            }
            val result = SourceTocService(
                SourceHttpGateway(client),
                initialTocResponseStore = store,
            ).load(
                source = source,
                bookUrl = "https://reader.example/book/1",
                tocUrl = tocUrl,
                initialTocResponseToken = token,
            )
            val chapters = (result as? EngineResult.Success)?.value
                ?: error("Cached JSON TOC should parse successfully: $result")
            assertEquals(listOf("Chapter One"), chapters.map { it.title })
            assertEquals(listOf("https://reader.example/chapter/1"), chapters.map { it.url })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun oversizedBodyIsRejectedBeforeAnyCacheEntryIsCreated() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = File(context.cacheDir, directoryName)
        directory.deleteRecursively()
        val store = FileInitialTocResponseStore(context)

        try {
            val token = store.store(
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = "https://reader.example/book/large",
                    body = "x".repeat(512 * 1024 + 1),
                ),
            )

            assertNull(token)
            assertTrue(directory.listFiles().isNullOrEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }
}
