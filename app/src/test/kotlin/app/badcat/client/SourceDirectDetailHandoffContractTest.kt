package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceDirectDetailHandoffContractTest {
    @Test
    fun directDetailSearchMetadataReachesTheDetailEngineWithoutRefetching() {
        val search = File("src/main/java/app/badcat/client/SourceSearchActivity.kt").readText()
        val detail = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val contract = File("../integration-contract/src/main/kotlin/app/badcat/engine/ReadingEngine.kt").readText()

        assertTrue(search.contains("EXTRA_BOOK_IS_DIRECT_DETAIL, item.isDirectDetail"))
        assertTrue(search.contains("EXTRA_INITIAL_TOC_RESPONSE_TOKEN, item.initialTocResponseToken"))
        assertTrue(search.contains("initialTocResponseToken = item.optString(\"initialTocResponseToken\").takeIf { it.isNotBlank() }"))
        assertTrue(search.contains(".put(\"initialTocResponseToken\", item.initialTocResponseToken.orEmpty())"))
        assertTrue(search.contains("EXTRA_BOOK_TOC_URL, item.tocUrl"))
        assertTrue(search.contains(".put(\"isDirectDetail\", item.isDirectDetail)"))
        assertTrue(detail.contains("candidateIsDirectDetail = intent.getBooleanExtra(EXTRA_BOOK_IS_DIRECT_DETAIL, false)"))
        assertTrue(detail.contains("engine.bookDetailFromSearchResult(searchCandidate)"))
        assertTrue(detail.contains("initialTocResponseToken = candidateInitialTocResponseToken"))
        assertTrue(contract.contains("suspend fun bookDetailFromSearchResult(candidate: BookCandidate)"))
        assertTrue(contract.contains("initialTocResponseToken: String? = null"))
    }
}
