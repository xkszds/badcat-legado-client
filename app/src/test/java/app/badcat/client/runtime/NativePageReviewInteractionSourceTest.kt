package app.badcat.client.runtime

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativePageReviewInteractionSourceTest {

    @Test
    fun nativeReviewClickUsesTheCapturedChapterAndPinnedDetailLoaders() {
        val activity = listOf(
            File("app/src/main/java/app/badcat/client/SourceBookActivity.kt"),
            File("src/main/java/app/badcat/client/SourceBookActivity.kt"),
        ).firstOrNull { it.isFile }?.readText()
            ?: error("Missing SourceBookActivity.kt")
        val callback = activity.substringAfter("onReviewClick = { column ->")
            .substringBefore("onTextSelection =")
        assertTrue(callback.contains("openNativePageReviewDetails(column)"))

        val loader = activity.substringAfter("private suspend fun fetchNativeReviewDetailPage(")
            .substringBefore("private fun appendNativeReviewItems(")
        assertTrue(loader.contains("JsSourceReview.getReviewDetailAwait"))
        assertTrue(loader.contains("ReviewRuleParser.parseDetailPage"))
        assertTrue(loader.contains("!rule.detailContentRule.isNullOrBlank()"))
        assertTrue(loader.contains("val source = context.source"))
        assertTrue(loader.contains("val book = context.book"))
        assertTrue(loader.contains("val chapter = context.chapter"))
        assertFalse(loader.contains("ReadBook."))
        assertFalse(loader.contains("ChapterProvider."))
        assertTrue(loader.contains("isNativePageReviewContextCurrent(context)"))
        assertTrue(activity.contains("ChapterTitleParser.split"))
        assertTrue(activity.contains("reviewTitleOffset = reviewTitleOffset"))
        val composer = File("src/main/java/app/badcat/client/runtime/LegadoPageDoublePageComposer.kt").readText()
        assertTrue(composer.contains("LegadoPageReviewId.resolve"))
    }
}
