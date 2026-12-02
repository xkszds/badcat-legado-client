package app.badcat.engine

import java.net.InetAddress
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class NetworkAwareSourceDnsTest {
    @Test
    fun resolvesAgainstTheCurrentNetworkOnEveryLookup() {
        val first = InetAddress.getByAddress("reader.invalid", byteArrayOf(192.toByte(), 0, 2, 10))
        val second = InetAddress.getByAddress("reader.invalid", byteArrayOf(198.toByte(), 51, 100, 20))
        var activeAddresses = listOf(first)
        val queriedHosts = mutableListOf<String>()
        val dns = NetworkAwareSourceDns { hostname ->
            queriedHosts += hostname
            activeAddresses
        }

        assertEquals(listOf(first), dns.lookup("reader.invalid"))
        activeAddresses = listOf(second)
        assertEquals(listOf(second), dns.lookup("reader.invalid"))
        assertEquals(listOf("reader.invalid", "reader.invalid"), queriedHosts)
    }

    @Test
    fun fallsBackToSystemDnsOnlyWhenNoAndroidDefaultNetworkExists() {
        val dns = NetworkAwareSourceDns { null }
        assertTrue(dns.lookup("localhost").isNotEmpty())
    }

    @Test
    fun doesNotFallBackToUnboundDnsWhenAndroidHasNoDefaultNetwork() {
        val dns = NetworkAwareSourceDns {
            throw UnknownHostException("No active Android default network")
        }
        assertFailsWith<UnknownHostException> { dns.lookup("reader.invalid") }
    }

    @Test
    fun doesNotBypassAnActiveNetworkDnsFailure() {
        val dns = NetworkAwareSourceDns { emptyList() }
        assertFailsWith<UnknownHostException> { dns.lookup("reader.invalid") }
    }

    @Test
    fun propagatesActiveNetworkDnsErrorsInsteadOfFallingBackOutsideThatNetwork() {
        val dns = NetworkAwareSourceDns {
            throw UnknownHostException("active VPN resolver unavailable")
        }
        assertFailsWith<UnknownHostException> { dns.lookup("reader.invalid") }
    }
}
