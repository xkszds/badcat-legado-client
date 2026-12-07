package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import java.net.ProtocolException
import okio.Buffer
import okio.ByteString.Companion.decodeHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BookSourceNetworkImporterTest {

    @Test
    fun followsMoreThanFiveRedirectsUsingOkHttpDefaults() = withServer { server ->
        repeat(6) { index ->
            server.enqueue(
                MockResponse.Builder()
                    .code(302)
                    .addHeader("Location", "/hop/${index + 1}")
                    .build(),
            )
        }
        server.enqueue(MockResponse.Builder().body("[]").build())

        val result = BookSourceNetworkImporter().fetch(server.url("/hop/0").toString())

        assertEquals(EngineResult.Success("[]"), result)
        repeat(7) { server.takeRequest() }
    }

    @Test
    fun importsResponseBodyForNonSuccessfulHttpStatus() = withServer { server ->
        server.enqueue(MockResponse.Builder().code(404).body("[]").build())

        val result = BookSourceNetworkImporter()
            .fetch(server.url("/missing?token=private").toString())

        assertEquals(EngineResult.Success("[]"), result)
        assertFalse((result as EngineResult.Success).value.contains("private"))
    }

    @Test
    fun sendsPinnedDefaultUserAgentAndTransportHeaders() = withServer { server ->
        server.enqueue(MockResponse.Builder().body("[]").build())

        assertEquals(
            EngineResult.Success("[]"),
            BookSourceNetworkImporter().fetch(server.url("/sources").toString()),
        )

        val request = server.takeRequest()
        assertEquals(BookSourceNetworkImporter.DEFAULT_USER_AGENT, request.headers["User-Agent"])
        assertEquals("gzip, deflate, br", request.headers["Accept-Encoding"])
        assertEquals("300", request.headers["Keep-Alive"])
        assertEquals("Keep-Alive", request.headers["Connection"])
        assertEquals("no-cache", request.headers["Cache-Control"])
    }

    @Test
    fun requestWithoutUserAgentMarkerRemovesMarkerAndDoesNotSendLiteralNull() = withServer { server ->
        server.enqueue(MockResponse.Builder().body("[]").build())

        val result = BookSourceNetworkImporter().fetch(
            server.url("/sources").toString() + BookSourceNetworkImporter.REQUEST_WITHOUT_UA_SUFFIX,
        )

        assertEquals(EngineResult.Success("[]"), result)
        val request = server.takeRequest()
        assertFalse(request.url.toString().contains("requestWithoutUA"))
        assertEquals("okhttp/5.4.0", request.headers["User-Agent"])
    }

    @Test
    fun followsHttpsToHttpRedirectAndAcceptsUntrustedHostnameLikePinnedUpstream() = runBlocking {
        val certificate = HeldCertificate.Builder()
            .addSubjectAlternativeName("not-the-request-host.invalid")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(certificate)
            .build()
        val httpsServer = MockWebServer()
        val httpServer = MockWebServer()
        try {
            httpsServer.useHttps(serverCertificates.sslSocketFactory())
            httpsServer.start()
            httpServer.start()
            httpsServer.enqueue(
                MockResponse.Builder()
                    .code(302)
                    .addHeader("Location", httpServer.url("/plain-http").toString())
                    .build(),
            )
            httpServer.enqueue(MockResponse.Builder().body("[]").build())

            val result = BookSourceNetworkImporter().fetch(httpsServer.url("/start").toString())

            assertEquals(EngineResult.Success("[]"), result)
            assertEquals("/start", httpsServer.takeRequest().url.encodedPath)
            assertEquals("/plain-http", httpServer.takeRequest().url.encodedPath)
        } finally {
            httpsServer.close()
            httpServer.close()
        }
    }

    @Test
    fun doesNotSynthesizeAuthorizationFromUrlUserInfoLikePinnedOkHttp() = withServer { server ->
        server.enqueue(MockResponse.Builder().body("[]").build())
        val url = server.url("/sources").toString().replace(
            "http://",
            "http://reader:secret@",
        )

        val result = BookSourceNetworkImporter().fetch(url)

        assertEquals(EngineResult.Success("[]"), result)
        // Pinned Legado's OkHttp request builder forwards URL user-info but does not
        // synthesize an Authorization header from it.
        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun decompressesGzipAndRawDeflate() = withServer { server ->
        val json = """[{"bookSourceUrl":"https://a.example","bookSourceName":"A"}]"""
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Encoding", "gzip")
                .body(Buffer().write(gzip(json.toByteArray())))
                .build(),
        )
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Encoding", "deflate")
                .body(Buffer().write(rawDeflate(json.toByteArray())))
                .build(),
        )

        val importer = BookSourceNetworkImporter()
        assertEquals(EngineResult.Success(json), importer.fetch(server.url("/gzip").toString()))
        assertEquals(EngineResult.Success(json), importer.fetch(server.url("/deflate").toString()))
    }

    @Test
    fun rejectsMalformedStatus205BodyLikePinnedOkHttp() = withServer { server ->
        val json = """[{"bookSourceUrl":"https://a.example","bookSourceName":"A"}]"""
        server.enqueue(
            MockResponse.Builder()
                .code(205)
                .addHeader("Content-Encoding", "gzip")
                .body(Buffer().write(gzip(json.toByteArray())))
                .build(),
        )

        val result = BookSourceNetworkImporter().fetch(server.url("/reset-content").toString())

        // HTTP 205 must not carry a payload. OkHttp rejects this malformed response
        // before the decompression interceptor can consume the gzip body.
        assertTrue(result is EngineResult.Failure)
        assertEquals(EngineErrorCode.NETWORK, (result as EngineResult.Failure).code)
        assertTrue(result.cause is ProtocolException)
    }

    @Test
    fun decompressesBrotliAndFirstZipEntry() = withServer { server ->
        val json = """[{"bookSourceUrl":"https://zip.example","bookSourceName":"Zip"}]"""
        val brotli = (
            "1bce00009c05ceb9f028d14e416230f718960a537b0922d2f7b6adef56532c08dff44551516690131494db" +
                "6021c7e3616c82c1bc2416abb919aaa06e8d30d82cc2981c2f5c900bfb8ee29d5c03deb1c0dacff80e" +
                "abe82ba64ed250a497162006824684db917963ecebe041b352a3e62d629cc97b95cac24265b175171e" +
                "5cb384cd0912aeb5b5dd9555f2dd1a9b20688201"
            ).decodeHex().toByteArray()
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Encoding", "br")
                .body(Buffer().write(brotli))
                .build(),
        )
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "application/zip")
                .body(Buffer().write(zip(json.toByteArray())))
                .build(),
        )

        val importer = BookSourceNetworkImporter()
        val brotliResult = importer.fetch(server.url("/br").toString())
        assertTrue(brotliResult is EngineResult.Success)
        assertTrue((brotliResult as EngineResult.Success).value.contains("\"brotli\": true"))
        assertEquals(EngineResult.Success(json), importer.fetch(server.url("/zip").toString()))
    }

    @Test
    fun unknownContentEncodingIsPassedThroughAndMalformedUtf8UsesReplacement() = withServer { server ->
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Encoding", "x-custom")
                .body("[]")
                .build(),
        )
        server.enqueue(MockResponse.Builder().body(Buffer().write(byteArrayOf(0xC3.toByte(), 0x28))).build())

        val importer = BookSourceNetworkImporter()
        assertEquals(EngineResult.Success("[]"), importer.fetch(server.url("/unknown").toString()))
        assertEquals(EngineResult.Success("�("), importer.fetch(server.url("/malformed").toString()))
    }

    @Test
    fun retainsTheExplicitBadcatDecodedBodyResourceLimit() = withServer { server ->
        server.enqueue(MockResponse.Builder().body("12345").build())

        val result = BookSourceNetworkImporter(maxResponseBytes = 4)
            .fetch(server.url("/large").toString())

        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        assertTrue(result.message.contains("资源上限"))
    }

    @Test
    fun fetchEachStreamsDecodedResponseIntoTheCallerReader() = withServer { server ->
        val payload = """[{"bookSourceUrl":"https://stream.example","bookSourceName":"Stream"}]"""
        server.enqueue(MockResponse.Builder().body(payload).build())
        var consumed = ""

        val result = BookSourceNetworkImporter().fetchEach(server.url("/stream").toString()) { reader ->
            consumed = reader.readText()
        }

        assertEquals(EngineResult.Success(Unit), result)
        assertEquals(payload, consumed)
    }

    @Test
    fun invalidUrlIsReportedWithoutOpeningNetwork() = runBlocking {
        val result = BookSourceNetworkImporter().fetch("file:///etc/passwd")

        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
    }

    @Test
    fun cancellationCancelsTheActiveOkHttpCall() = withServer { server ->
        coroutineScope {
            server.enqueue(
                MockResponse.Builder()
                    .bodyDelay(60, TimeUnit.SECONDS)
                    .body("[]")
                    .build(),
            )
            val task = async(Dispatchers.IO) {
                BookSourceNetworkImporter().fetch(server.url("/slow").toString())
            }
            withContext(Dispatchers.IO) {
                withTimeout(3_000) { server.takeRequest() }
            }
            task.cancelAndJoin()
            assertTrue(task.isCancelled)
        }
    }

    private fun withServer(block: suspend (MockWebServer) -> Unit) = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            block(server)
        } finally {
            server.close()
        }
    }

    private fun gzip(bytes: ByteArray): ByteArray =
        ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { it.write(bytes) }
            output.toByteArray()
        }

    private fun rawDeflate(bytes: ByteArray): ByteArray =
        ByteArrayOutputStream().use { output ->
            DeflaterOutputStream(output, Deflater(Deflater.DEFAULT_COMPRESSION, true)).use {
                it.write(bytes)
            }
            output.toByteArray()
        }

    private fun zip(bytes: ByteArray): ByteArray =
        ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use {
                it.putNextEntry(ZipEntry("sources.json"))
                it.write(bytes)
                it.closeEntry()
                it.putNextEntry(ZipEntry("ignored.json"))
                it.write("not imported".toByteArray())
                it.closeEntry()
            }
            output.toByteArray()
        }
}
