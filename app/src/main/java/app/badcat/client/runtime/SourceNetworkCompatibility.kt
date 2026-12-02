package app.badcat.client.runtime

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.engine.NetworkAwareSourceDns
import app.badcat.engine.SourceNetworkEvent
import app.badcat.engine.SourceTransportProfile
import android.util.Base64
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


/** User-selectable behavior for source-scoped network diagnosis and adaptation. */
enum class SourceCompatibilityMode(val storedValue: String) {
    SMART("smart"),
    DIAGNOSE_ONLY("diagnose_only"),
    MANUAL("manual");

    companion object {
        fun fromStored(value: String?): SourceCompatibilityMode =
            entries.firstOrNull { it.storedValue == value } ?: SMART
    }
}

/**
 * Persists only bounded transport preferences and coarse diagnostic outcomes.
 * It never stores URLs, search terms, headers, cookies, response bodies or tokens.
 */
class SourceNetworkCompatibilityStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "badcat_source_compatibility",
        Context.MODE_PRIVATE,
    )

    fun mode(): SourceCompatibilityMode =
        SourceCompatibilityMode.fromStored(preferences.getString(KEY_MODE, SourceCompatibilityMode.SMART.storedValue))

    fun setMode(mode: SourceCompatibilityMode) {
        preferences.edit().putString(KEY_MODE, mode.storedValue).apply()
    }

    fun profile(sourceId: String): SourceTransportProfile? {
        val prefix = sourceKey(sourceId)
        return when (mode()) {
            SourceCompatibilityMode.DIAGNOSE_ONLY -> null
            SourceCompatibilityMode.MANUAL -> manualProfile(sourceId)
            SourceCompatibilityMode.SMART -> {
                val forceHttp1 = preferences.getBoolean(prefix + "_http1", false)
                val connect = preferences.getInt(prefix + "_connect", 20).toLong()
                val read = preferences.getInt(prefix + "_read", 45).toLong()
                if (!forceHttp1 && connect <= 20L && read <= 45L) null
                else SourceTransportProfile(
                    forceHttp1 = forceHttp1,
                    connectTimeoutSeconds = connect.takeIf { it > 20L },
                    readTimeoutSeconds = read.takeIf { it > 45L },
                )
            }
        }
    }

    /** Explicit source-scoped settings used only while Manual mode is selected. */
    fun manualProfile(sourceId: String): SourceTransportProfile? {
        val key = sourceKey(sourceId) + "_manual"
        if (!preferences.getBoolean(key + "_enabled", false)) return null
        return SourceTransportProfile(
            forceHttp1 = preferences.getBoolean(key + "_http1", false),
            connectTimeoutSeconds = preferences.getInt(key + "_connect", 20).toLong(),
            readTimeoutSeconds = preferences.getInt(key + "_read", 45).toLong(),
        )
    }

    fun setManualProfile(
        sourceId: String,
        forceHttp1: Boolean,
        connectTimeoutSeconds: Int,
        readTimeoutSeconds: Int,
    ) {
        require(sourceId.isNotBlank())
        val key = sourceKey(sourceId) + "_manual"
        preferences.edit()
            .putBoolean(key + "_enabled", true)
            .putBoolean(key + "_http1", forceHttp1)
            .putInt(key + "_connect", connectTimeoutSeconds.coerceIn(20, 30))
            .putInt(key + "_read", readTimeoutSeconds.coerceIn(45, 60))
            .putString(sourceKey(sourceId) + "_last", "manual_profile_saved")
            .apply()
    }

    /** Clear learned and manual transport overrides without erasing diagnosis history. */
    fun resetSourceProfile(sourceId: String) {
        val key = sourceKey(sourceId)
        preferences.edit()
            .remove(key + "_http1")
            .remove(key + "_connect")
            .remove(key + "_read")
            .remove(key + "_manual_enabled")
            .remove(key + "_manual_http1")
            .remove(key + "_manual_connect")
            .remove(key + "_manual_read")
            .putString(key + "_last", "profile_reset")
            .apply()
    }

    /** Persist coarse phase diagnosis and apply only evidence-backed bounded changes. */
    fun observeTransportEvent(sourceId: String, method: String, event: SourceNetworkEvent) {
        if (sourceId.isBlank()) return
        val key = sourceKey(sourceId)
        val error = event.error.orEmpty()
        val errorType = error.substringBefore(':').take(48)
        val diagnosis = when {
            event.phase == "dnsEnd" -> "dns_resolved"
            event.phase == "connectEnd" -> "tcp_connected"
            event.phase == "tlsEnd" -> "tls_established"
            event.phase == "responseHeadersEnd" &&
                event.statusCode != null && event.statusCode !in 200..299 ->
                "http_status_${event.statusCode}"
            event.phase == "responseHeadersEnd" -> "http_response_received"
            event.phase == "connectFailed" && error.contains("SocketTimeoutException") ->
                "tcp_connect_timeout"
            event.phase == "connectFailed" -> "tcp_connect_failed"
            event.phase == "callFailed" && error.contains("UnknownHostException") ->
                "dns_failed"
            event.phase == "callFailed" &&
                (error.contains("SSLException") || error.contains("SSLHandshakeException")) ->
                "tls_failed"
            event.phase == "callFailed" && error.contains("PROTOCOL_ERROR", ignoreCase = true) ->
                "http2_protocol_error"
            event.phase == "callFailed" && error.contains("SocketTimeoutException") &&
                preferences.getString(key + "_diagnosis", null) == "tcp_connect_timeout" -> null
            event.phase == "callFailed" -> "request_failed"
            event.phase == "callEnd" &&
                preferences.getString(key + "_diagnosis", null)?.startsWith("http_status_") == true -> null
            event.phase == "callEnd" -> "request_complete"
            else -> null
        }
        val edit = preferences.edit()
        diagnosis?.let {
            edit.putString(key + "_diagnosis", it)
                .putString(key + "_error_type", errorType)
        }

        if (mode() == SourceCompatibilityMode.SMART) {
            when {
                event.phase == "connectFailed" &&
                    error.contains("SocketTimeoutException") -> {
                    val current = preferences.getInt(key + "_connect", 20)
                    if (current < 30) edit.putInt(key + "_connect", 30)
                        .putString(key + "_last", "connect_timeout_extended")
                }
                event.phase == "callFailed" &&
                    error.contains("PROTOCOL_ERROR", ignoreCase = true) -> {
                    // Applies to the next request only; never replay this call.
                    // A POST may already have reached the server before its reset was observed.
                    edit.putBoolean(key + "_http1", true)
                        .putString(
                            key + "_last",
                            "http1_fallback_next_" + method.uppercase().take(8),
                        )
                }
            }
        }
        edit.apply()
    }

    fun lastDiagnosis(sourceId: String): String? =
        preferences.getString(sourceKey(sourceId) + "_diagnosis", null)

    /** Store a coarse search-stage result, never the query or returned book metadata. */
    fun recordSearchOutcome(sourceId: String, resultCount: Int?, category: String) {
        if (sourceId.isBlank()) return
        preferences.edit()
            .putString(sourceKey(sourceId) + "_search", when {
                resultCount != null && resultCount > 0 -> "results"
                resultCount == 0 -> "empty"
                else -> category.take(40)
            })
            .apply()
    }

    fun lastAdjustment(sourceId: String): String? =
        preferences.getString(sourceKey(sourceId) + "_last", null)

    fun lastSearchOutcome(sourceId: String): String? =
        preferences.getString(sourceKey(sourceId) + "_search", null)

    private fun sourceKey(sourceId: String): String =
        "source_" + Base64.encodeToString(
            sourceId.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )

    private companion object {
        const val KEY_MODE = "mode"
    }
}
