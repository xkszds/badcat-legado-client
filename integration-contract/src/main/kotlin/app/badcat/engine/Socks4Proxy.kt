package app.badcat.engine

import okhttp3.Dns
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketAddress
import java.net.SocketException
import java.net.UnknownHostException
import java.net.IDN
import java.nio.charset.StandardCharsets
import javax.net.SocketFactory

/** SOCKS4a tunnel factory with proxy-side DNS for hostnames. */
internal class Socks4SocketFactory(
    private val proxyHost: String,
    private val proxyPort: Int,
    private val proxyDns: Dns = Dns.SYSTEM,
) : SocketFactory() {
    override fun createSocket(): Socket = Socks4Socket(proxyHost, proxyPort, proxyDns)

    override fun createSocket(host: String?, port: Int): Socket =
        createSocket().apply {
            val targetHost = host?.takeIf { it.isNotBlank() }
                ?: throw SocketException("SOCKS4a target host is missing")
            connect(InetSocketAddress.createUnresolved(targetHost, port))
        }

    override fun createSocket(
        host: String?,
        port: Int,
        localHost: InetAddress?,
        localPort: Int,
    ): Socket = createSocket().apply {
        if (localHost != null) bind(InetSocketAddress(localHost, localPort))
        connect(InetSocketAddress.createUnresolved(
            host?.takeIf { it.isNotBlank() } ?: throw SocketException("SOCKS4a target host is missing"),
            port,
        ))
    }

    override fun createSocket(host: InetAddress?, port: Int): Socket =
        createSocket().apply { connect(InetSocketAddress(host, port)) }

    override fun createSocket(
        address: InetAddress?,
        port: Int,
        localAddress: InetAddress?,
        localPort: Int,
    ): Socket = createSocket().apply {
        if (localAddress != null) bind(InetSocketAddress(localAddress, localPort))
        connect(InetSocketAddress(address, port))
    }
}

private class Socks4Socket(
    private val proxyHost: String,
    private val proxyPort: Int,
    private val proxyDns: Dns,
) : Socket() {
    private val delegate = Socket()

    @Volatile
    private var connected = false

    @Volatile
    private var closed = false

    override fun connect(endpoint: SocketAddress?) = connect(endpoint, 0)

    override fun connect(endpoint: SocketAddress?, timeout: Int) {
        if (closed) throw SocketException("Socket is closed")
        if (connected) throw SocketException("Socket is already connected")
        val target = endpoint as? InetSocketAddress
            ?: throw SocketException("Unsupported SOCKS4a target endpoint")
        val proxyAddress = proxyDns.lookup(proxyHost).firstOrNull()
            ?: throw UnknownHostException("SOCKS4 proxy host did not resolve")
        delegate.connect(InetSocketAddress(proxyAddress, proxyPort), timeout)
        val originalTimeout = delegate.soTimeout
        delegate.soTimeout = timeout.takeIf { it > 0 } ?: 15_000
        try {
            Socks4aProtocol.connect(
                delegate.getInputStream(),
                delegate.getOutputStream(),
                target.hostString,
                target.port,
            )
            connected = true
        } catch (failure: IOException) {
            runCatching { delegate.close() }
            throw failure
        } finally {
            runCatching { delegate.soTimeout = originalTimeout }
        }
    }

    override fun bind(bindpoint: SocketAddress?) = delegate.bind(bindpoint)
    override fun getInputStream() = delegate.getInputStream()
    override fun getOutputStream() = delegate.getOutputStream()
    override fun setSoTimeout(timeout: Int) { delegate.soTimeout = timeout }
    override fun getSoTimeout(): Int = delegate.soTimeout
    override fun setTcpNoDelay(on: Boolean) { delegate.tcpNoDelay = on }
    override fun getTcpNoDelay(): Boolean = delegate.tcpNoDelay
    override fun setKeepAlive(on: Boolean) { delegate.keepAlive = on }
    override fun getKeepAlive(): Boolean = delegate.keepAlive
    override fun setReuseAddress(on: Boolean) { delegate.reuseAddress = on }
    override fun getReuseAddress(): Boolean = delegate.reuseAddress
    override fun shutdownInput() = delegate.shutdownInput()
    override fun shutdownOutput() = delegate.shutdownOutput()

    override fun close() {
        closed = true
        delegate.close()
    }

    override fun isConnected(): Boolean = connected && delegate.isConnected
    override fun isClosed(): Boolean = closed || delegate.isClosed
    override fun isBound(): Boolean = delegate.isBound
    override fun isInputShutdown(): Boolean = delegate.isInputShutdown
    override fun isOutputShutdown(): Boolean = delegate.isOutputShutdown
    override fun getInetAddress() = delegate.inetAddress
    override fun getLocalAddress() = delegate.localAddress
    override fun getPort(): Int = delegate.port
    override fun getLocalPort(): Int = delegate.localPort
    override fun getRemoteSocketAddress(): SocketAddress? = delegate.remoteSocketAddress
    override fun getLocalSocketAddress(): SocketAddress? = delegate.localSocketAddress
}

internal object Socks4aProtocol {
    fun connect(
        input: InputStream,
        output: OutputStream,
        targetHost: String,
        targetPort: Int,
    ) {
        if (targetPort !in 1..65535) throw IOException("Invalid SOCKS4a target port")
        val ipv4 = parseIpv4(targetHost)
        val hostname = if (ipv4 == null) {
            if (':' in targetHost) throw IOException("SOCKS4a does not support IPv6 target literals")
            val ascii = try {
                IDN.toASCII(targetHost).toByteArray(StandardCharsets.US_ASCII)
            } catch (_: IllegalArgumentException) {
                throw IOException("Invalid SOCKS4a target hostname")
            }
            if (ascii.isEmpty() || ascii.size > 255) throw IOException("Invalid SOCKS4a target hostname")
            ascii
        } else null

        val request = ByteArrayOutputStream().apply {
            write(0x04) // SOCKS version 4
            write(0x01) // CONNECT
            write(targetPort shr 8)
            write(targetPort)
            write(ipv4 ?: byteArrayOf(0, 0, 0, 1)) // SOCKS4a marker for remote DNS
            write(0) // empty USERID; SOCKS4 credentials are intentionally unsupported
            if (hostname != null) {
                write(hostname)
                write(0)
            }
        }
        output.write(request.toByteArray())
        output.flush()

        val response = ByteArray(8)
        var offset = 0
        while (offset < response.size) {
            val count = input.read(response, offset, response.size - offset)
            if (count < 0) throw EOFException("Incomplete SOCKS4a response")
            offset += count
        }
        val version = response[0].toInt() and 0xff
        val status = response[1].toInt() and 0xff
        if (version != 0 || status != 90) {
            throw IOException("SOCKS4a CONNECT failed: reply version=$version status=$status")
        }
    }

    private fun parseIpv4(host: String): ByteArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val address = ByteArray(4)
        for (index in address.indices) {
            val value = parts[index].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            address[index] = value.toByte()
        }
        return address
    }
}
