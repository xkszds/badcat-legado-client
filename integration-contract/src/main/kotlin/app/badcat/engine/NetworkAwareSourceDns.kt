package app.badcat.engine

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Resolves against Android's current default network when one is available.
 * The supplier is evaluated for every lookup so a VPN/default-network handover
 * cannot leave this DNS adapter pinned to the previous Network.
 *
 * A null supplier result means Android has no active Network and permits the
 * normal JVM/Android resolver fallback. An empty list or thrown exception from
 * an active network is a DNS failure and is deliberately not bypassed.
 */
class NetworkAwareSourceDns(
    private val activeNetworkLookup: (String) -> List<InetAddress>?,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        require(hostname.isNotBlank()) { "DNS hostname must not be blank" }
        val currentNetworkAddresses = activeNetworkLookup(hostname)
            ?: return Dns.SYSTEM.lookup(hostname)
        if (currentNetworkAddresses.isEmpty()) {
            throw UnknownHostException("Active Android network returned no DNS addresses")
        }
        return currentNetworkAddresses.toList()
    }
}
