package app.badcat.engine

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LegadoSocks5ProtocolTest {

    @Test
    fun performsRfc1929AuthenticationAndDomainConnectWithoutLocalDnsResolution() {
        val port = 443
        val input = ByteArrayInputStream(
            byteArrayOf(
                0x05, 0x02, // method selection: username/password
                0x01, 0x00, // authentication success
                0x05, 0x00, 0x00, 0x03, 0x01, 'x'.code.toByte(), // CONNECT reply: domain
                0x01, 0xbb.toByte(),
            ),
        )
        val output = ByteArrayOutputStream()
        LegadoSocks5Protocol.connect(
            input,
            output,
            "x",
            port,
            LegadoProxyCredentials("u", "p"),
        )
        val bytes = output.toByteArray()
        assertEquals(0x05, bytes[0].toInt() and 0xff)
        assertEquals(0x01, bytes[1].toInt() and 0xff)
        assertEquals(0x02, bytes[2].toInt() and 0xff)
        assertEquals(0x01, bytes[3].toInt() and 0xff)
        assertEquals('u'.code, bytes[4].toInt() and 0xff)
        assertEquals(0x01, bytes[5].toInt() and 0xff)
        assertEquals('p'.code, bytes[6].toInt() and 0xff)
        assertEquals('p'.code, bytes[7].toInt() and 0xff)
        assertEquals(0x05, bytes[8].toInt() and 0xff)
        assertEquals(0x01, bytes[9].toInt() and 0xff)
        assertEquals(0x00, bytes[10].toInt() and 0xff)
        assertEquals(0x03, bytes[11].toInt() and 0xff)
        assertEquals(0x01, bytes[12].toInt() and 0xff)
        assertEquals('x'.code, bytes[13].toInt() and 0xff)
        assertEquals(0x01, bytes[14].toInt() and 0xff)
        assertEquals(0xbb, bytes[15].toInt() and 0xff)
    }

    @Test
    fun rejectsProxyThatDoesNotOfferUsernamePasswordAuthentication() {
        val input = ByteArrayInputStream(byteArrayOf(0x05, 0x00))
        assertFailsWith<IOException> {
            LegadoSocks5Protocol.connect(
                input,
                ByteArrayOutputStream(),
                "reader.example",
                443,
                LegadoProxyCredentials("user", "pass"),
            )
        }
    }

    @Test
    fun rejectsFailedSocks5Authentication() {
        val input = ByteArrayInputStream(byteArrayOf(0x05, 0x02, 0x01, 0x01))
        assertFailsWith<IOException> {
            LegadoSocks5Protocol.connect(
                input,
                ByteArrayOutputStream(),
                "reader.example",
                443,
                LegadoProxyCredentials("user", "pass"),
            )
        }
    }
}
