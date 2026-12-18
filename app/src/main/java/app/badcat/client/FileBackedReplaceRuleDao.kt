package app.badcat.client

import android.content.Context
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoReplaceRuleRecord
import app.badcat.engine.LegadoReplaceRuleScope
import app.badcat.engine.LegadoReplaceRuleSelector
import io.legado.app.data.entities.ReplaceRule
import kotlinx.coroutines.runBlocking

/**
 * Synchronous DAO-shaped adapter for the pinned BookChapter/ContentProcessor contract.
 *
 * The existing app owns replacement rules in FileReplaceRuleCatalog (AtomicFile JSON),
 * not in a second Room table. This adapter keeps that single durable owner while
 * exposing the exact enabled title/content query and enable-update operations needed
 * by the upstream runtime.
 */
class FileBackedReplaceRuleDao(context: Context) {
    private val catalog = FileReplaceRuleCatalog(context.applicationContext)

    fun findEnabledByTitleScope(bookName: String, bookOrigin: String): List<ReplaceRule> =
        select { scopes -> LegadoReplaceRuleSelector.forTitle(scopes, bookName, bookOrigin) }

    fun findEnabledByContentScope(bookName: String, bookOrigin: String): List<ReplaceRule> =
        select { scopes -> LegadoReplaceRuleSelector.forContent(scopes, bookName, bookOrigin) }

    fun findEnabledBySourceScope(): List<ReplaceRule> =
        select { scopes -> LegadoReplaceRuleSelector.forSource(scopes) }

    /** Mirrors Room UPDATE: a missing ID is a no-op, not an error. */
    fun enable(ruleId: Long, enabled: Boolean) {
        when (val result = runBlocking { catalog.setEnabled(ruleId, enabled) }) {
            is EngineResult.Success -> Unit
            is EngineResult.Failure -> {
                if (result.code != app.badcat.engine.EngineErrorCode.NOT_FOUND) {
                    throw IllegalStateException(result.message, result.cause)
                }
            }
        }
    }

    private fun select(
        selector: (List<LegadoReplaceRuleScope>) -> List<LegadoReplaceRuleScope>,
    ): List<ReplaceRule> {
        val records = when (val result = runBlocking { catalog.all() }) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IllegalStateException(result.message, result.cause)
        }
        val byId = records.associateBy { it.scopeRule.id }
        return selector(records.map(LegadoReplaceRuleRecord::scopeRule))
            .mapNotNull { byId[it.id] }
            .map(LegadoReplaceRuleRecord::toReplaceRule)
    }

    private fun LegadoReplaceRuleRecord.toReplaceRule() = ReplaceRule(
        id = scopeRule.id,
        name = name,
        group = group,
        pattern = pattern,
        replacement = replacement,
        scope = scopeRule.scope,
        scopeTitle = scopeRule.scopeTitle,
        scopeSource = scopeRule.scopeSource,
        scopeContent = scopeRule.scopeContent,
        excludeScope = scopeRule.excludeScope,
        isEnabled = scopeRule.enabled,
        isRegex = isRegex,
        timeoutMillisecond = timeoutMillisecond,
        order = scopeRule.order,
    )
}
