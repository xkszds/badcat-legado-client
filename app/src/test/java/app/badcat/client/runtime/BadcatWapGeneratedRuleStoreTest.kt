package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BadcatWapGeneratedRuleStoreTest {
    private fun chapter(url: String, title: String): SourceDocument {
        val paragraphs = (1..8).joinToString("") {
            "<p>$title 正文段落 $it，骑士穿过森林继续寻找命运的答案。用于验证稳定正文 XPath。</p>"
        }
        return SourceDocument(url, "<html><body><main><article id='chapter-body'><h1>$title</h1>$paragraphs</article></main></body></html>")
    }


    private fun detail(url: String): SourceDocument {
        val links = (1..4).joinToString("") {
            "<li><a href='/chapter/$it'>第${it}章 正文入口</a></li>"
        }
        return SourceDocument(url, "<div class='chapter-list'><ul>$links</ul></div>")
    }

    @Test
    fun activatesAndPersistsTocRuleOnlyAfterTwoDistinctDetailPages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
            .edit().remove("book.example#toc").commit()
        BadcatWapGeneratedRuleStore.clearForTests()

        val first = detail("https://book.example/book/1")
        val firstResult = BadcatWapGeneratedRuleStore.observeDetailSample(context, first)
        assertTrue(firstResult is EngineResult.Success)
        assertNotNull((firstResult as EngineResult.Success).value)
        val beforeVerification = BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, first.url)
        assertTrue(beforeVerification is EngineResult.Success)
        assertNull((beforeVerification as EngineResult.Success).value)

        val second = detail("https://book.example/book/2")
        val secondResult = BadcatWapGeneratedRuleStore.observeDetailSample(context, second)
        assertTrue(secondResult is EngineResult.Success)
        val learned = (secondResult as EngineResult.Success).value
        assertNotNull(learned)

        val stored = BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, second.url)
        assertTrue(stored is EngineResult.Success)
        assertNotNull((stored as EngineResult.Success).value)
        assertEquals(learned?.pageRule, stored.value?.pageRule)
        val persisted = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
            .getString("book.example#toc", "").orEmpty()
        assertFalse(persisted.contains("第一章"))
    }

    @Test
    fun invalidatesStaleVerifiedContentAndTocRules() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
        preferences.edit()
            .putString("book.example", """{"version":1,"host":"book.example","xpath":"//article","verified":true,"sampleUrls":["https://book.example/a","https://book.example/b"]}""")
            .putString("book.example#toc", """{"version":1,"host":"book.example","xpath":"//div//a","verified":true,"sampleUrls":["https://book.example/1","https://book.example/2"]}""")
            .commit()

        assertTrue(BadcatWapGeneratedRuleStore.invalidateVerifiedContentRule(context, "https://book.example/read/1"))
        assertTrue(BadcatWapGeneratedRuleStore.invalidateVerifiedTocRule(context, "https://book.example/book/1"))
        assertNull((BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, "https://book.example/read/1") as EngineResult.Success).value)
        assertNull((BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, "https://book.example/book/1") as EngineResult.Success).value)
    }

    @Test
    fun standaloneContentRulesAreStoredPerBookSlug() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE).edit().clear().commit()
        BadcatWapGeneratedRuleStore.clearForTests()
        fun page(book: String, chapterName: String) = SourceDocument("https://novelstella.com/$book/$chapterName",
            "<html><body><nav class='breadcrumb'><a href='/novel/$book'>The $book Story</a></nav><h1>$chapterName</h1><main><article id='chapter-body'>" +
            (1..8).joinToString("") { "<p>Long meaningful story paragraph $it continues the chapter.</p>" } + "</article></main></body></html>")
        val first = page("the-inventor-and-the-machine", "chapter-one")
        BadcatWapGeneratedRuleStore.observeChapterSample(context, first)
        val other = page("another-book", "chapter-two")
        BadcatWapGeneratedRuleStore.observeChapterSample(context, other)
        assertNull((BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, first.url) as EngineResult.Success).value)
        val second = page("the-inventor-and-the-machine", "chapter-two")
        BadcatWapGeneratedRuleStore.observeChapterSample(context, second)
        assertNotNull((BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, second.url) as EngineResult.Success).value)
        assertNull((BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, other.url) as EngineResult.Success).value)
    }

    @Test
    fun activatesAndPersistsOnlyAfterTwoDistinctSameHostChapterPages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
            .edit().clear().commit()
        BadcatWapGeneratedRuleStore.clearForTests()

        val first = chapter("https://book.example/read/1", "第一章")
        val firstResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, first)
        assertTrue(firstResult is EngineResult.Success)
        assertNotNull((firstResult as EngineResult.Success).value)

        val beforeVerification = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, first.url)
        assertTrue(beforeVerification is EngineResult.Success)
        assertNull((beforeVerification as EngineResult.Success).value)

        val second = chapter("https://book.example/read/2", "第二章")
        val secondResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, second)
        assertTrue(secondResult is EngineResult.Success)
        val learned = (secondResult as EngineResult.Success).value
        assertNotNull(learned)

        val stored = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, second.url)
        assertTrue(stored is EngineResult.Success)
        assertNotNull((stored as EngineResult.Success).value)
        assertEquals(learned?.pageRule, stored.value?.pageRule)
        val persisted = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
            .getString("book.example", "").orEmpty()
        assertFalse(persisted.contains("正文段落"))
    }
    @Test
    fun persistsBookNameAndAuthorIdentityRulesOnlyAfterTwoDetailSamples() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
        preferences.edit().remove("identity.example#identity-name")
            .remove("identity.example#identity-author").commit()
        BadcatWapGeneratedRuleStore.clearForTests()
        fun detail(url: String, name: String, author: String) = SourceDocument(
            url,
            """<html><body><h1 class="book-title">$name</h1><span class="author">$author</span></body></html>""",
        )
        val fieldName = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME
        val fieldAuthor = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR
        val first = detail("https://identity.example/book/1", "第一本小说", "作者甲")
        assertNotNull((BadcatWapGeneratedRuleStore.observeIdentitySample(context, first, fieldName) as EngineResult.Success).value)
        assertNotNull((BadcatWapGeneratedRuleStore.observeIdentitySample(context, first, fieldAuthor) as EngineResult.Success).value)
        assertNull((BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(context, first.url, fieldName) as EngineResult.Success).value)
        val second = detail("https://identity.example/book/2", "第二本小说", "作者乙")
        val learnedName = (BadcatWapGeneratedRuleStore.observeIdentitySample(context, second, fieldName) as EngineResult.Success).value
        val learnedAuthor = (BadcatWapGeneratedRuleStore.observeIdentitySample(context, second, fieldAuthor) as EngineResult.Success).value
        assertNotNull(learnedName)
        assertNotNull(learnedAuthor)
        assertEquals(learnedName?.pageRule,
            (BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(context, second.url, fieldName) as EngineResult.Success).value?.pageRule)
        assertEquals(learnedAuthor?.pageRule,
            (BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(context, second.url, fieldAuthor) as EngineResult.Success).value?.pageRule)
    }

    private fun rankedChapter(
        url: String,
        title: String,
        primaryParagraphs: Int,
        secondaryParagraphs: Int,
    ): SourceDocument {
        fun section(tag: String, id: String, count: Int): String {
            val paragraphs = (1..count).joinToString("") {
                "<p>$title $id 正文段落 $it，骑士穿过森林寻找命运的答案。这段文字用于检验跨章节正文选择器是否稳定。</p>"
            }
            return "<$tag id='$id'>$paragraphs</$tag>"
        }
        return SourceDocument(
            url,
            "<html><body>" + section("article", "primary", primaryParagraphs) +
                section("section", "secondary", secondaryParagraphs) + "</body></html>",
        )
    }

    @Test
    fun verifiesStableContentSelectorEvenWhenCandidateRankingChangesBetweenChapters() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
        preferences.edit().remove("rank.example").commit()
        BadcatWapGeneratedRuleStore.clearForTests()
        val first = rankedChapter("https://rank.example/read/1", "第一章", 4, 18)
        val second = rankedChapter("https://rank.example/read/2", "第二章", 18, 4)
        val firstCandidates = (app.badcat.engine.BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first, 5) as EngineResult.Success).value
        val secondCandidates = (app.badcat.engine.BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(second, 5) as EngineResult.Success).value
        assertNotEquals(firstCandidates.first().xpath, secondCandidates.first().xpath)

        assertNotNull((BadcatWapGeneratedRuleStore.observeChapterSample(context, first) as EngineResult.Success).value)
        val learned = (BadcatWapGeneratedRuleStore.observeChapterSample(context, second) as EngineResult.Success).value
        assertNotNull(learned)
        val stored = (BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, second.url) as EngineResult.Success).value
        assertEquals(learned?.pageRule, stored?.pageRule)
    }


    @Test
    fun transientEmptySnapshotsDoNotDiscardThePreviousChapterCandidate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
        preferences.edit().remove("retry.example").commit()
        BadcatWapGeneratedRuleStore.clearForTests()

        val first = chapter("https://retry.example/read/1", "第一章")
        val firstResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, first)
        assertNotNull((firstResult as EngineResult.Success).value)

        val incompleteFirstRetry = SourceDocument(first.url, "<html><body><p>loading</p></body></html>")
        val firstRetryResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, incompleteFirstRetry)
        assertTrue(firstRetryResult is EngineResult.Success)
        assertNull((firstRetryResult as EngineResult.Success).value)

        val incompleteSecond = SourceDocument("https://retry.example/read/2", "<html><body><p>loading</p></body></html>")
        val secondRetryResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, incompleteSecond)
        assertTrue(secondRetryResult is EngineResult.Success)
        assertNull((secondRetryResult as EngineResult.Success).value)

        val second = chapter("https://retry.example/read/2", "第二章")
        val secondResult = BadcatWapGeneratedRuleStore.observeChapterSample(context, second)
        val learned = (secondResult as EngineResult.Success).value
        assertNotNull(learned)

        val stored = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, second.url)
        assertTrue(stored is EngineResult.Success)
        assertNotNull((stored as EngineResult.Success).value)
        assertEquals(learned?.pageRule, stored.value?.pageRule)
    }

    @Test
    fun propagatesCandidateAnalysisFailuresInsteadOfTreatingThemAsNoCandidates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BadcatWapGeneratedRuleStore.clearForTests()
        val oversized = SourceDocument(
            "https://errors.example/read/1",
            "x".repeat(app.badcat.engine.BadcatWapRuleCandidateAnalyzer.MAX_DOCUMENT_CHARS + 1),
        )
        assertTrue(BadcatWapGeneratedRuleStore.observeChapterSample(context, oversized) is EngineResult.Failure)
        assertTrue(BadcatWapGeneratedRuleStore.observeDetailSample(context, oversized) is EngineResult.Failure)
        assertTrue(
            BadcatWapGeneratedRuleStore.observeIdentitySample(
                context,
                oversized,
                app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME,
            ) is EngineResult.Failure,
        )
    }

    @Test
    fun treatsOnlyNoCandidateAsAnOrdinaryLearningMiss() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BadcatWapGeneratedRuleStore.clearForTests()
        val emptyPage = SourceDocument("https://empty.example/read/1", "<html><body><p>short</p></body></html>")
        val result = BadcatWapGeneratedRuleStore.observeChapterSample(context, emptyPage)
        assertTrue(result is EngineResult.Success)
        assertNull((result as EngineResult.Success).value)
    }
}
