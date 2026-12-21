package io.legado.app.help.config

import android.content.Context.MODE_PRIVATE
import androidx.core.content.edit
import app.badcat.client.BadcatRuntimeBootstrap
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import splitties.init.appCtx

/**
 * Pinned source-scoped score preferences.
 *
 * Source ownership is resolved against the live Room-backed BookSource catalog;
 * if that catalog cannot be read, cleanup fails closed instead of deleting a
 * score key that may still belong to a retained source.
 */
object SourceConfig {
    private val sp by lazy { appCtx.getSharedPreferences("SourceConfig", MODE_PRIVATE) }
    private val catalog by lazy { BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog() }

    fun setBookScore(origin: String, name: String, author: String, score: Int) {
        sp.edit {
            val preScore = getBookScore(origin, name, author)
            val newScore = if (preScore != 0) score - preScore else score
            putInt(origin, getSourceScore(origin) + newScore)
            putInt("${origin}_${name}_${author}", score)
        }
    }

    fun getBookScore(origin: String, name: String, author: String): Int =
        sp.getInt("${origin}_${name}_${author}", 0)

    fun getSourceScore(origin: String): Int = sp.getInt(origin, 0)

    fun removeSource(origin: String) {
        removeSources(listOf(origin))
    }

    fun removeSources(origins: Collection<String>) {
        if (origins.isEmpty()) return
        val protectedOrigins = runBlocking(Dispatchers.IO) {
            when (val result = catalog.all()) {
                is EngineResult.Success -> result.value.map { it.id }
                is EngineResult.Failure -> throw IllegalStateException(
                    "Unable to inspect retained BookSource identities before SourceConfig cleanup",
                    result.cause,
                )
            }
        }
        val keysToRemove = sourceConfigKeysToRemove(sp.all.keys, origins, protectedOrigins)
        if (keysToRemove.isNotEmpty()) {
            sp.edit {
                keysToRemove.forEach { remove(it) }
            }
        }
    }
}

internal fun belongsToSource(
    key: String,
    origin: String,
    protectedOrigins: Collection<String>,
): Boolean = key in sourceConfigKeysToRemove(
    listOf(key),
    listOf(origin),
    protectedOrigins,
)

internal fun sourceConfigKeysToRemove(
    keys: Collection<String>,
    removedOrigins: Collection<String>,
    protectedOrigins: Collection<String>,
): Set<String> {
    if (removedOrigins.isEmpty()) return emptySet()
    val removed = removedOrigins.toHashSet()
    val knownOrigins = protectedOrigins.toHashSet().apply { addAll(removed) }
    return keys.filterTo(HashSet()) { key ->
        val owner = sourceOwner(key, knownOrigins)
        owner != null && owner in removed
    }
}

private fun sourceOwner(key: String, origins: Set<String>): String? {
    if (key in origins) return key
    var separator = key.lastIndexOf('_')
    while (separator >= 0) {
        key.substring(0, separator).takeIf { it in origins }?.let { return it }
        separator = key.lastIndexOf('_', separator - 1)
    }
    return null
}
