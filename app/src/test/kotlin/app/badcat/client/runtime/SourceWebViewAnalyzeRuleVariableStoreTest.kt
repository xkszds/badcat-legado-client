package app.badcat.client.runtime

import app.badcat.engine.LegadoPutRule
import app.badcat.engine.SourceAnalyzeRuleContext
import kotlin.test.Test
import kotlin.test.assertEquals

class SourceWebViewAnalyzeRuleVariableStoreTest {
    @Test
    fun readsChapterThenBookThenSourceAndWritesToNearestScope() {
        val sourceId = "webview-analyze-scope-test"
        InMemorySourceScriptKeyValueStore.clearSource(sourceId)
        val bookUrl = "https://reader.example/book/1"
        val chapterUrl = "https://reader.example/chapter/1"
        val context = SourceAnalyzeRuleContext(
            book = mapOf("name" to "Book"),
            chapter = mapOf("title" to "Chapter"),
            bookUrl = bookUrl,
            chapterUrl = chapterUrl,
        )
        val chapterKey = LegadoPutRule.variableStorageKey(bookUrl, chapterUrl, "marker")!!
        val bookKey = LegadoPutRule.variableStorageKey(bookUrl, null, "marker")!!
        InMemorySourceScriptKeyValueStore.put(sourceId, "analyzeRule:marker", "source-value")
        InMemorySourceScriptKeyValueStore.put(sourceId, bookKey, "book-value")
        InMemorySourceScriptKeyValueStore.put(sourceId, chapterKey, "chapter-value")
        val variables = SourceWebViewAnalyzeRuleVariableStore(
            sourceId,
            InMemorySourceScriptKeyValueStore,
            context,
        )

        assertEquals("Book", variables.get("bookName"))
        assertEquals("Chapter", variables.get("title"))
        assertEquals("chapter-value", variables.get("marker"))
        variables.put("marker", "updated-chapter")
        assertEquals("updated-chapter", InMemorySourceScriptKeyValueStore.get(sourceId, chapterKey))

        InMemorySourceScriptKeyValueStore.remove(sourceId, chapterKey)
        assertEquals("book-value", variables.get("marker"))
        InMemorySourceScriptKeyValueStore.remove(sourceId, bookKey)
        assertEquals("source-value", variables.get("marker"))
        InMemorySourceScriptKeyValueStore.clearSource(sourceId)
    }

    @Test
    fun requestLocalVariablesAreCopiedIntoTheWebViewAnalyzeRuleContext() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>body</p>",
            baseUrl = "https://reader.example/",
            initialLocalVariables = mapOf("local" to "request-value"),
            variableReader = { "persistent-value" },
        )
        assertEquals("request-value", context.getVariable("local"))
        assertEquals("persistent-value", context.getVariable("persistent"))
    }

    @Test
    fun writesBookScopeThenFallsBackToSourceScope() {
        val sourceId = "webview-analyze-book-scope-test"
        InMemorySourceScriptKeyValueStore.clearSource(sourceId)
        val bookUrl = "https://reader.example/book/2"
        val bookContext = SourceAnalyzeRuleContext(bookUrl = bookUrl)
        val bookVariables = SourceWebViewAnalyzeRuleVariableStore(
            sourceId,
            InMemorySourceScriptKeyValueStore,
            bookContext,
        )
        bookVariables.put("marker", "book-value")
        val bookKey = LegadoPutRule.variableStorageKey(bookUrl, null, "marker")!!
        assertEquals("book-value", InMemorySourceScriptKeyValueStore.get(sourceId, bookKey))
        assertEquals("book-value", bookVariables.get("marker"))

        val sourceVariables = SourceWebViewAnalyzeRuleVariableStore(
            sourceId,
            InMemorySourceScriptKeyValueStore,
            null,
        )
        sourceVariables.put("sourceOnly", "source-value")
        assertEquals("source-value", InMemorySourceScriptKeyValueStore.get(sourceId, "analyzeRule:sourceOnly"))
        assertEquals("source-value", sourceVariables.get("sourceOnly"))
        InMemorySourceScriptKeyValueStore.clearSource(sourceId)
    }

}
