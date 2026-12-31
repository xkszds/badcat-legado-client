package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReplaceRuleEditorActivityContractTest {
    @Test
    fun editorExposesUpstreamFieldsPreviewAndDurableCatalogSavePath() {
        val editor = File("src/main/java/app/badcat/client/ReplaceRuleEditorActivity.kt").readText()
        listOf(
            "nameInput", "groupInput", "patternInput", "replacementInput",
            "regexCheck", "titleCheck", "sourceCheck", "contentCheck",
            "scopeInput", "excludeScopeInput", "timeoutInput",
            "previewInput", "previewOutput", "ReplaceRulePreview.apply(rule, sample)",
            "LegadoReplaceRuleCodec.withEditorFields", "LegadoReplaceRuleCodec.createEditorRule",
            "catalog.upsert(record)", "copyRuleJson()", "pasteRuleJson()",
        ).forEach { assertTrue(editor.contains(it)) }
    }


    @Test
    fun editorProvidesExpandedTextEditingAndBoundsPreviewInput() {
        val editor = File("src/main/java/app/badcat/client/ReplaceRuleEditorActivity.kt").readText()
        assertTrue(editor.contains("全屏编辑匹配内容"))
        assertTrue(editor.contains("expandedEditorButton(\"全屏编辑匹配内容\", patternInput, useJavaScriptEditor = true)"))
        assertTrue(editor.contains("全屏编辑替换内容"))
        assertTrue(editor.contains("全屏编辑预览样例"))
        assertTrue(editor.contains("WindowManager.LayoutParams.MATCH_PARENT"))
        assertTrue(editor.contains("ReplaceRulePreview.normalizeSample(raw)"))
        assertTrue(editor.contains("预览样例最多"))
        assertTrue(editor.contains("ReplaceRulePreview.normalizeSample(\n                previewPrefs"))
    }

    @Test
    fun replacementScriptEditorUsesSoraTextMateAndReleasesItsLifecycle() {
        val editor = File("src/main/java/app/badcat/client/ReplaceRuleEditorActivity.kt").readText()
        assertTrue(editor.contains("RuntimeObjectCompletionLanguage(TextMateLanguage.create(\"source.js\", true))"))
        assertTrue(editor.contains("GrammarRegistry.getInstance().loadGrammars"))
        assertTrue(editor.contains("nativeEditor?.release()"))
        assertTrue(editor.contains("ReplaceRuleEditorSafety.requiresFallback(initialText)"))
        assertTrue(editor.contains("fallbackEditor"))
        assertTrue(editor.contains("blockNetworkLoads = true"))
        assertTrue(editor.contains("allowFileAccess = false"))
        assertTrue(editor.contains("allowContentAccess = false"))
        assertTrue(editor.contains("default-src 'none'"))
        assertTrue(editor.contains("@Keep inner class SafeEditorBridge"))
        assertTrue(editor.contains("removeJavascriptInterface(\"SafeEditor\")"))
        assertTrue(editor.contains("SafeEditor.update(editor.value)"))
    }

    @Test
    fun soraRuleEditorProvidesSearchReplaceSelectionAndUndoActions() {
        val editor = File("src/main/java/app/badcat/client/ReplaceRuleEditorActivity.kt").readText()
        listOf(
            "nativeEditor?.let(::createSearchPanel)",
            "SearchOptions.TYPE_REGULAR_EXPRESSION",
            "RegexBackrefGrammar.DEFAULT",
            "searcher.gotoPrevious()",
            "searcher.gotoNext()",
            "searcher.replaceCurrentMatch",
            "searcher.replaceAll",
            "editor.selectAll()",
            "editor.undo()",
            "editor.redo()",
            "nativeEditor?.searcher?.stopSearch()",
        ).forEach { assertTrue(editor.contains(it)) }
        assertTrue(editor.contains("catch (_: PatternSyntaxException)"))
        assertTrue(editor.contains("safe textarea"))
    }

    @Test
    fun selectionMenuAndRuleListBothOpenTheSameEditor() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(source.contains("ReplaceRuleEditorActivity.startIntent("))
        assertTrue(source.contains("REQUEST_REPLACE_RULE_EDITOR"))
        assertTrue(source.contains("processor.upReplaceRules()"))
        assertTrue(source.contains("loadChapterAt(activeIndex, forceReload = true)"))
        val list = File("src/main/java/app/badcat/client/ReplaceRuleActivity.kt").readText()
        assertTrue(list.contains("编辑"))
        assertTrue(list.contains("ReplaceRuleEditorActivity.startIntent(this@ReplaceRuleActivity, rule.scopeRule.id)"))
        assertTrue(list.contains("REQUEST_EDIT_RULE"))
    }
}

class SourceChapterActivityReplaceRuleEditorContractTest {
    @Test
    fun selectionCreatedRulesReturnThroughEditorAndRefreshTheActiveChapter() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val create = source.substringAfter("private fun showSelectionReplaceRuleDialog(")
            .substringBefore("private fun ")
        assertTrue(create.contains("ReplaceRuleEditorActivity.startIntent("))
        assertTrue(create.contains("pattern = selectedText"))
        assertTrue(create.contains("scope = bookName"))
        assertTrue(source.contains("pendingReplaceRuleTargetUrl = currentChapterUrl"))
        val result = source.substringAfter("override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?)")
            .substringBefore("override fun onResume()")
        assertTrue(result.contains("currentChapterUrl != activeUrl"))
        assertTrue(result.contains("currentIndex != activeIndex"))
        assertTrue(result.contains("processor.upReplaceRules()"))
        assertTrue(result.contains("loadChapterAt(activeIndex, forceReload = true)"))
    }
}

class FileReplaceRuleCatalogUpsertContractTest {
    @Test
    fun editorUpsertUsesTheSameAtomicCatalogAndStableIdCodec() {
        val source = File("src/main/java/app/badcat/client/FileReplaceRuleCatalog.kt").readText()
        assertTrue(source.contains("suspend fun upsert(rule: LegadoReplaceRuleRecord)"))
        assertTrue(source.contains("replaceRuleCatalogMutex"))
        assertTrue(source.contains("LegadoReplaceRuleCodec.withId(rule, id)"))
        assertTrue(source.contains("writeRules(rules)"))
    }
}
