package app.badcat.engine

import okhttp3.Dns
import java.net.InetAddress

/**
 * Bounded subset of the pinned Legado AnalyzeUrl dnsIp/resolveIp contract.
 *
 * IP literals are parsed without DNS lookups. The override is applied only to
 * the URL's original host; redirects and unrelated hosts use the base resolver.
 */
internal fun parseLegadoDnsIpAddresses(value: String): List<InetAddress> {
    val entries = value.split(',')
        .map(String::trim)
        .filter(String::isNotEmpty)
    require(entries.isNotEmpty()) {
        "dnsIp must contain only IPv4 or IPv6 addresses"
    }
    return entries.map { entry ->
        parseIpLiteral(entry)
            ?: throw IllegalArgumentException("dnsIp must contain only IPv4 or IPv6 addresses")
    }
}

internal fun buildLegadoScopedDns(
    targetHost: String,
    addresses: List<InetAddress>,
    fallback: Dns,
): Dns {
    require(targetHost.isNotBlank()) { "dnsIp requires a valid HTTP host" }
    require(addresses.isNotEmpty()) { "dnsIp requires at least one IP address" }
    return Dns { hostname ->
        if (hostname.equals(targetHost, ignoreCase = true)) {
            addresses
        } else {
            fallback.lookup(hostname)
        }
    }
}

private fun parseIpLiteral(value: String): InetAddress? {
    val literal = when {
        value.startsWith('[') && value.endsWith(']') -> value.substring(1, value.lastIndex)
        value.startsWith('[') || value.endsWith(']') -> return null
        else -> value
    }
    if (literal.isBlank() || literal.any { it.isWhitespace() } || '%' in literal) return null
    if (':' in literal) {
        // A colon forces the numeric IPv6 parser; hostnames are never resolved here.
        return runCatching { InetAddress.getByName(literal) }
            .getOrNull()
            ?.takeIf { it is java.net.Inet6Address }
    }
    val octets = literal.split('.')
    if (octets.size != 4 || octets.any { part ->
            part.isEmpty() || part.any { !it.isDigit() }
        }
    ) return null
    val bytes = ByteArray(4)
    octets.forEachIndexed { index, part ->
        val number = part.toIntOrNull()?.takeIf { it in 0..255 } ?: return null
        bytes[index] = number.toByte()
    }
    return runCatching { InetAddress.getByAddress(bytes) }.getOrNull()
}
