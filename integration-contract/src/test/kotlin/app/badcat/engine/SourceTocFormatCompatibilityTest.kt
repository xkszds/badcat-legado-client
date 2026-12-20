package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class SourceTocFormatCompatibilityTest {
    @Test
    fun formatJsRunsAfterFinalOrderingAndReceivesOneBasedIndexAndChapterProjection() = runBlocking {
        val source = BookSource(
            id = "format-fixture",
            name = "Format fixture",
            baseUrl = "https://reader.example/",
            ruleTocJson = """{
                "chapterList":"li.chapter",
                "chapterName":"a@text",
                "chapterUrl":"a@href",
                "formatJs":"chapter.title = index + ':' + title.toUpperCase()"
            }""",
        )
        val calls = mutableListOf<Pair<Int, BookChapter>>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("")

            override suspend fun formatTocChapter(
                source: BookSource,
                formatJs: String,
                chapter: BookChapter,
                index: Int,
            ): EngineResult<BookChapter> {
                calls += index to chapter
                return EngineResult.Success(chapter.copy(title = "$index:${chapter.title.uppercase()}"))
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = """<ul>
                            <li class="chapter"><a href="/1">first</a></li>
                            <li class="chapter"><a href="/2">second</a></li>
                        </ul>""",
                    ),
                )
        }

        val result = assertIs<EngineResult.Success<List<BookChapter>>>(
            SourceTocService(SourceHttpGateway(client), scriptRuntime = runtime)
                .load(source, "https://reader.example/book"),
        )

        assertEquals(listOf("1:FIRST", "2:SECOND"), result.value.map { it.title })
        assertEquals(listOf(1, 2), calls.map { it.first })
        assertEquals(listOf("first", "second"), calls.map { it.second.title })
        assertEquals(listOf(0, 1), result.value.map { it.index })
    }
}
