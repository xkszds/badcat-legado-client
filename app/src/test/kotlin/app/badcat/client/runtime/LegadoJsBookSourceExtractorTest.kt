package app.badcat.client.runtime

import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoJsBookSourceExtractorTest {
    private val extractor = LegadoJsBookSourceExtractor()

    @Test
    fun extractsConfigAndRetainsOriginalScriptAsMainJs() = runBlocking {
        val script = """
            var config = {
              bookSourceUrl: 'https://js.example',
              bookSourceName: 'JS fixture',
              bookSourceGroup: 'test',
              ruleSearch: { bookList: 'div.book' }
            };
            function search() { return []; }
            function getChapters() { return []; }
            function getContent() { return ''; }
        """.trimIndent()

        val source = extractor.extract(script)

        assertEquals("https://js.example", source.sourceId)
        assertEquals("JS fixture", source.name)
        assertEquals(script, source.mainJs)
        assertTrue(source.rawJson.contains("JS fixture"))
        assertEquals(null, source.ruleSearchJson)
    }

    @Test
    fun installsPinnedCryptoJsAndSecureRandomBeforeTopLevelConfigEvaluation() = runBlocking {
        val cryptoJs = requireNotNull(javaClass.classLoader?.getResourceAsStream("scripts/cryptojs.min.js"))
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val cryptoExtractor = LegadoJsBookSourceExtractor(cryptoJsScript = cryptoJs)
        val source = cryptoExtractor.extract(
            """
                var digest = CryptoJS.MD5('book-source').toString();
                var randomHex = CryptoJS.lib.WordArray.random(8).toString();
                var config = {
                  bookSourceUrl: 'https://crypto-js.example',
                  bookSourceName: digest,
                  bookSourceGroup: randomHex
                };
                function search() {}
                function getChapters() {}
                function getContent() {}
            """.trimIndent(),
        )

        assertTrue(source.name.matches(Regex("[0-9a-f]{32}")))
        assertTrue(source.group.orEmpty().matches(Regex("[0-9a-f]{16}")))
    }

    @Test
    fun supportsLegacySourceConfigFallback() = runBlocking {
        val source = extractor.extract(
            """
                var config;
                var source = { bookSourceUrl: 'https://legacy-js.example', bookSourceName: 'Legacy JS' };
                function search() {}
                function getChapters() {}
                function getContent() {}
            """.trimIndent(),
        )

        assertEquals("https://legacy-js.example", source.sourceId)
        assertEquals("Legacy JS", source.name)
    }

    @Test
    fun usesFileSourceSpecificRequiredFunctionSet() = runBlocking {
        val source = extractor.extract(
            """
                var config = {
                  bookSourceUrl: 'https://file-js.example',
                  bookSourceName: 'File JS',
                  bookSourceType: 3
                };
                function search() {}
                function getBookInfo() {}
            """.trimIndent(),
        )

        assertEquals(3, source.sourceType)
    }

    @Test
    fun supportsLoginUiV2FunctionPairAndRejectsMissingLoginAction() = runBlocking {
        val source = extractor.extract(
            """
                var config = { bookSourceUrl: 'https://login-v2.example', bookSourceName: 'Login V2' };
                function search() {}
                function getChapters() {}
                function getContent() {}
                function loginUi() { return {}; }
                function loginAction() { return {}; }
            """.trimIndent(),
        )
        assertEquals("""{"version":2}""", source.loginUi)

        val error = runCatching {
            extractor.extract(
                """
                    var config = { bookSourceUrl: 'https://login-missing.example', bookSourceName: 'Missing Login Action' };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                    function loginUi() { return {}; }
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("loginAction"))
    }

    @Test
    fun normalizesLoginUiDataAndRequiresLegacyLoginFunction() = runBlocking {
        val source = extractor.extract(
            """
                var config = {
                  bookSourceUrl: 'https://login-data.example',
                  bookSourceName: 'Login data',
                  loginUi: [{ name: 'username', type: 'text' }]
                };
                function search() {}
                function getChapters() {}
                function getContent() {}
                function login() {}
            """.trimIndent(),
        )
        assertTrue(source.loginUi.orEmpty().contains("username"))

        val error = runCatching {
            extractor.extract(
                """
                    var config = {
                      bookSourceUrl: 'https://login-no-function.example',
                      bookSourceName: 'No login function',
                      loginUi: [{ name: 'username', type: 'text' }]
                    };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("login function"))
    }

    @Test
    fun validatesExploreUrlArrayTitlesAndFunctionPairing() = runBlocking {
        val source = extractor.extract(
            """
                var config = {
                  bookSourceUrl: 'https://explore-array.example',
                  bookSourceName: 'Explore array',
                  exploreUrl: [{ title: 'Latest', url: '/latest' }]
                };
                function search() {}
                function getChapters() {}
                function getContent() {}
                function explore() {}
            """.trimIndent(),
        )
        assertTrue(source.exploreUrl.orEmpty().contains("Latest"))

        val error = runCatching {
            extractor.extract(
                """
                    var config = {
                      bookSourceUrl: 'https://explore-missing.example',
                      bookSourceName: 'Explore missing',
                      exploreUrl: [{ url: '/latest' }]
                    };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                    function explore() {}
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("title"))
    }

    @Test
    fun validatesBatchContentPairAndClampsMaxBatchSizeToPinnedLimit() = runBlocking {
        val source = extractor.extract(
            """
                var config = {
                  bookSourceUrl: 'https://batch.example',
                  bookSourceName: 'Batch',
                  maxBatchSize: 999
                };
                function search() {}
                function getChapters() {}
                function getContent() {}
                function getContentBatch() {}
            """.trimIndent(),
        )
        assertTrue(source.ruleContentJson.orEmpty().contains("\"maxBatchSize\":50"))

        val missingBatchFunction = runCatching {
            extractor.extract(
                """
                    var config = {
                      bookSourceUrl: 'https://batch-missing.example',
                      bookSourceName: 'Batch missing',
                      maxBatchSize: 5
                    };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(missingBatchFunction is IllegalArgumentException)
        assertTrue(missingBatchFunction?.message.orEmpty().contains("getContentBatch"))

        val missingBatchSize = runCatching {
            extractor.extract(
                """
                    var config = { bookSourceUrl: 'https://batch-size-missing.example', bookSourceName: 'Batch size missing' };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                    function getContentBatch() {}
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(missingBatchSize is IllegalArgumentException)
        assertTrue(missingBatchSize?.message.orEmpty().contains("maxBatchSize"))
    }

    @Test
    fun validatesReviewFunctionPairsAndRepliesDependency() = runBlocking {
        val valid = extractor.extract(
            """
                var config = { bookSourceUrl: 'https://review.example', bookSourceName: 'Review' };
                function search() {}
                function getChapters() {}
                function getContent() {}
                function getReviewSummary() {}
                function getReviewDetail() {}
                function getReviewReplies() {}
            """.trimIndent(),
        )
        assertEquals("https://review.example", valid.sourceId)

        val error = runCatching {
            extractor.extract(
                """
                    var config = { bookSourceUrl: 'https://review-invalid.example', bookSourceName: 'Review invalid' };
                    function search() {}
                    function getChapters() {}
                    function getContent() {}
                    function getReviewSummary() {}
                """.trimIndent(),
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("declared together"))
    }

    @Test
    fun rejectsMissingRequiredFunctionsAndMalformedScripts() = runBlocking {
        try {
            extractor.extract(
                """
                    var config = { bookSourceUrl: 'https://missing.example', bookSourceName: 'Missing' };
                    function search() {}
                    function getChapters() {}
                """.trimIndent(),
            )
            throw AssertionError("missing getContent must be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("getContent"))
        }

        var malformedRejected = false
        try {
            extractor.extract("var config = ;")
        } catch (expected: Exception) {
            malformedRejected = true
        }
        assertTrue(malformedRejected)
    }

    @Test
    fun enforcesScriptExecutionTimeout() = runBlocking {
        val timedExtractor = LegadoJsBookSourceExtractor(timeoutMillis = 150)
        val error = runCatching { timedExtractor.extract("while (true) {}") }.exceptionOrNull()
        assertTrue(error is CancellationException || error?.cause is CancellationException)
    }

    @Test
    fun topLevelScriptCannotUseJavaPackageReflection() = runBlocking {
        val source = extractor.extract(
            """
                var javaBridgeAvailable = false;
                try { Packages.java.lang.System.getProperty('os.name'); javaBridgeAvailable = true; } catch (e) {}
                var config = {
                  bookSourceUrl: 'https://sandbox.example',
                  bookSourceName: 'Sandbox',
                  javaBridgeAvailable: javaBridgeAvailable
                };
                function search() {}
                function getChapters() {}
                function getContent() {}
            """.trimIndent(),
        )

        val json = JsonParser.parseString(source.rawJson).asJsonObject
        assertFalse(json.get("javaBridgeAvailable").asBoolean)
    }
}