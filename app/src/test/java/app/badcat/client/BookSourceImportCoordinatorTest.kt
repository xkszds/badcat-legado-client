package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.client.runtime.LegadoJsBookSourceExtractor
import kotlinx.coroutines.runBlocking
import java.io.StringReader
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSourceImportCoordinatorTest {
    private val jsExtractor = LegadoJsBookSourceExtractor()

    @Test
    fun directTextAcceptsJsonObjectAndArray() = runBlocking {
        val coordinator = coordinator()

        val objectSources = coordinator.decodeText(
            """{"bookSourceUrl":"https://object.example","bookSourceName":"Object"}""",
            allowSourceUrls = true,
        )
        val arraySources = coordinator.decodeText(
            """[
                {"bookSourceUrl":"https://array-a.example","bookSourceName":"A"},
                {"bookSourceUrl":"https://array-b.example","bookSourceName":"B"}
            ]""",
            allowSourceUrls = false,
        )

        assertEquals(listOf("https://object.example"), objectSources.map { it.sourceId })
        assertEquals(listOf("https://array-a.example", "https://array-b.example"), arraySources.map { it.sourceId })
    }

    @Test
    fun directManifestFetchesSequentiallyAndAcceptsMixedJsonAndJsChildren() = runBlocking {
        val calls = mutableListOf<String>()
        val js = """
            var config = { bookSourceUrl: 'https://manifest-js.example', bookSourceName: 'JS child' };
            function search() {}
            function getChapters() {}
            function getContent() {}
        """.trimIndent()
        val coordinator = coordinator(
            fetch = { url ->
                calls += url
                when (url) {
                    "https://manifest.example/one" -> EngineResult.Success(
                        """{"bookSourceUrl":"https://manifest-json.example","bookSourceName":"JSON child"}"""
                    )
                    "https://manifest.example/two" -> EngineResult.Success(js)
                    else -> EngineResult.Failure(EngineErrorCode.NETWORK, "missing fixture")
                }
            },
        )

        val imported = coordinator.decodeText(
            """{"sourceUrls":["https://manifest.example/one","https://manifest.example/two"]}""",
            allowSourceUrls = true,
        )

        assertEquals(
            listOf("https://manifest.example/one", "https://manifest.example/two"),
            calls,
        )
        assertEquals(
            listOf("https://manifest-json.example", "https://manifest-js.example"),
            imported.map { it.sourceId },
        )
    }

    @Test
    fun networkAndLocalDocumentContextsRejectTopLevelSourceUrlsManifest() = runBlocking {
        val coordinator = coordinator()
        val error = runCatching {
            coordinator.decodeText(
                """{"sourceUrls":["https://must-not-fetch.example/list.json"]}""",
                allowSourceUrls = false,
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("sourceUrls"))
    }

    @Test
    fun manifestChildCannotIntroduceNestedManifest() = runBlocking {
        var fetchCount = 0
        val coordinator = coordinator(
            fetch = {
                fetchCount++
                EngineResult.Success("""{"sourceUrls":["https://nested.example/third.json"]}""")
            },
        )

        val error = runCatching {
            coordinator.decodeText(
                """{"sourceUrls":["https://first.example/list.json"]}""",
                allowSourceUrls = true,
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(1, fetchCount)
    }

    @Test
    fun failedManifestChildAbortsBeforeReturningPartialSources() = runBlocking {
        val calls = mutableListOf<String>()
        val coordinator = coordinator(
            fetch = { url ->
                calls += url
                if (url.endsWith("/good")) {
                    EngineResult.Success("""{"bookSourceUrl":"https://good.example","bookSourceName":"Good"}""")
                } else {
                    EngineResult.Failure(EngineErrorCode.NETWORK, "connection timeout")
                }
            },
        )

        val error = runCatching {
            coordinator.decodeText(
                """{"sourceUrls":["https://list.example/good","https://list.example/fail"]}""",
                allowSourceUrls = true,
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(listOf("https://list.example/good", "https://list.example/fail"), calls)
    }

    @Test
    fun manifestUrlCountAndAggregateDownloadBytesAreBounded() = runBlocking {
        var calls = 0
        val tooMany = BookSourceImportCoordinator(
            fetchText = { calls++; EngineResult.Success("[]") },
            extractJs = { jsExtractor.extract(it) },
            maxManifestUrls = 1,
        )
        val countError = runCatching {
            tooMany.decodeText(
                """{"sourceUrls":["https://one.example","https://two.example"]}""",
                allowSourceUrls = true,
            )
        }.exceptionOrNull()
        assertTrue(countError is IllegalArgumentException)
        assertEquals(0, calls)

        val bounded = BookSourceImportCoordinator(
            fetchText = { EngineResult.Success(" ".repeat(90)) },
            extractJs = { jsExtractor.extract(it) },
            maxTotalBytes = 100,
        )
        val bytesError = runCatching {
            bounded.decodeText(
                """{"sourceUrls":["https://one.example"]}""",
                allowSourceUrls = true,
            )
        }.exceptionOrNull()
        assertTrue(bytesError is IllegalArgumentException)
        assertTrue(bytesError?.message.orEmpty().contains("累计下载"))
    }


    @Test
    fun oversizedManifestStopsParsingBeforeMaterializingAllUrlsOrFetchingChildren() = runBlocking {
        var fetchCount = 0
        val coordinator = BookSourceImportCoordinator(
            fetchText = { fetchCount++; EngineResult.Success("[]") },
            extractJs = { jsExtractor.extract(it) },
            maxManifestUrls = 1,
        )
        val manifest = """{"sourceUrls":[""" +
            (0 until 2_000).joinToString(",") { index -> "\"https://manifest-$index.example/source.json\"" } +
            "]}"
        var charactersRead = 0
        val trackingReader = object : java.io.FilterReader(StringReader(manifest)) {
            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                val count = super.read(buffer, offset, length)
                if (count > 0) charactersRead += count
                return count
            }
        }

        val error = runCatching {
            coordinator.decodeReaderEach(trackingReader, allowSourceUrls = true) { }
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("URL limit"))
        assertEquals(0, fetchCount)
        assertTrue(charactersRead < manifest.length)
    }
    @Test
    fun streamingDecodeEmitsEachSourceAndManifestChildrenWithoutBuildingAList() = runBlocking {
        val emitted = mutableListOf<String>()
        val calls = mutableListOf<String>()
        val coordinator = coordinator { url ->
            calls += url
            when (url) {
                "https://stream.example/one" -> EngineResult.Success(
                    """[
                        {"bookSourceUrl":"https://stream-a.example","bookSourceName":"A"},
                        {"bookSourceUrl":"https://stream-b.example","bookSourceName":"B"}
                    ]"""
                )
                "https://stream.example/two" -> EngineResult.Success(
                    """{"bookSourceUrl":"https://stream-c.example","bookSourceName":"C"}"""
                )
                else -> EngineResult.Failure(EngineErrorCode.NETWORK, "missing fixture")
            }
        }
        val count = coordinator.decodeTextEach(
            """{"sourceUrls":["https://stream.example/one","https://stream.example/two"]}""",
            allowSourceUrls = true,
        ) { source -> emitted += source.sourceId }
        assertEquals(3, count)
        assertEquals(listOf("https://stream-a.example", "https://stream-b.example", "https://stream-c.example"), emitted)
        assertEquals(listOf("https://stream.example/one", "https://stream.example/two"), calls)
    }

    @Test
    fun readerBasedImportStreamsManifestChildrenDirectlyToTheStagingCallback() = runBlocking {
        val calls = mutableListOf<String>()
        val emitted = mutableListOf<String>()
        val coordinator = BookSourceImportCoordinator(
            fetchText = { EngineResult.Failure(EngineErrorCode.NETWORK, "string fetch must not be used") },
            extractJs = { jsExtractor.extract(it) },
            fetchReader = { url, consume ->
                calls += url
                val child = when (url) {
                    "https://reader-manifest.example/one" ->
                        """[{"bookSourceUrl":"https://reader-a.example","bookSourceName":"A"},{"bookSourceUrl":"https://reader-b.example","bookSourceName":"B"}]"""
                    "https://reader-manifest.example/two" ->
                        """{"bookSourceUrl":"https://reader-c.example","bookSourceName":"C"}"""
                    else -> throw IllegalArgumentException("unexpected manifest URL")
                }
                consume(StringReader(child))
                EngineResult.Success(Unit)
            },
        )

        val count = coordinator.decodeReaderEach(
            StringReader(
                """{"sourceUrls":["https://reader-manifest.example/one","https://reader-manifest.example/two"]}"""
            ),
            allowSourceUrls = true,
        ) { emitted += it.sourceId }

        assertEquals(3, count)
        assertEquals(
            listOf("https://reader-a.example", "https://reader-b.example", "https://reader-c.example"),
            emitted,
        )
        assertEquals(
            listOf("https://reader-manifest.example/one", "https://reader-manifest.example/two"),
            calls,
        )
    }

    @Test
    fun readerBasedImportEnforcesOneAggregateByteBudgetAcrossManifestChildren() = runBlocking {
        val coordinator = BookSourceImportCoordinator(
            fetchText = { EngineResult.Failure(EngineErrorCode.NETWORK, "unexpected string fetch") },
            extractJs = { jsExtractor.extract(it) },
            maxTotalBytes = 100,
            fetchReader = { _, consume ->
                consume(StringReader(" ".repeat(90)))
                EngineResult.Success(Unit)
            },
        )
        val error = runCatching {
            coordinator.decodeReaderEach(
                StringReader("""{"sourceUrls":["https://reader-budget.example/list"]}"""),
                allowSourceUrls = true,
            ) { }
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("累计下载"))
    }


    @Test
    fun selectedFileUtf8ReaderUsesPinnedUpstreamReplacementDecoding() {
        val malformedUtf8 = byteArrayOf(0xC3.toByte(), 0x28)

        val decoded = upstreamCompatibleUtf8Reader(ByteArrayInputStream(malformedUtf8)).use {
            it.readText()
        }

        assertEquals("�(", decoded)
    }

    private fun coordinator(
        fetch: suspend (String) -> EngineResult<String> = {
            EngineResult.Failure(EngineErrorCode.NETWORK, "unexpected fetch")
        },
    ) = BookSourceImportCoordinator(
        fetchText = fetch,
        extractJs = { jsExtractor.extract(it) },
    )
}