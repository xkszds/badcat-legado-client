package app.badcat.client

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceChapterHighlightRuleContractTest {
    @Test
    fun nativeRuleHighlightMenuLoadsEditsDisablesAndDeletesThroughRoomOwner() {
        val source = File("app/src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = source.substringAfter("onHighlightRuleClick = { ruleId ->")
            .substringBefore("addOnLayoutChangeListener")
        assertTrue(callback.contains("showNativeHighlightRuleActions(ruleId)"))

        val actions = source.substringAfter("private fun showNativeHighlightRuleActions(")
            .substringBefore("private fun deleteNativeSelectionHighlight(")
        assertTrue(actions.contains("appDb.highlightRuleDao.findById(ruleId)"))
        assertTrue(actions.contains("editNativeHighlightRule(rule)"))
        assertTrue(actions.contains("setNativeHighlightRuleEnabled(rule.id, !rule.isEnabled)"))
        assertTrue(actions.contains("confirmDeleteNativeHighlightRule(rule)"))
        assertTrue(actions.contains("appDb.highlightRuleDao.update(updated)"))
        assertTrue(actions.contains("appDb.highlightRuleDao.delete(rule)"))
        assertTrue(actions.contains("refreshHighlightMarkup()"))
        assertTrue(actions.contains("if (!updated.isValid())"))
        assertTrue(actions.contains("ReaderHighlightRuleStyleDialog.show(this@SourceBookActivity, editedStyle)"))
        assertTrue(actions.contains("rule.styleObj()"))
        assertTrue(actions.contains("it.applyStyle(editedStyle)"))
        val styleEditor = File("app/src/main/java/app/badcat/client/ReaderHighlightRuleStyleDialog.kt").readText()
        listOf("fillShape", "textColor", "bold", "italic", "underline", "strike", "box", "emphasis", "shadow", "fontPath", "fontSize", "letterSpacing", "horizontalPadding", "pillPaddingScale", "reserveTextSpace")
            .forEach { field -> assertTrue("Missing style field: $field", styleEditor.contains(field)) }
    }
}


class SourceChapterHighlightRuleManagementContractTest {
    @org.junit.Test
    fun globalRuleManagerUsesTheSingleRoomOwnerAndReturnsToCanvasRefreshPath() {
        val manager = File("app/src/main/java/app/badcat/client/ReaderHighlightRuleManagementActivity.kt").readText()
        val manifest = File("app/src/main/AndroidManifest.xml").readText()
        val activity = File("app/src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        listOf(
            "appDb.highlightRuleDao.all",
            "appDb.highlightRuleDao.insert(candidate.copy(order = nextOrder))",
            "appDb.highlightRuleDao.update(latest.copy(",
            "appDb.highlightRuleDao.delete(*latest.toTypedArray())",
            "appDb.highlightRuleDao.move(",
            "appDb.highlightRuleDao.moveGroup(",
            "appDb.highlightRuleDao.importRules(parsed)",
            "HighlightRuleFile(HighlightRuleFile.TYPE, rules)",
            "ReaderHighlightRuleStyleDialog.show",
            "UUID.randomUUID().toString()",
            "appDb.highlightRuleDao.maxOrder",
            "candidate.timeoutMillisecond <= 0L",
            "latest.copy(",
            "override fun onResume()",
            "REQUEST_IMPORT",
            "REQUEST_EXPORT",
        ).forEach { assertTrue("Missing manager operation: $it", manager.contains(it)) }
        assertTrue(manager.contains("search.addTextChangedListener"))
        assertTrue(manager.contains("activeGroup"))
        assertTrue(manager.contains("selectedRules()"))
        assertTrue(manager.contains("moveSelectedToGroup()"))
        assertTrue(manager.contains("name = latest.name.ifBlank { latest.pattern } + \"（副本）\""))
        assertTrue(manager.contains("order = nextOrder"))
        assertFalse(manager.contains("ClipData.newPlainText"))
        assertTrue(manager.contains("timeoutMillisecond = parsedTimeout ?: 0L"))
        assertTrue(manager.contains("readBoundedHighlightRuleFile(it, MAX_RULE_FILE_BYTES)"))
        assertTrue(manager.contains("encodeBoundedHighlightRuleFile(HighlightRuleFile(HighlightRuleFile.TYPE, rules), MAX_RULE_FILE_BYTES)"))
        val activityResults = manager.substringAfter("override fun onActivityResult(")
        assertTrue(Regex("if \\(isFinishing \\|\\| isDestroyed\\) return@post").findAll(activityResults).count() == 2)
        assertTrue(manifest.contains("ReaderHighlightRuleManagementActivity"))
        assertTrue(activity.contains("\"高亮管理\", \"自动高亮规则\""))
        assertTrue(activity.contains("ReaderHighlightRuleManagementActivity::class.java"))
        val resume = activity.substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertTrue(resume.contains("refreshHighlightMarkup()"))
    }
}
