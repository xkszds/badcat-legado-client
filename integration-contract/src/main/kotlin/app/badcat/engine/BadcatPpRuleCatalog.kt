package app.badcat.engine

import java.net.IDN
import java.net.URI
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Immutable, offline snapshot of a decoded Badcat PPResponse.
 *
 * The exact protobuf bytes are retained so callers can archive/round-trip the
 * source asset without losing fields that this version of the model does not
 * understand. Host selection is deliberately exact: wildcard and parent-domain
 * inheritance are not inferred from the recovered implementation evidence.
 */
class BadcatPpRuleCatalog private constructor(
    private val decoded: BadcatPpResponse,
    rawResponse: ByteArray,
    coroutineContext: CoroutineContext,
) {
    private val wireBytes = rawResponse.copyOf().also { coroutineContext.ensureActive() }
    // Keep private rule models isolated from mutable ByteArray fields exposed by
    // protobuf unknown-field preservation. Public accessors always return copies.
    private val catalogItems: List<BadcatPpConfigItem> =
        immutableCopy(decoded.items, coroutineContext)

    /**
     * The bundled catalog is consulted on every detail/TOC/chapter response.
     * Normalize each source host once so request-time selection is O(1), while
     * retaining all colliding entries to preserve fail-closed ambiguity checks.
     */
    private val hostIndex: Map<String, List<BadcatPpConfigItem>> =
        buildHostIndex(catalogItems, coroutineContext)

    val version: Int get() = decoded.version
    val ppRuleVersion: Int get() = decoded.ppRuleVersion
    /** Returns a detached, read-only list with detached nested protobuf byte arrays. */
    val items: List<BadcatPpConfigItem>
        get() = immutableCopy(catalogItems, EmptyCoroutineContext)

    /** Returns a defensive copy of the complete original protobuf response. */
    fun originalWireBytes(): ByteArray = wireBytes.copyOf()

    /**
     * Selects one rule by exact normalized host. URL schemes, paths and ports do
     * not participate in matching. Ambiguous duplicate host records fail closed.
     */
    fun selectForUrl(urlOrHost: String): EngineResult<BadcatPpConfigItem?> {
        val host = normalizeHost(urlOrHost) ?: return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE,
            "Badcat PPRule lookup requires a valid HTTP(S) URL or host",
        )
        val matches = hostIndex[host].orEmpty()
        if (matches.size > 1) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat PPRule catalog contains ambiguous duplicate host entries",
            )
        }
        return EngineResult.Success(matches.singleOrNull()?.let { copyConfigItem(it) })
    }

    private fun copyConfigItem(
        item: BadcatPpConfigItem,
        coroutineContext: CoroutineContext = EmptyCoroutineContext,
    ): BadcatPpConfigItem {
        coroutineContext.ensureActive()
        return item.copy(
            listRule = item.listRule?.let { copyRule(it, coroutineContext) },
            contentRule = item.contentRule?.let { copyRule(it, coroutineContext) },
            bookNameRule = item.bookNameRule?.let { copyRule(it, coroutineContext) },
            authorRule = item.authorRule?.let { copyRule(it, coroutineContext) },
            unknownFields = copyByteArrays(item.unknownFields, coroutineContext),
        )
    }

    private fun copyRule(
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext = EmptyCoroutineContext,
    ): BadcatPpRule {
        coroutineContext.ensureActive()
        return rule.copy(unknownFields = copyByteArrays(rule.unknownFields, coroutineContext))
    }

    private fun copyByteArrays(values: List<ByteArray>, coroutineContext: CoroutineContext): List<ByteArray> {
        val copies = ArrayList<ByteArray>(values.size)
        values.forEach { value ->
            coroutineContext.ensureActive()
            copies += value.copyOf()
        }
        return java.util.Collections.unmodifiableList(copies)
    }

    private fun immutableCopy(
        values: List<BadcatPpConfigItem>,
        coroutineContext: CoroutineContext,
    ): List<BadcatPpConfigItem> {
        val copies = ArrayList<BadcatPpConfigItem>(values.size)
        values.forEach { value ->
            coroutineContext.ensureActive()
            copies += copyConfigItem(value, coroutineContext)
        }
        return java.util.Collections.unmodifiableList(copies)
    }

    private fun buildHostIndex(
        values: List<BadcatPpConfigItem>,
        coroutineContext: CoroutineContext,
    ): Map<String, List<BadcatPpConfigItem>> {
        val mutableIndex = LinkedHashMap<String, MutableList<BadcatPpConfigItem>>()
        values.forEach { item ->
            coroutineContext.ensureActive()
            normalizeHost(item.host)?.let { host -> mutableIndex.getOrPut(host) { ArrayList() }.add(item) }
        }
        val immutableIndex = LinkedHashMap<String, List<BadcatPpConfigItem>>(mutableIndex.size)
        mutableIndex.forEach { (host, items) ->
            coroutineContext.ensureActive()
            immutableIndex[host] = java.util.Collections.unmodifiableList(items)
        }
        return java.util.Collections.unmodifiableMap(immutableIndex)
    }

    companion object {
        fun decode(
            rawResponse: ByteArray,
            coroutineContext: CoroutineContext = EmptyCoroutineContext,
        ): EngineResult<BadcatPpRuleCatalog> {
            coroutineContext.ensureActive()
            return when (val result = BadcatPpRuleProtoDecoder.decodeResponse(rawResponse, coroutineContext)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    BadcatPpRuleCatalog(result.value, rawResponse, coroutineContext),
                )
            }.also { coroutineContext.ensureActive() }
        }

        private fun normalizeHost(value: String): String? {
            val candidate = value.trim()
            if (candidate.isEmpty() || candidate.any(Char::isWhitespace)) return null
            val withScheme = if (candidate.contains("://")) candidate else "https://$candidate"
            val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (uri.rawUserInfo != null) return null
            val authority = uri.rawAuthority ?: return null
            if (authority.isBlank() || authority.contains('@')) return null

            val host = when {
                authority.startsWith("[") -> {
                    val end = authority.indexOf(']')
                    if (end <= 1) return null
                    val suffix = authority.substring(end + 1)
                    if (suffix.isNotEmpty()) {
                        if (!suffix.startsWith(":")) return null
                        val port = suffix.drop(1).toIntOrNull() ?: return null
                        if (port !in 1..65535) return null
                    }
                    authority.substring(1, end).lowercase()
                }
                authority.count { it == ':' } > 1 -> return null
                authority.contains(':') -> {
                    val parts = authority.split(':', limit = 2)
                    if (parts[1].isEmpty()) return null
                    val port = parts[1].toIntOrNull() ?: return null
                    if (port !in 1..65535) return null
                    parts[0]
                }
                else -> authority
            }.trimEnd('.')
            if (host.isBlank() || host.contains('%')) return null
            if (host.contains(':')) return host
            return runCatching {
                IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES).lowercase()
            }.getOrNull()?.takeIf { it.isNotBlank() && it.length <= 253 }
        }
    }
}
