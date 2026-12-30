package app.badcat.engine

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class SourceHttpRequestBinaryBodyTest {

    @Test
    fun rawRequestBodyBytesReachOkHttpWithoutCharsetReencoding() = runBlocking {
        val payload = byteArrayOf(0x00, 0xFF.toByte(), 0x41, 0x0D, 0x0A, 0x7F)
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedBody = AtomicReference<ByteArray?>()
        val serverFailure = AtomicReference<Throwable?>()
        val serverThread = thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val input = socket.getInputStream()
                    readLine(input) // request line
                    var contentLength = -1
                    while (true) {
                        val line = readLine(input)
                        if (line.isEmpty()) break
                        val separator = line.indexOf(':')
                        if (separator > 0 && line.substring(0, separator).equals("Content-Length", true)) {
                            contentLength = line.substring(separator + 1).trim().toInt()
                        }
                    }
                    check(contentLength == payload.size) { "Expected Content-Length ${payload.size}, got $contentLength" }
                    val bytes = ByteArray(contentLength)
                    var offset = 0
                    while (offset < bytes.size) {
                        val count = input.read(bytes, offset, bytes.size - offset)
                        check(count > 0) { "Request body ended early" }
                        offset += count
                    }
                    receivedBody.set(bytes)
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                            .toByteArray(StandardCharsets.ISO_8859_1),
                    )
                    socket.getOutputStream().flush()
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            }
        }

        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "media3-binary-body",
                    url = "http://127.0.0.1:${server.localPort}/upload",
                    method = "POST",
                    headers = mapOf("Content-Type" to "application/octet-stream"),
                    preserveExplicitBodyContentType = true,
                    useCookieJar = false,
                    bodyBytes = payload,
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals("ok", response.body)
            serverThread.join(5_000)
            serverFailure.get()?.let { throw AssertionError("Local HTTP fixture failed", it) }
            assertContentEquals(payload, receivedBody.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    private fun readLine(input: InputStream): String {
        val output = ByteArrayOutputStream()
        while (true) {
            val value = input.read()
            if (value == -1 || value == '\n'.code) break
            if (value != '\r'.code) output.write(value)
        }
        return String(output.toByteArray(), StandardCharsets.ISO_8859_1)
    }
}
