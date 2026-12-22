package app.badcat.client

import io.legado.app.service.buildHttpTtsCacheFileName
import io.legado.app.service.generateSilentWavBytes
import io.legado.app.service.HttpTtsFailureAction
import io.legado.app.service.HttpTtsFailurePolicy
import io.legado.app.service.MAX_HTTP_TTS_CONSECUTIVE_ERRORS
import io.legado.app.service.hasHttpTtsQueueCapacity
import io.legado.app.service.httpTtsPrefetchEndIndex
import io.legado.app.service.normalizeHttpTtsPauseDuration
import io.legado.app.service.shouldInsertHttpTtsPause
import io.legado.app.service.shouldInsertParagraphPause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class HttpTtsSpeechEngineTest {
    @Test
    fun pauseAndQueueHelpersMatchPinnedBounds() {
        assertEquals(0, normalizeHttpTtsPauseDuration(-1))
        assertEquals(10_000, normalizeHttpTtsPauseDuration(20_000))
        assertTrue(shouldInsertHttpTtsPause(0, 1, 1))
        assertFalse(shouldInsertHttpTtsPause(1, 1, 100))
        assertTrue(shouldInsertParagraphPause("a", "b", 100))
        assertFalse(shouldInsertParagraphPause("a", "a", 100))
        assertTrue(hasHttpTtsQueueCapacity(0, 12))
        assertFalse(hasHttpTtsQueueCapacity(1, 12))
        assertFalse(hasHttpTtsQueueCapacity(0, 13))
        assertEquals(12, httpTtsPrefetchEndIndex(100, 1))
        assertEquals(5, httpTtsPrefetchEndIndex(5, 1))
        assertEquals(12, httpTtsPrefetchEndIndex(12, 12))
        assertEquals(0, httpTtsPrefetchEndIndex(12, -1))
    }

    @Test
    fun failurePolicyRetriesNetworkErrorsAndFallsBackForOtherErrorsUntilLimit() {
        val networkPolicy = HttpTtsFailurePolicy()
        repeat(MAX_HTTP_TTS_CONSECUTIVE_ERRORS) {
            assertEquals(HttpTtsFailureAction.RETRY, networkPolicy.onFailure(isNetworkFailure = true))
        }
        assertEquals(HttpTtsFailureAction.THROW, networkPolicy.onFailure(isNetworkFailure = true))

        val providerPolicy = HttpTtsFailurePolicy()
        repeat(MAX_HTTP_TTS_CONSECUTIVE_ERRORS) {
            assertEquals(HttpTtsFailureAction.SILENT_FALLBACK, providerPolicy.onFailure(isNetworkFailure = false))
        }
        assertEquals(HttpTtsFailureAction.THROW, providerPolicy.onFailure(isNetworkFailure = false))

        providerPolicy.onSuccess()
        assertEquals(0, providerPolicy.errorCount())
        assertEquals(HttpTtsFailureAction.SILENT_FALLBACK, providerPolicy.onFailure(isNetworkFailure = false))
    }

    @Test
    fun cacheIdentityIncludesUrlRateVariableLoginAndSpeechText() {
        val baseline = buildHttpTtsCacheFileName("chapter", "https://tts.test", 10, "v1", "{}", "hello")
        assertEquals(baseline, buildHttpTtsCacheFileName("chapter", "https://tts.test", 10, "v1", "{}", "hello"))
        assertNotEquals(baseline, buildHttpTtsCacheFileName("chapter", "https://tts.test", 11, "v1", "{}", "hello"))
        assertNotEquals(baseline, buildHttpTtsCacheFileName("chapter", "https://tts.test", 10, "v2", "{}", "hello"))
        assertNotEquals(baseline, buildHttpTtsCacheFileName("chapter", "https://tts.test", 10, "v1", "{\"token\":1}", "hello"))
        assertNotEquals(baseline, buildHttpTtsCacheFileName("chapter", "https://tts.test", 10, "v1", "{}", "hello!"))
    }

    @Test
    fun silentWavHasConsistentPcmHeaderAndDuration() {
        val bytes = generateSilentWavBytes(100)
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        assertEquals(24_000 * 2 / 10, bytes.size - 44)
        assertEquals(bytes.size - 8, header.getInt(4))
        assertEquals(bytes.size - 44, header.getInt(40))
    }

    @Test
    fun providerUsesAnalyzeUrlAndAtomicCacheOwners() {
        val source = projectFile("src/main/java/io/legado/app/service/HttpTtsSpeechEngine.kt").readText()
        assertTrue(source.contains("AnalyzeUrl("))
        assertTrue(source.contains("speakText = speechText"))
        assertTrue(source.contains("speakSpeed = speechRate"))
        assertTrue(source.contains("source = httpTts"))
        assertTrue(source.contains("coroutineContext = context"))
        assertTrue(source.contains("checkedAudioStream("))
        assertTrue(source.contains("downloadCancellable("))
        assertTrue(source.contains("cancel = stream::close"))
        assertTrue(source.contains("suspend fun openAudioStream("))
        assertTrue(source.contains("prefetch: Boolean = false"))
        assertTrue(source.contains("if (prefetch) throw error"))
        assertTrue(source.contains("failurePolicy.onSuccess()"))
        assertTrue(source.contains("HttpTtsFailureAction.RETRY"))
        assertTrue(source.contains("HttpTtsFailureAction.SILENT_FALLBACK"))
        assertTrue(source.contains("appCtx.resources.openRawResource(R.raw.silent_sound)"))
        assertTrue(source.contains("error is ScriptException || error is WrappedException"))
        assertTrue(source.contains("ownedResponse.close()"))
        assertTrue(source.contains("HttpTtsFileCache.write("))
        assertTrue(source.contains("httpTts.loginCheckJs"))
        assertTrue(source.contains("httpTts.getVariable()"))
        assertTrue(source.contains("httpTts.getLoginHeader()"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
