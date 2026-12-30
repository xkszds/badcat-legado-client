package app.badcat.engine

import okhttp3.Dns
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LegadoUrlNetworkOptionsTest {

    @Test
    fun parsesCommaSeparatedIpv4AndBracketedIpv6LiteralsInOrder() {
        val addresses = parseLegadoDnsIpAddresses(" 1.1.1.1, [2001:db8::1], 8.8.8.8 ")
        assertEquals(
            listOf(
                InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)),
                InetAddress.getByName("2001:db8::1"),
                InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)),
            ),
            addresses,
        )
    }

    @Test
    fun rejectsEmptyHostnamesMalformedAndNonIpValues() {
        listOf("", " , ", "dns.example", "256.1.1.1", "1.2.3", "[2001:db8::1", "fe80::1%eth0")
            .forEach { value ->
                assertFailsWith<IllegalArgumentException> {
                    parseLegadoDnsIpAddresses(value)
                }
            }
    }

    @Test
    fun appliesOverrideOnlyToMatchingHostAndUsesFallbackForOtherHosts() {
        val fallbackCalls = mutableListOf<String>()
        val fallback = Dns { hostname ->
            fallbackCalls += hostname
            listOf(InetAddress.getByAddress(byteArrayOf(9, 9, 9, 9)))
        }
        val override = parseLegadoDnsIpAddresses("1.1.1.1,8.8.8.8")
        val dns = buildLegadoScopedDns("Reader.Example", override, fallback)

        assertEquals(override, dns.lookup("reader.example"))
        assertEquals(
            listOf(InetAddress.getByAddress(byteArrayOf(9, 9, 9, 9))),
            dns.lookup("cdn.example"),
        )
        assertEquals(listOf("cdn.example"), fallbackCalls)
    }

    @Test
    fun scopedDnsRejectsMissingHostOrAddresses() {
        val fallback = Dns.SYSTEM
        val address = listOf(InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)))
        assertFailsWith<IllegalArgumentException> {
            buildLegadoScopedDns(" ", address, fallback)
        }
        assertFailsWith<IllegalArgumentException> {
            buildLegadoScopedDns("reader.example", emptyList(), fallback)
        }
    }
}
