package app.badcat.client

import android.content.Context
import android.util.AtomicFile
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoReplaceRuleCodec
import app.badcat.engine.LegadoReplaceRuleRecord
import app.badcat.engine.LegadoReplaceRuleCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private val replaceRuleCatalogMutex = Mutex()

/**
 * Durable app-private storage for imported Legado replacement rules.
 *
 * The catalog implements the engine's read contract; chapter loading applies
 * scoped rules through CatalogLegadoBookTextReplacement. The production reader
 * injects RhinoLegadoJsReplacementEvaluator for @js rules with a restricted,
 * per-rule Java helper surface and no Android Context/network/cookie access.
 */
class FileReplaceRuleCatalog(context: Context) : LegadoReplaceRuleCatalog {
    private val file = AtomicFile(
        File(context.applicationContext.filesDir, "legado-replace-rules.json")
    )
    private val mutex = replaceRuleCatalogMutex

    override suspend fun all(): EngineResult<List<LegadoReplaceRuleRecord>> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    EngineResult.Success(readRules())
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Unable to read the local replacement-rule catalog",
                        error,
                    )
                }
            }
        }

    /** Import one Legado rule object or an array; existing IDs are replaced in place. */
    suspend fun importJson(json: String): EngineResult<Int> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val imported = try {
                LegadoReplaceRuleCodec.decodeImport(json)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                return@withLock EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    error.message ?: "Invalid Legado replacement-rule JSON",
                    error,
                )
            }

            try {
                val merged = LinkedHashMap<Long, LegadoReplaceRuleRecord>()
                readRules().forEach { rule -> merged[rule.scopeRule.id] = rule }
                var generatedId = System.currentTimeMillis().coerceAtLeast(1L)
                fun nextGeneratedId(): Long {
                    while (generatedId == 0L || generatedId in merged) {
                        generatedId = if (generatedId == Long.MAX_VALUE) 1L else generatedId + 1L
                    }
                    val allocated = generatedId
                    generatedId = if (generatedId == Long.MAX_VALUE) 1L else generatedId + 1L
                    return allocated
                }
                imported.forEach { incoming ->
                    val rule = if (incoming.scopeRule.id == 0L) {
                        LegadoReplaceRuleCodec.withId(incoming, nextGeneratedId())
                    } else {
                        incoming
                    }
                    // Mirrors Room's INSERT OR REPLACE: later imported IDs win.
                    merged[rule.scopeRule.id] = rule
                }
                writeRules(merged.values.toList())
                EngineResult.Success(imported.size)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to save imported replacement rules",
                    error,
                )
            }
        }
    }

    /** Atomically insert or update one editor record and return its durable ID. */
    suspend fun upsert(rule: LegadoReplaceRuleRecord): EngineResult<Long> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val rules = readRules().toMutableList()
                val id = if (rule.scopeRule.id == 0L) {
                    var candidate = System.currentTimeMillis().coerceAtLeast(1L)
                    val existingIds = rules.mapTo(hashSetOf()) { it.scopeRule.id }
                    while (candidate == 0L || candidate in existingIds) {
                        candidate = if (candidate == Long.MAX_VALUE) 1L else candidate + 1L
                    }
                    candidate
                } else {
                    rule.scopeRule.id
                }
                val saved = if (id == rule.scopeRule.id) rule else LegadoReplaceRuleCodec.withId(rule, id)
                val index = rules.indexOfFirst { it.scopeRule.id == id }
                if (index >= 0) rules[index] = saved else rules.add(saved)
                writeRules(rules)
                EngineResult.Success(id)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to save the replacement rule",
                    error,
                )
            }
        }
    }

    override suspend fun setEnabled(ruleId: Long, enabled: Boolean): EngineResult<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val rules = readRules().toMutableList()
                    val index = rules.indexOfFirst { it.scopeRule.id == ruleId }
                    if (index < 0) {
                        return@withLock EngineResult.Failure(
                            EngineErrorCode.NOT_FOUND,
                            "Replacement rule '$ruleId' was not found",
                        )
                    }
                    rules[index] = LegadoReplaceRuleCodec.withEnabled(rules[index], enabled)
                    writeRules(rules)
                    EngineResult.Success(Unit)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Unable to update replacement-rule enabled state",
                        error,
                    )
                }
            }
        }

    /** Remove one local replacement rule without disturbing the remaining order. */
    suspend fun remove(ruleId: Long): EngineResult<Boolean> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val rules = readRules().toMutableList()
                val index = rules.indexOfFirst { it.scopeRule.id == ruleId }
                if (index < 0) return@withLock EngineResult.Success(false)
                rules.removeAt(index)
                writeRules(rules)
                EngineResult.Success(true)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to remove the local replacement rule",
                    error,
                )
            }
        }
    }

    suspend fun exportJson(): EngineResult<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                EngineResult.Success(LegadoReplaceRuleCodec.encode(readRules()))
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to export the local replacement-rule catalog",
                    error,
                )
            }
        }
    }

    private fun readRules(): List<LegadoReplaceRuleRecord> {
        val backupFile = File(file.baseFile.path + ".bak")
        if (!file.baseFile.exists() && !backupFile.exists()) return emptyList()
        return file.openRead().use { input ->
            // AtomicFile.openRead() restores a valid backup before this size check.
            require(file.baseFile.length() <= LegadoReplaceRuleCodec.MAX_IMPORT_BYTES) {
                "Local replacement-rule catalog exceeds the 5 MiB storage limit"
            }
            val json = input.bufferedReader(Charsets.UTF_8).use { reader -> reader.readText() }
            if (json.isBlank()) {
                emptyList()
            } else {
                LegadoReplaceRuleCodec.decode(json).also { rules ->
                    require(rules.map { it.scopeRule.id }.distinct().size == rules.size) {
                        "Local replacement-rule catalog contains duplicate IDs"
                    }
                }
            }
        }
    }

    private fun writeRules(rules: List<LegadoReplaceRuleRecord>) {
        val output = file.startWrite()
        try {
            val writer = output.writer(Charsets.UTF_8)
            writer.write(LegadoReplaceRuleCodec.encode(rules))
            writer.flush()
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }
}
