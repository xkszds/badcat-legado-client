package app.badcat.client.runtime

import app.badcat.client.BadcatReadingEngineRegistry
import io.legado.app.data.entities.AutoTaskRule
import io.legado.app.data.entities.BookSource

/**
 * Builds and evaluates the exact pinned BaseSource context used by AutoTask.
 *
 * This is the executable seam for the later Runner migration. It deliberately
 * resolves the factory-installed Rhino runtime instead of creating a second
 * runtime, CookieStore, cache backend, or source-script host.
 */
internal object AutoTaskScriptExecutor {

    fun buildSource(task: AutoTaskRule): BookSource {
        return BookSource(
            bookSourceUrl = "auto_task:" + task.id,
            bookSourceName = task.name,
        ).apply {
            loginUrl = task.loginUrl
            loginUi = task.loginUi
            loginCheckJs = task.loginCheckJs
            header = task.header
            jsLib = task.jsLib
            concurrentRate = task.concurrentRate
            enabledCookieJar = task.enabledCookieJar
        }
    }

    internal fun normalizeScript(script: String): String {
        val trimmed = script.trim()
        return when {
            trimmed.startsWith("@js:", ignoreCase = true) -> trimmed.substring(4).trim()
            trimmed.startsWith("<js>", ignoreCase = true) &&
                trimmed.endsWith("</js>", ignoreCase = true) ->
                trimmed.substring(4, trimmed.length - 5).trim()
            else -> trimmed
        }
    }

    suspend fun execute(task: AutoTaskRule): Any? {
        val script = normalizeScript(task.script)
        require(script.isNotBlank()) { "Task script is empty" }
        val runtime = BadcatReadingEngineRegistry.taskScriptRuntime()
            ?: error("The factory-installed Rhino task runtime is not available")
        return runtime.evaluateBaseSourceScript(buildSource(task), script)
    }
}