package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.SocketTimeoutException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPOutputStream
import java.util.zip.DeflaterOutputStream

class BookSourceNetworkImporterTest {
    private open class FakeConnection(
        url: URL,
        private val status: Int,
        private val body: ByteArray = ByteArray(0),
        private val headers: Map<String, String> = emptyMap(),
    ) : HttpURLConnection(url) {
        val requestProperties = linkedMapOf<String, String?>()
        override fun setRequestProperty(key: String?, value: String?) {
            if (key != null) requestProperties[key] = value
        }
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy(): Boolean = false
        override fun getResponseCode(): Int = status
        override fun getHeaderField(name: String?): String? =
            headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
        override fun getInputStream() = ByteArrayInputStream(body)
    }

    @Test
    fun followsRelativeRedirectAndImportsUtf8Json() = runBlocking {
        val requested = mutableListOf<String>()
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                requested += url.toString()
                if (url.path == "/start") {
                    FakeConnection(url, 302, headers = mapOf("Location" to "/sources.json"))
                } else {
                    FakeConnection(url, 200, """[{"bookSourceUrl":"https://a.example","bookSourceName":"A"}]""".toByteArray())
                }
            },
        )

        val result = importer.fetch("https://example.org/start")

        assertTrue(result is EngineResult.Success)
        assertEquals(
            listOf("https://example.org/start", "https://example.org/sources.json"),
            requested,
        )
    }

    @Test
    fun honorsPinnedRequestWithoutUserAgentSuffix() = runBlocking {
        var requestedUrl = ""
        lateinit var connection: FakeConnection
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                requestedUrl = url.toString()
                connection = FakeConnection(url, 200, """[]""".toByteArray())
                connection
            },
        )

        val result = importer.fetch("https://example.org/sources.json#requestWithoutUA")

        assertEquals(EngineResult.Success("[]"), result)
        assertEquals("https://example.org/sources.json", requestedUrl)
        assertEquals("null", connection.requestProperties["User-Agent"])
    }

    @Test
    fun rejectsHttpsToHttpRedirectDowngrade() = runBlocking {
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                FakeConnection(url, 302, headers = mapOf("Location" to "http://example.org/source.json"))
            },
        )

        val result = importer.fetch("https://example.org/start")

        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        assertTrue(result.message.contains("HTTPS"))
    }

    @Test
    fun rejectsCredentialUrlsBeforeOpeningConnection() = runBlocking {
        var opened = false
        val importer = BookSourceNetworkImporter(openConnection = { url ->
            opened = true
            FakeConnection(url, 200)
        })

        val result = importer.fetch("https://user:password@example.org/source.json")

        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        assertTrue(!opened)
    }

    @Test
    fun reportsHttpStatusWithoutEchoingRequestUrl() = runBlocking {
        val importer = BookSourceNetworkImporter(
            openConnection = { url -> FakeConnection(url, 404) },
        )

        val result = importer.fetch("https://example.org/source.json?token=private")

        assertEquals(EngineErrorCode.NETWORK, (result as EngineResult.Failure).code)
        assertEquals("服务器返回 HTTP 404", result.message)
        assertTrue(!result.message.contains("private"))
    }

    @Test
    fun decompressesGzipBeforeApplyingTheResponseLimit() = runBlocking {
        val json = """[{"bookSourceUrl":"https://a.example","bookSourceName":"A"}]"""
        val compressed = ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray()) }
            output.toByteArray()
        }
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                FakeConnection(url, 200, compressed, mapOf("Content-Encoding" to "gzip"))
            },
            maxResponseBytes = json.toByteArray().size + 1,
        )

        val result = importer.fetch("https://example.org/source.json")

        assertEquals(EngineResult.Success(json), result)
    }

    @Test
    fun supportsDeflateAndRejectsUnsupportedOrCorruptCompression() = runBlocking {
        val json = """{"bookSourceUrl":"https://deflate.example","bookSourceName":"Deflate"}"""
        val compressed = ByteArrayOutputStream().use { output ->
            DeflaterOutputStream(output).use { it.write(json.toByteArray()) }
            output.toByteArray()
        }
        val deflateImporter = BookSourceNetworkImporter(
            openConnection = { url ->
                FakeConnection(url, 200, compressed, mapOf("Content-Encoding" to "deflate"))
            },
        )
        assertEquals(EngineResult.Success(json), deflateImporter.fetch("https://example.org/deflate"))

        val unsupported = BookSourceNetworkImporter(
            openConnection = { url -> FakeConnection(url, 200, byteArrayOf(1), mapOf("Content-Encoding" to "br")) },
        ).fetch("https://example.org/br")
        assertEquals(EngineErrorCode.INVALID_SOURCE, (unsupported as EngineResult.Failure).code)

        val corrupt = BookSourceNetworkImporter(
            openConnection = { url -> FakeConnection(url, 200, byteArrayOf(1, 2, 3), mapOf("Content-Encoding" to "gzip")) },
        ).fetch("https://example.org/corrupt-gzip")
        assertTrue(corrupt is EngineResult.Failure)
    }

    @Test
    fun rejectsMalformedUtf8AndReportsSocketTimeout() = runBlocking {
        val malformed = BookSourceNetworkImporter(
            openConnection = { url -> FakeConnection(url, 200, byteArrayOf(0xC3.toByte(), 0x28)) },
        ).fetch("https://example.org/invalid-utf8")
        assertEquals(EngineErrorCode.INVALID_SOURCE, (malformed as EngineResult.Failure).code)
        assertTrue(malformed.message.contains("UTF-8"))

        val timedOut = BookSourceNetworkImporter(
            openConnection = { url ->
                object : FakeConnection(url, 200) {
                    override fun getResponseCode(): Int = throw SocketTimeoutException("fixture")
                }
            },
        ).fetch("https://example.org/timeout")
        assertEquals(EngineErrorCode.NETWORK, (timedOut as EngineResult.Failure).code)
        assertEquals("网络读取超时", timedOut.message)
    }

    @Test
    fun redirectLoopStopsAtConfiguredMaximum() = runBlocking {
        var requests = 0
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                requests++
                FakeConnection(url, 302, headers = mapOf("Location" to url.toString()))
            },
            maxRedirects = 2,
        )

        val result = importer.fetch("https://example.org/loop")

        assertEquals(EngineErrorCode.NETWORK, (result as EngineResult.Failure).code)
        assertEquals(3, requests)
        assertTrue(result.message.contains("次数"))
    }

    @Test
    fun cancellationDisconnectsTheActiveConnectionAndReleasesTheReader() = runBlocking {
        val readStarted = CountDownLatch(1)
        val disconnected = CountDownLatch(1)
        val importer = BookSourceNetworkImporter(
            openConnection = { url ->
                object : HttpURLConnection(url) {
                    override fun connect() = Unit
                    override fun usingProxy(): Boolean = false
                    override fun getResponseCode(): Int = 200
                    override fun disconnect() { disconnected.countDown() }
                    override fun getInputStream(): InputStream = object : InputStream() {
                        override fun read(): Int = -1
                        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                            readStarted.countDown()
                            disconnected.await(5, TimeUnit.SECONDS)
                            return -1
                        }
                    }
                }
            },
        )

        val task = async(Dispatchers.IO) { importer.fetch("https://example.org/slow-read") }
        withContext(Dispatchers.IO) {
            assertTrue("reader did not start", readStarted.await(2, TimeUnit.SECONDS))
        }
        task.cancel()
        withTimeout(2_000) { task.join() }
        assertTrue("active connection was not disconnected", disconnected.await(1, TimeUnit.SECONDS))
    }

    @Test
    fun enforcesDecompressedResponseLimit() = runBlocking {
        val importer = BookSourceNetworkImporter(
            openConnection = { url -> FakeConnection(url, 200, "12345".toByteArray()) },
            maxResponseBytes = 4,
        )

        val result = importer.fetch("https://example.org/source.json")

        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        assertTrue(result.message.contains("MiB"))
    }
}