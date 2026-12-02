package app.badcat.client.runtime

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.engine.NetworkAwareSourceDns
import java.util.Collections
import java.util.WeakHashMap

/**
 * Observes Android's default network once per process. OkHttp uses Android's default socket routing and a resolver that queries the
 * current default Network. When that default changes (including VPN
 * connect/disconnect), client pools are rotated so later calls cannot reuse
 * sockets from the previous route.
 */
internal object SourceNetworkMonitor {
    private val lock = Any()
    private val clients = Collections.newSetFromMap(
        WeakHashMap<OkHttpSourceRequestClient, Boolean>(),
    )
    @Volatile
    private var registeredCallback: ConnectivityManager.NetworkCallback? = null

    fun register(context: Context, client: OkHttpSourceRequestClient) {
        synchronized(lock) {
            clients += client
            if (registeredCallback != null) return
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = rotateNetworkClients()
                override fun onLost(network: Network) = rotateNetworkClients()
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) = rotateNetworkClients()
            }
            runCatching { manager.registerDefaultNetworkCallback(callback) }
                .onSuccess { registeredCallback = callback }
        }
    }

    private fun rotateNetworkClients() {
        val snapshot = synchronized(lock) { clients.toList() }
        snapshot.forEach { client ->
            runCatching { client.evictIdleConnectionsForNetworkChange() }
        }
    }
}


internal fun createSourceDns(context: Context): NetworkAwareSourceDns {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    return NetworkAwareSourceDns { hostname ->
        // Resolve against the current default Network for every lookup. If
        // Android has no active default Network during a VPN handover, fail
        // closed rather than briefly falling back to an unbound system resolver.
        val activeNetwork = manager?.activeNetwork
            ?: throw java.net.UnknownHostException("No active Android default network")
        activeNetwork.getAllByName(hostname).toList()
    }
}

/** A privacy-limited snapshot; null means Android could not report that property. */
internal data class SourceNetworkSnapshot(
    val vpnActive: Boolean?,
    val internetAvailable: Boolean?,
    val validated: Boolean?,
    val metered: Boolean?,
) {
    fun toDiagnosticString(): String = listOf(
        "vpn=" + (vpnActive?.let { if (it) "active" else "inactive" } ?: "unknown"),
        "internet=" + (internetAvailable?.let { if (it) "yes" else "no" } ?: "unknown"),
        "validated=" + (validated?.let { if (it) "yes" else "no" } ?: "unknown"),
        "metered=" + (metered?.let { if (it) "yes" else "no" } ?: "unknown"),
    ).joinToString(" ")
}

internal object VpnNetworkDiagnostics {
    fun snapshot(context: Context): SourceNetworkSnapshot = runCatching {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return@runCatching unknown()
        val network = manager.activeNetwork ?: return@runCatching SourceNetworkSnapshot(
            vpnActive = null,
            internetAvailable = false,
            validated = false,
            metered = null,
        )
        val capabilities = manager.getNetworkCapabilities(network)
            ?: return@runCatching unknown()
        SourceNetworkSnapshot(
            vpnActive = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            internetAvailable = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            metered = manager.isActiveNetworkMetered,
        )
    }.getOrElse { unknown() }

    private fun unknown() = SourceNetworkSnapshot(
        vpnActive = null,
        internetAvailable = null,
        validated = null,
        metered = null,
    )
}
