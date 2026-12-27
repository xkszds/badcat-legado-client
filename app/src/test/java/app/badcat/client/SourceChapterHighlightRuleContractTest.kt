package app.badcat.client

import java.io.File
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
