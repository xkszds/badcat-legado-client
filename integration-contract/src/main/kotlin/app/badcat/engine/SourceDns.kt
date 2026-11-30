package app.badcat.engine

import okhttp3.Dns
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/** Legado AnalyzeUrl dnsIp/resolveIp compatibility, scoped to the initial request host. */
internal fun parseDnsIpAddresses(value: String): List<InetAddress> {
    val values = value.split(',').map(String::trim).filter(String::isNotEmpty)
    require(values.isNotEmpty()) { "dnsIp must contain at least one IPv4 or IPv6 address" }
    return values.map { raw ->
        val host = when {
            raw.startsWith('[') && raw.endsWith(']') -> raw.substring(1, raw.lastIndex)
            raw.startsWith('[') || raw.endsWith(']') -> throw IllegalArgumentException("Invalid dnsIp address")
            else -> raw
        }
        require(host.isNotBlank() && host.none(Char::isWhitespace) && '%' !in host) {
            "dnsIp must contain only IPv4 or IPv6 address literals"
        }
        val address = if (':' in host) runCatching { InetAddress.getByName(host) }.getOrNull()
            else parseIpv4(host)
        require(address is Inet4Address || address is Inet6Address) {
            "dnsIp must contain only IPv4 or IPv6 address literals"
        }
        address
    }
}

internal fun buildScopedDns(targetHost: String, addresses: List<InetAddress>, fallback: Dns): Dns {
    require(targetHost.isNotBlank()) { "dnsIp requires a valid HTTP host" }
    require(addresses.isNotEmpty()) { "dnsIp requires at least one IP address" }
    return Dns { hostname ->
        if (hostname.equals(targetHost, ignoreCase = true)) addresses else fallback.lookup(hostname)
    }
}

private fun parseIpv4(value: String): InetAddress? {
    val parts = value.split('.')
    if (parts.size != 4 || parts.any { it.isEmpty() || it.any { char -> !char.isDigit() } }) return null
    val bytes = ByteArray(4)
    parts.forEachIndexed { index, part ->
        val octet = part.toIntOrNull()?.takeIf { it in 0..255 } ?: return null
        bytes[index] = octet.toByte()
    }
    return InetAddress.getByAddress(bytes)
}
