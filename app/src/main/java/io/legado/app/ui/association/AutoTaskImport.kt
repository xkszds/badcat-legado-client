package io.legado.app.ui.association

import io.legado.app.data.entities.AutoTaskRule
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.CronSchedule
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject
import java.util.UUID

internal const val DEFAULT_AUTO_TASK_CRON = "*/30 * * * *"

internal fun parseAutoTaskImportJson(text: String): List<AutoTaskRule> {
    val json = text.trim()
    return when {
        json.isJsonObject() -> listOf(GSON.fromJsonObject<AutoTaskRule>(json).getOrThrow())
        json.isJsonArray() -> GSON.fromJsonArray<AutoTaskRule>(json).getOrThrow()
        else -> throw NoStackTraceException("不是自动任务配置")
    }
}

internal fun normalizeAutoTaskScript(script: String): String {
    val trimmed = script.trim()
    return when {
        trimmed.startsWith("@js:", true) -> trimmed.substring(4).trim()
        trimmed.startsWith("<js>", true) && trimmed.endsWith("</js>", true) ->
            trimmed.substring(4, trimmed.length - 5).trim()
        else -> trimmed
    }
}

internal fun validateImportedAutoTask(task: AutoTaskRule): AutoTaskRule {
    val normalized = task.copy(
        id = task.id.takeIf(String::isNotBlank) ?: UUID.randomUUID().toString(),
        name = task.name.trim(),
        cron = task.cron?.trim().orEmpty().ifBlank { DEFAULT_AUTO_TASK_CRON },
        script = task.script.trim(),
    )
    if (normalized.name.isBlank()) throw NoStackTraceException("自动任务名称不能为空")
    if (CronSchedule.parse(normalized.cron.orEmpty()) == null) {
        throw NoStackTraceException("自动任务 Cron 表达式无效")
    }
    if (normalizeAutoTaskScript(normalized.script).isBlank()) {
        throw NoStackTraceException("自动任务脚本不能为空")
    }
    return normalized
}

internal fun sameAutoTaskForImport(left: AutoTaskRule, right: AutoTaskRule): Boolean {
    fun AutoTaskRule.configuration() = copy(
        customOrder = 0,
        lastRunAt = 0L,
        lastResult = null,
        lastError = null,
        lastLog = null,
    )
    return left.configuration() == right.configuration()
}

internal data class AutoTaskImportComparison(
    val existingTasks: List<AutoTaskRule?>,
    val selectStatus: List<Boolean>,
)

internal fun compareAutoTaskImport(
    imported: List<AutoTaskRule>,
    loadExisting: (String) -> AutoTaskRule?,
): AutoTaskImportComparison {
    val existing = imported.map { loadExisting(it.id) }
    return AutoTaskImportComparison(
        existingTasks = existing,
        selectStatus = imported.mapIndexed { index, task ->
            existing[index] == null || !sameAutoTaskForImport(task, existing[index]!!)
        },
    )
}

internal fun prepareImportedAutoTasks(
    localTasks: List<AutoTaskRule>,
    importedTasks: List<AutoTaskRule>,
): List<AutoTaskRule> {
    val localById = localTasks.associateBy { it.id }
    val importedById = linkedMapOf<String, AutoTaskRule>()
    var nextOrder = (localTasks.maxOfOrNull { it.customOrder } ?: -1) + 1
    importedTasks.forEach { imported ->
        val local = localById[imported.id]
        val state = local ?: imported
        val order = local?.customOrder ?: importedById[imported.id]?.customOrder ?: nextOrder++
        importedById[imported.id] = imported.copy(
            customOrder = order,
            lastRunAt = state.lastRunAt,
            lastResult = state.lastResult,
            lastError = state.lastError,
            lastLog = state.lastLog,
        )
    }
    return importedById.values.toList()
}
