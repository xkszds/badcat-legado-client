package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPOutputStream

class BookSourceNetworkImporterTest {
    private class FakeConnection(
        url: URL,
        private val status: Int,
        private val body: ByteArray = ByteArray(0),
        private val headers: Map<String, String> = emptyMap(),
    ) : HttpURLConnection(url) {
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
