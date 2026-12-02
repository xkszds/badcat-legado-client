package app.badcat.engine

import java.net.InetAddress
import java.net.ServerSocket
import java.util.Base64
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class ProxyTransportIntegrationTest {

    @Test
    fun authenticatedHttpProxyUsesCurrentNetworkDnsAndAnswersOne407Challenge() = runBlocking {
        val server = ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val requests = Collections.synchronizedList(mutableListOf<Map<String, String>>())
        val requestLines = Collections.synchronizedList(mutableListOf<String?>())
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        requestLines += reader.readLine()
                        val headers = linkedMapOf<String, String>()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            val separator = line.indexOf(':')
                            if (separator > 0) {
                                headers[line.substring(0, separator).lowercase()] =
                                    line.substring(separator + 1).trim()
                            }
                        }
                        requests += headers
                        val response = if (index == 0) {
                            "HTTP/1.1 407 Proxy Authentication Required\r\n" +
                                "Proxy-Authenticate: Basic realm=\"fixture\"\r\n" +
                                "Content-Length: 0\r\nConnection: close\r\n\r\n"
                        } else {
                            "HTTP/1.1 200 OK\r\n" +
                                "Content-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                dns = NetworkAwareSourceDns { hostname ->
                    assertEquals("proxy.invalid", hostname)
                    listOf(InetAddress.getByName("127.0.0.1"))
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "authenticated-http-proxy-fixture",
                    url = "http://reader.invalid/book?id=1",
                    headers = mapOf("Authorization" to "Bearer origin-secret"),
                    proxyConfig = parseProxyConfig(
                        "http://proxy-user:proxy-pass@proxy.invalid:" + server.localPort,
                    ),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "HTTP proxy auth fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("HTTP proxy auth fixture failed", it) }
            assertEquals(2, requests.size)
            assertTrue(requestLines.all { it == "GET http://reader.invalid/book?id=1 HTTP/1.1" })
            assertEquals(null, requests[0]["proxy-authorization"])
            assertEquals(
                "Basic " + Base64.getEncoder().encodeToString(
                    "proxy-user:proxy-pass".toByteArray(Charsets.ISO_8859_1),
                ),
                requests[1]["proxy-authorization"],
            )
            assertEquals("Bearer origin-secret", requests[0]["authorization"])
            assertEquals("Bearer origin-secret", requests[1]["authorization"])
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun authenticatedSocks5UsesCurrentNetworkForProxyDnsAndRemoteDnsForTarget() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val handshake = AtomicReference<List<String>>(emptyList())
        val requestLine = AtomicReference<String?>()
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val input = socket.getInputStream()
                    val output = socket.getOutputStream()
                    fun readByte(): Int = input.read().also {
                        if (it < 0) throw java.io.EOFException("SOCKS5 fixture ended early")
                    }
                    fun readBytes(size: Int): ByteArray {
                        val bytes = input.readNBytes(size)
                        if (bytes.size != size) throw java.io.EOFException("SOCKS5 fixture ended early")
                        return bytes
                    }
                    val greeting = readBytes(3)
                    output.write(byteArrayOf(0x05, 0x02))
                    output.flush()
                    val authVersion = readByte()
                    val usernameLength = readByte()
                    val username = String(readBytes(usernameLength), Charsets.UTF_8)
                    val passwordLength = readByte()
                    val password = String(readBytes(passwordLength), Charsets.UTF_8)
                    output.write(byteArrayOf(0x01, 0x00))
                    output.flush()
                    val requestHeader = readBytes(4)
                    val addressType = requestHeader[3].toInt() and 0xff
                    val targetHost = when (addressType) {
                        0x01 -> InetAddress.getByAddress(readBytes(4)).hostAddress
                        0x03 -> String(readBytes(readByte()), Charsets.UTF_8)
                        0x04 -> InetAddress.getByAddress(readBytes(16)).hostAddress
                        else -> throw AssertionError("Unexpected SOCKS5 address type: " + addressType)
                    }
                    val targetPort = (readByte() shl 8) or readByte()
                    handshake.set(
                        listOf(
                            "greeting=" + greeting.joinToString(",") { (it.toInt() and 0xff).toString() },
                            "authVersion=" + authVersion,
                            "username=" + username,
                            "password=" + password,
                            "command=" + (requestHeader[1].toInt() and 0xff),
                            "target=" + targetHost + ":" + targetPort,
                        ),
                    )
                    output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 127, 0, 0, 1, 0, 0))
                    output.flush()
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(input, Charsets.UTF_8),
                    )
                    requestLine.set(reader.readLine())
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    output.write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray(Charsets.UTF_8),
                    )
                    output.flush()
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                dns = NetworkAwareSourceDns { hostname ->
                    assertEquals("proxy.invalid", hostname)
                    listOf(InetAddress.getByName("127.0.0.1"))
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "authenticated-socks5-proxy-fixture",
                    url = "http://reader.invalid/chapter?id=9",
                    proxyConfig = parseProxyConfig(
                        "socks5://socks-user:socks-pass@proxy.invalid:" + server.localPort,
                    ),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "SOCKS5 fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("SOCKS5 fixture failed", it) }
            assertTrue(handshake.get().contains("greeting=5,1,2"), handshake.get().toString())
            assertTrue(handshake.get().contains("authVersion=1"), handshake.get().toString())
            assertTrue(handshake.get().contains("username=socks-user"), handshake.get().toString())
            assertTrue(handshake.get().contains("password=socks-pass"), handshake.get().toString())
            assertTrue(handshake.get().contains("command=1"), handshake.get().toString())
            assertTrue(handshake.get().contains("target=reader.invalid:80"), handshake.get().toString())
            assertEquals("GET /chapter?id=9 HTTP/1.1", requestLine.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun socks5AuthenticationFailureStopsBeforeOriginRequest() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val httpRequestObserved = AtomicBoolean(false)
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val input = socket.getInputStream()
                    val output = socket.getOutputStream()
                    val greeting = input.readNBytes(3)
                    if (greeting.size != 3) throw java.io.EOFException("Missing SOCKS5 greeting")
                    output.write(byteArrayOf(0x05, 0x02))
                    output.flush()
                    val authVersion = input.read()
                    val usernameLength = input.read()
                    if (usernameLength < 0) throw java.io.EOFException("Missing SOCKS5 username")
                    input.readNBytes(usernameLength)
                    val passwordLength = input.read()
                    if (passwordLength < 0) throw java.io.EOFException("Missing SOCKS5 password")
                    input.readNBytes(passwordLength)
                    output.write(byteArrayOf(0x01, 0x01))
                    output.flush()
                    httpRequestObserved.set(input.read() >= 0)
                    if (authVersion != 0x01) throw AssertionError("Unexpected auth version")
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                dns = NetworkAwareSourceDns { hostname ->
                    assertEquals("proxy.invalid", hostname)
                    listOf(InetAddress.getByName("127.0.0.1"))
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "rejected-socks5-proxy-fixture",
                    url = "http://reader.invalid/chapter",
                    proxyConfig = parseProxyConfig(
                        "socks5://bad-user:bad-pass@proxy.invalid:" + server.localPort,
                    ),
                ),
            )
            assertIs<EngineResult.Failure>(result)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "SOCKS5 rejection fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("SOCKS5 rejection fixture failed", it) }
            assertEquals(false, httpRequestObserved.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun socks4aProxyCarriesTheTargetHostnameWithoutLocalResolution() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val requestLine = AtomicReference<String?>()
        val handshake = AtomicReference<List<String>>(emptyList())
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val input = socket.getInputStream()
                    val output = socket.getOutputStream()
                    fun readByte(): Int = input.read().also {
                        if (it < 0) throw java.io.EOFException("SOCKS4 fixture ended early")
                    }
                    fun readNullTerminated(): String {
                        val bytes = java.io.ByteArrayOutputStream()
                        while (true) {
                            val value = readByte()
                            if (value == 0) break
                            bytes.write(value)
                        }
                        return bytes.toString(Charsets.UTF_8.name())
                    }

                    val version = readByte()
                    val command = readByte()
                    val port = (readByte() shl 8) or readByte()
                    val address = ByteArray(4) { readByte().toByte() }
                    val userId = readNullTerminated()
                    val host = if (
                        address[0].toInt() == 0 && address[1].toInt() == 0 &&
                        address[2].toInt() == 0 && address[3].toInt() == 1
                    ) readNullTerminated() else InetAddress.getByAddress(address).hostAddress
                    handshake.set(
                        listOf(
                            "version=" + version,
                            "command=" + command,
                            "port=" + port,
                            "userId=" + userId,
                            "host=" + host,
                        ),
                    )
                    output.write(byteArrayOf(0x00, 0x5a, 0, 0, 0, 0, 0, 0))
                    output.flush()

                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(input, Charsets.UTF_8),
                    )
                    requestLine.set(reader.readLine())
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    output.write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray(Charsets.UTF_8),
                    )
                    output.flush()
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                dns = NetworkAwareSourceDns { hostname ->
                    assertEquals("proxy.invalid", hostname)
                    listOf(InetAddress.getByName("127.0.0.1"))
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "socks4a-proxy-fixture",
                    url = "http://reader.invalid/chapter?id=4",
                    proxyConfig = parseProxyConfig("socks4://proxy.invalid:" + server.localPort),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "SOCKS4a fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("SOCKS4a fixture failed", it) }
            assertTrue(handshake.get().contains("version=4"), handshake.get().toString())
            assertTrue(handshake.get().contains("command=1"), handshake.get().toString())
            assertTrue(handshake.get().contains("port=80"), handshake.get().toString())
            assertTrue(handshake.get().contains("host=reader.invalid"), handshake.get().toString())
            assertEquals("GET /chapter?id=4 HTTP/1.1", requestLine.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun httpProxyDoesNotSendBasicCredentialsForNonBasicChallenge() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val receivedHeaders = AtomicReference<Map<String, String>>(emptyMap())
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                    )
                    reader.readLine()
                    val headers = linkedMapOf<String, String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        val separator = line.indexOf(':')
                        if (separator > 0) {
                            headers[line.substring(0, separator).lowercase()] =
                                line.substring(separator + 1).trim()
                        }
                    }
                    receivedHeaders.set(headers)
                    socket.getOutputStream().write(
                        ("HTTP/1.1 407 Proxy Authentication Required\r\n" +
                            "Proxy-Authenticate: Digest realm=\"fixture\", nonce=\"test\"\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n").toByteArray(Charsets.UTF_8),
                    )
                    socket.getOutputStream().flush()
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "unsupported-proxy-auth-fixture",
                    url = "http://reader.invalid/chapter",
                    proxyConfig = parseProxyConfig(
                        "http://user:secret@127.0.0.1:" + server.localPort,
                    ),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(407, response.statusCode)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "non-Basic proxy challenge fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("non-Basic proxy challenge fixture failed", it) }
            assertEquals(null, receivedHeaders.get()["proxy-authorization"])
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun unauthenticatedSocks5UsesRemoteDnsAndCarriesTheHttpRequest() = runBlocking {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5_000
        val handshake = AtomicReference<List<String>>(emptyList())
        val requestLine = AtomicReference<String?>()
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val input = socket.getInputStream()
                    val output = socket.getOutputStream()
                    fun readByte(): Int = input.read().also {
                        if (it < 0) throw java.io.EOFException("SOCKS5 fixture ended early")
                    }
                    fun readBytes(size: Int): ByteArray {
                        val bytes = input.readNBytes(size)
                        if (bytes.size != size) throw java.io.EOFException("SOCKS5 fixture ended early")
                        return bytes
                    }
                    val version = readByte()
                    val methodCount = readByte()
                    val methods = readBytes(methodCount)
                    if (version != 5 || 0 !in methods.map { it.toInt() and 0xff }) {
                        throw AssertionError("SOCKS5 client did not offer no-auth: version=" + version)
                    }
                    output.write(byteArrayOf(0x05, 0x00))
                    output.flush()
                    val requestHeader = readBytes(4)
                    val addressType = requestHeader[3].toInt() and 0xff
                    val targetHost = when (addressType) {
                        0x01 -> InetAddress.getByAddress(readBytes(4)).hostAddress
                        0x03 -> String(readBytes(readByte()), Charsets.UTF_8)
                        0x04 -> InetAddress.getByAddress(readBytes(16)).hostAddress
                        else -> throw AssertionError("Unexpected SOCKS5 address type: " + addressType)
                    }
                    val targetPort = (readByte() shl 8) or readByte()
                    handshake.set(listOf("host=" + targetHost, "port=" + targetPort))
                    output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 127, 0, 0, 1, 0, 0))
                    output.flush()
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(input, Charsets.UTF_8),
                    )
                    requestLine.set(reader.readLine())
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    output.write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray(Charsets.UTF_8),
                    )
                    output.flush()
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val proxyDnsUsed = AtomicBoolean(false)
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                dns = NetworkAwareSourceDns { hostname ->
                    assertEquals("proxy.invalid", hostname)
                    proxyDnsUsed.set(true)
                    listOf(InetAddress.getByName("127.0.0.1"))
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "unauthenticated-socks5-fixture",
                    url = "http://reader.invalid/chapter?id=5",
                    proxyConfig = parseProxyConfig("socks5://proxy.invalid:" + server.localPort),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "SOCKS5 no-auth fixture did not finish")
            serverFailure.get()?.let { throw AssertionError("SOCKS5 no-auth fixture failed", it) }
            assertTrue(proxyDnsUsed.get(), "SOCKS5 proxy host bypassed the injected current-network DNS")
            assertTrue(handshake.get().contains("host=reader.invalid"), handshake.get().toString())
            assertTrue(handshake.get().contains("port=80"), handshake.get().toString())
            assertEquals("GET /chapter?id=5 HTTP/1.1", requestLine.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

}
