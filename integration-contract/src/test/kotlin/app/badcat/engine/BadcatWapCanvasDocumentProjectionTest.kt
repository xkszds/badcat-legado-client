package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BadcatWapCanvasDocumentProjectionTest {
    @Test
    fun escapesHtmlAndKeepsUtf16BoundaryMapAcrossSupplementaryCharacters() {
        val text = "A😀<&\nB"
        val document = assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(
            BadcatWapCanvasDocumentProjection.project(ChapterContent("Chapter", text)),
        ).value
        assertTrue(document.html.contains("A😀&lt;&amp;<br/>B"))
        assertEquals(text.length, document.sourceLengthUtf16)
        val mapped = (0..text.length).map { assertNotNull(document.htmlOffsetForSource(it)) }
        assertTrue(mapped.zipWithNext().all { (left, right) -> left <= right })
        assertEquals(document.html.length - "</div>".length, mapped.last())
    }

    @Test
    fun insertsImageAtItsUtf16OffsetAndMapsBoundaryToImageTag() {
        val text = "A😀B"
        val document = assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(
            BadcatWapCanvasDocumentProjection.project(
                ChapterContent(
                    title = "Chapter",
                    text = text,
                    imageAnchors = listOf(
                        ChapterImageAnchor("image-1", "https://img.example/p.png?a=1&b=2", "cover", 3),
                    ),
                ),
            ),
        ).value
        val imageStart = document.html.indexOf("<img")
        assertTrue(imageStart >= 0 && imageStart < document.html.indexOf("B"))
        assertTrue(document.html.contains("a=1&amp;b=2"))
        assertEquals(imageStart, document.htmlOffsetForSource(3))
    }

    @Test
    fun rejectsInvalidOffsetsSurrogateSplitsAndImageClickScripts() {
        val invalid = BadcatWapCanvasDocumentProjection.project(
            ChapterContent("Chapter", "abc", imageAnchors = listOf(
                ChapterImageAnchor("x", "https://img.example/a.png", null, 4),
            )),
        )
        assertIs<EngineResult.Failure>(invalid)
        val splitSurrogate = BadcatWapCanvasDocumentProjection.project(
            ChapterContent("Chapter", "😀", imageAnchors = listOf(
                ChapterImageAnchor("x", "https://img.example/a.png", null, 1),
            )),
        )
        assertIs<EngineResult.Failure>(splitSurrogate)
        val scripted = BadcatWapCanvasDocumentProjection.project(
            ChapterContent("Chapter", "abc", imageAnchors = listOf(
                ChapterImageAnchor("x", "https://img.example/a.png", null, 1, imageClickScript = "run()"),
            )),
        )
        assertIs<EngineResult.Failure>(scripted)
    }

    @Test
    fun ordinaryRelativeImageSourceExpressionDoesNotCountAsUrlOptions() {
        val result = BadcatWapCanvasDocumentProjection.project(
            ChapterContent(
                title = "Chapter",
                text = "body",
                imageAnchors = listOf(
                    ChapterImageAnchor(
                        id = "image",
                        sourceUrl = "https://reader.example/cover.jpg",
                        altText = null,
                        textOffsetUtf16 = 1,
                        sourceExpression = "../cover.jpg",
                    ),
                ),
            ),
        )
        assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(result)
    }

    @Test
    fun imageUrlOptionsFailClosedInsteadOfBeingDroppedFromWapCanvasProjection() {
        val result = BadcatWapCanvasDocumentProjection.project(
            ChapterContent(
                title = "Chapter",
                text = "body",
                imageAnchors = listOf(
                    ChapterImageAnchor(
                        id = "image",
                        sourceUrl = "https://reader.example/cover.jpg",
                        altText = null,
                        textOffsetUtf16 = 1,
                        sourceExpression = """https://reader.example/cover.jpg, {"width":"80%"}""",
                    ),
                ),
            ),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun projectsLinkAnchorsWithEscapedTargetsAndPreservesUtf16Ranges() {
        val text = "前😀链接后"
        val document = assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(
            BadcatWapCanvasDocumentProjection.project(
                ChapterContent(
                    title = "Chapter",
                    text = text,
                    linkAnchors = listOf(
                        ChapterLinkAnchor("link-1", "https://book.example/read?a=1&b=2", 3, 5),
                    ),
                ),
            ),
        ).value
        assertTrue(document.html.contains("<a href=\"https://book.example/read?a=1&amp;b=2\">"))
        assertTrue(document.html.contains("链接</a>后"))
        assertEquals(text.length, document.sourceLengthUtf16)
    }

    @Test
    fun rejectsIncompleteEmptyImageAndLinkSnapshots() {
        val incompleteImages = BadcatWapCanvasDocumentProjection.project(
            ChapterContent(
                title = "Chapter",
                text = "正文",
                imageAnchors = emptyList(),
                imageAnchorsComplete = false,
            ),
        )
        assertIs<EngineResult.Failure>(incompleteImages)

        val incompleteLinks = BadcatWapCanvasDocumentProjection.project(
            ChapterContent(
                title = "Chapter",
                text = "正文",
                linkAnchors = emptyList(),
                linkAnchorsComplete = false,
            ),
        )
        assertIs<EngineResult.Failure>(incompleteLinks)
    }

    @Test
    fun rejectsIncompleteImageSnapshotsAndUnsafeSchemes() {
        val incomplete = BadcatWapCanvasDocumentProjection.project(
            ChapterContent(
                title = "Chapter",
                text = "abc",
                imageAnchors = listOf(ChapterImageAnchor("x", null, null, 1)),
                imageAnchorsComplete = false,
            ),
        )
        assertIs<EngineResult.Failure>(incomplete)
        val unsafe = BadcatWapCanvasDocumentProjection.project(
            ChapterContent("Chapter", "abc", imageAnchors = listOf(
                ChapterImageAnchor("x", "file:///data/private.png", null, 1),
            )),
        )
        assertIs<EngineResult.Failure>(unsafe)
    }
}
