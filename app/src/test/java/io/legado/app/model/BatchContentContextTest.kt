package io.legado.app.model

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 批量正文上下文的章节身份约定。
 *
 * 目录允许多章共用同一 url(靠序号/标题/tag 区分),缓存文件名按 index + 标题生成,
 * 所以身份判定必须落在 index 上。按 url 认章会把正文写进错误章节,
 * 并让同 url 的其余章节被误判为已完成。
 */
class BatchContentContextTest {

    @Test
    fun activeBatchContextReferencesAreSafelyPublishedToCallbackThreads() {
        assertTrue(
            java.lang.reflect.Modifier.isVolatile(
                io.legado.app.model.jsSource.JsSourceEngine::class.java
                    .getDeclaredField("batchContext").modifiers
            )
        )
        assertTrue(
            java.lang.reflect.Modifier.isVolatile(
                io.legado.app.model.analyzeRule.AnalyzeRule::class.java
                    .getDeclaredField("batchContext").modifiers
            )
        )
    }


    private val bookSource = BookSource(
        bookSourceUrl = "https://example.com",
        bookSourceName = "测试源"
    )

    private val book = Book(
        bookUrl = "https://example.com/book/1",
        tocUrl = "https://example.com/book/1/toc",
        origin = "https://example.com"
    )

    private fun chapter(index: Int, url: String, title: String) = BookChapter(
        url = url,
        title = title,
        index = index,
        bookUrl = book.bookUrl,
        baseUrl = book.tocUrl
    )

    private fun contextOf(vararg chapters: BookChapter) =
        BatchContentContext(bookSource, book, chapters.toList())

    @Test
    fun `same url strings are ambiguous even after one chapter is saved`() {
        val first = chapter(1, "/read/1.html", "第一章")
        val second = chapter(2, "/read/1.html", "第二章")
        val context = contextOf(first, second)

        assertNull(context.resolveChapter("/read/1.html"))
        assertNull(context.resolveChapter("https://example.com/read/1.html"))
        context.markSaved(second)
        assertNull(context.resolveChapter("/read/1.html"))
        assertNull(context.resolveChapter("https://example.com/read/1.html"))
    }

    @Test
    fun `saving one chapter never marks its url twin as done`() {
        val first = chapter(1, "/read/1.html", "第一章")
        val second = chapter(2, "/read/1.html", "第二章")
        val context = contextOf(first, second)

        context.markSaved(first)

        assertTrue(context.isSaved(first))
        assertFalse("同 url 的另一章不能被判为已完成", context.isSaved(second))
        assertEquals(1, context.savedCount())
        assertEquals(listOf(second), context.missingChapters())
    }

    @Test
    fun `all url twins saved then further resolve fails instead of overwriting`() {
        val first = chapter(1, "/read/1.html", "第一章")
        val second = chapter(2, "/read/1.html", "第二章")
        val context = contextOf(first, second)

        context.markSaved(first)
        context.markSaved(second)

        assertEquals(2, context.savedCount())
        assertTrue(context.missingChapters().isEmpty())
        assertNull("多回存一次应报错而不是覆盖", context.resolveChapter("/read/1.html"))
    }

    @Test
    fun `relative and absolute aliases cannot bypass ambiguity`() {
        val relative = chapter(1, "/read/1.html", "第一章")
        val absolute = chapter(2, "https://example.com/read/1.html", "第二章")
        val context = contextOf(relative, absolute)

        assertNull(context.resolveChapter("/read/1.html"))
        assertNull(context.resolveChapter("https://example.com/read/1.html"))
        context.markSaved(absolute)
        assertNull(context.resolveChapter("/read/1.html"))
        assertSame(relative, context.resolveChapter(relative))
        assertSame(absolute, context.resolveChapter(absolute))
    }

    @Test
    fun `chapter object resolves exactly even when urls collide`() {
        val first = chapter(1, "/read/1.html", "第一章")
        val second = chapter(2, "/read/1.html", "第二章")
        val context = contextOf(first, second)

        //先回存第二章,再传对象取第二章仍应命中它自己
        assertSame(second, context.resolveChapter(second))
        context.markSaved(second)
        assertSame(second, context.resolveChapter(second))
        assertSame(first, context.resolveChapter(first))
    }

    @Test
    fun `foreign book chapter object cannot resolve even when index matches`() {
        val own = chapter(1, "/read/1.html", "当前书第一章")
        val foreign = BookChapter(
            url = "/read/1.html",
            title = "另一书第一章",
            index = 1,
            bookUrl = "https://example.com/book/2",
            baseUrl = "https://example.com/book/2/toc"
        )
        val context = contextOf(own)

        assertNull(context.resolveChapter(foreign))
    }

    @Test
    fun `same book chapter snapshot with changed url still resolves by index`() {
        val current = chapter(1, "/read/new.html", "当前目录章节")
        val previousSnapshot = chapter(1, "/read/old.html", "旧目录章节")
        val context = contextOf(current)

        // Same-book chapter identity is (bookUrl, index); a refreshed URL is still the same slot.
        assertSame(current, context.resolveChapter(previousSnapshot))
    }

    @Test
    fun `unique url stays overwritable`() {
        val only = chapter(1, "/read/1.html", "第一章")
        val other = chapter(2, "/read/2.html", "第二章")
        val context = contextOf(only, other)

        assertSame(only, context.resolveChapter("/read/1.html"))
        context.markSaved(only)
        //url 唯一时重复回存视为覆盖更新,不能因为已保存就解析失败
        assertSame(only, context.resolveChapter("/read/1.html"))
    }

    @Test
    fun `absolute url resolves to the relative chapter`() {
        val relative = chapter(1, "/read/1.html", "第一章")
        val context = contextOf(relative)

        assertSame(relative, context.resolveChapter("https://example.com/read/1.html"))
    }

    @Test
    fun `numbers are rejected so array positions cannot silently pick a chapter`() {
        val first = chapter(7, "/read/7.html", "第七章")
        val context = contextOf(first)

        //书源循环里传数组下标和传 chapter.index 无法区分,一律拒绝
        assertNull(context.resolveChapter(0))
        assertNull(context.resolveChapter(7))
        assertNull(context.resolveChapter(null))
    }

    @Test
    fun `constructor snapshots batch chapters and token ownership collections`() {
        val original = chapter(14, "/read/14.html", "第十四章")
        val mutableChapters = mutableListOf(original)
        val token = io.legado.app.help.book.ContentSaveToken(
            io.legado.app.help.book.ContentSaveKey(book.bookUrl, original.index),
            "folder",
            0L,
        )
        val mutableTokens = mutableMapOf(original.index to token)
        val context = BatchContentContext(
            bookSource,
            book,
            mutableChapters,
            saveTokens = mutableTokens,
            releaseSaveToken = { it.released.set(true) },
        )

        mutableChapters.clear()
        mutableTokens.clear()

        assertEquals(listOf(original), context.missingChapters())
        assertSame(original, context.resolveChapter(original))
        context.close()
        assertTrue(token.released.get())
    }
    @Test
    fun `rhino exposed chapter list mutation cannot alter batch membership`() {
        val first = chapter(15, "/read/15.html", "第十五章")
        val second = chapter(16, "/read/16.html", "第十六章")
        val context = contextOf(first, second)

        // AnalyzeRule.evalJS binds this property as the script-visible "chapters" value.
        @Suppress("UNCHECKED_CAST")
        val scriptVisibleChapters = context.chapters as MutableList<BookChapter>
        scriptVisibleChapters.clear()

        assertEquals(listOf(first, second), context.missingChapters())
        assertSame(first, context.resolveChapter(first))
        assertSame(second, context.resolveChapter(second))
    }

    @Test
    fun `mutable chapter identity fields cannot rebind batch membership`() {
        val first = chapter(31, "/read/31.html", "第三十一章")
        val second = chapter(32, "/read/32.html", "第三十二章")
        val context = contextOf(first, second)
        val scriptVisible = context.chapters

        // The script-visible list is detached, but its BookChapter values are shared
        // to preserve upstream metadata mutation behavior.
        scriptVisible[0].index = second.index
        scriptVisible[0].title = "脚本更新后的标题"
        assertNull("changing index must not alias the second chapter", context.resolveChapter(scriptVisible[0]))

        scriptVisible[1].bookUrl = "https://example.com/foreign-book"
        assertNull("changing bookUrl must invalidate the callback", context.resolveChapter(scriptVisible[1]))

        // The ordinary single-chapter fallback must still receive the original stable
        // ownership keys, while other mutable metadata remains available to the caller.
        assertEquals(listOf(first, second), context.missingChapters())
        assertEquals(31, first.index)
        assertEquals(book.bookUrl, first.bookUrl)
        assertEquals("脚本更新后的标题", first.title)
        assertEquals(32, second.index)
        assertEquals(book.bookUrl, second.bookUrl)
    }

    @Test
    fun `missing chapter fallback is detached from late Rhino mutations`() {
        val original = chapter(41, "/read/41.html", "原始章节标题")
        val context = contextOf(original)

        // Production closes the batch context before collecting the ordinary fallback.
        context.close()
        original.index = 42
        original.bookUrl = "https://example.com/foreign-book"

        val fallback = context.missingChapters().single()
        assertNotSame(original, fallback)
        assertEquals(41, original.index)
        assertEquals(book.bookUrl, original.bookUrl)
        assertEquals(41, fallback.index)
        assertEquals(book.bookUrl, fallback.bookUrl)
        assertEquals("原始章节标题", fallback.title)

        // A late Java/Rhino callback may still mutate the original reference after
        // fallback collection; it must not change the chapter sent to single-load retry.
        original.index = 99
        original.bookUrl = "https://example.com/late-foreign-book"
        original.title = "迟到回调修改的标题"

        assertEquals(41, fallback.index)
        assertEquals(book.bookUrl, fallback.bookUrl)
        assertEquals("原始章节标题", fallback.title)
    }

    @Test
    fun `saved state cannot be changed or observed through foreign or out of batch chapters`() {
        val own = chapter(11, "/read/11.html", "本批次章节")
        val context = contextOf(own)
        val foreign = own.copy(bookUrl = "https://example.com/book/foreign")
        val unknown = own.copy(index = 12)

        context.markSaved(foreign)
        context.markSaved(unknown)

        assertFalse(context.isSaved(foreign))
        assertFalse(context.isSaved(unknown))
        assertFalse(context.isSaved(own))
        assertEquals(listOf(own), context.missingChapters())

        context.markSaved(own)
        assertTrue(context.isSaved(own))
        assertEquals(emptyList<BookChapter>(), context.missingChapters())

        context.close()
        val lateUnknown = own.copy(index = 13)
        context.markSaved(lateUnknown)
        assertFalse(context.isSaved(lateUnknown))
    }
    @Test
    fun `closed batch rejects late markSaved for a valid member chapter`() {
        val own = chapter(21, "/read/21.html", "本批次有效章节")
        val context = contextOf(own)

        context.close()
        context.markSaved(own)

        assertFalse("关闭后的有效章节不能被迟到回调标记为已保存", context.isSaved(own))
        assertEquals(0, context.savedCount())
        assertEquals(listOf(own), context.missingChapters())
    }

    @Test
    fun typedBatchCommitPreservesChapterTitleAndImageMetadataFromDetachedRawHtmlResult() {
        val canonical = chapter(50, "/read/50.html", "目录原标题")
        val analyzed = canonical.copy(
            title = "正文解析标题",
            imgUrl = "https://example.com/chapter-cover.jpg",
        )
        val token = io.legado.app.help.book.ContentSaveToken(
            io.legado.app.help.book.ContentSaveKey(book.bookUrl, canonical.index),
            "folder",
            0L,
        )
        var savedChapter: BookChapter? = null
        val context = BatchContentContext(
            bookSource,
            book,
            listOf(canonical),
            saveTokens = mapOf(canonical.index to token),
            releaseSaveToken = {},
            typedContentSaver = { _, _, chapter, _, _ ->
                savedChapter = chapter
                true
            },
        )
        context.enableTypedRawResponseMode()

        context.saveTypedRawResponseContents(listOf(analyzed to "净化后的正文"))
        context.close()

        assertEquals("正文解析标题", savedChapter?.title)
        assertEquals("https://example.com/chapter-cover.jpg", savedChapter?.imgUrl)
        assertEquals(canonical.bookUrl, savedChapter?.bookUrl)
        assertEquals(canonical.index, savedChapter?.index)
        assertEquals("目录原标题", canonical.title)
        assertNull(canonical.imgUrl)
        assertTrue(context.isSaved(canonical))
    }

    @Test
    fun typedBatchSaveFailureLeavesOnlyFailedChaptersForSingleChapterFallback() {
        val first = chapter(51, "/read/51.html", "第五十一章")
        val second = chapter(52, "/read/52.html", "第五十二章")
        val tokens = listOf(first, second).associate { chapter ->
            chapter.index to io.legado.app.help.book.ContentSaveToken(
                io.legado.app.help.book.ContentSaveKey(book.bookUrl, chapter.index),
                "folder",
                0L,
            )
        }
        val attempted = mutableListOf<Int>()
        val context = BatchContentContext(
            bookSource,
            book,
            listOf(first, second),
            saveTokens = tokens,
            releaseSaveToken = {},
            typedContentSaver = { _, _, chapter, _, _ ->
                attempted += chapter.index
                chapter.index != first.index
            },
        )
        context.enableTypedRawResponseMode()

        context.saveTypedRawResponseContents(listOf(first to "第一章正文", second to "第二章正文"))
        context.close()

        assertEquals(listOf(51, 52), attempted)
        assertEquals(listOf(first), context.missingChapters())
        assertEquals(1, context.savedCount())
    }

    @Test
    fun typedBatchCommitFinishesAllSynchronousWritesWhenCancellationArrivesMidCommit() {
        val first = chapter(61, "/read/61.html", "第六十一章")
        val second = chapter(62, "/read/62.html", "第六十二章")
        val job = kotlinx.coroutines.Job()
        val tokens = listOf(first, second).associate { chapter ->
            chapter.index to io.legado.app.help.book.ContentSaveToken(
                io.legado.app.help.book.ContentSaveKey(book.bookUrl, chapter.index),
                "folder",
                0L,
            )
        }
        val attempted = mutableListOf<Int>()
        val context = BatchContentContext(
            bookSource,
            book,
            listOf(first, second),
            coroutineContext = job,
            saveTokens = tokens,
            releaseSaveToken = {},
            typedContentSaver = { _, _, chapter, _, _ ->
                attempted += chapter.index
                if (chapter.index == first.index) job.cancel()
                true
            },
        )
        context.enableTypedRawResponseMode()

        context.saveTypedRawResponseContents(listOf(first to "第一章正文", second to "第二章正文"))
        context.close()

        assertTrue(job.isCancelled)
        assertEquals(listOf(61, 62), attempted)
        assertTrue(context.missingChapters().isEmpty())
    }

    @Test
    fun typedBatchCommitRejectsCancellationBeforeAnyWrite() {
        val only = chapter(71, "/read/71.html", "第七十一章")
        val job = kotlinx.coroutines.Job().apply { cancel() }
        val token = io.legado.app.help.book.ContentSaveToken(
            io.legado.app.help.book.ContentSaveKey(book.bookUrl, only.index),
            "folder",
            0L,
        )
        var attempted = false
        val context = BatchContentContext(
            bookSource,
            book,
            listOf(only),
            coroutineContext = job,
            saveTokens = mapOf(only.index to token),
            releaseSaveToken = {},
            typedContentSaver = { _, _, _, _, _ ->
                attempted = true
                true
            },
        )
        context.enableTypedRawResponseMode()

        val failure = runCatching {
            context.saveTypedRawResponseContents(listOf(only to "正文"))
        }.exceptionOrNull()
        context.close()

        assertTrue(failure is java.util.concurrent.CancellationException)
        assertFalse(attempted)
        assertEquals(listOf(only), context.missingChapters())
    }

    @Test
    fun `closed context rejects late cache callbacks`() {
        val chapter = chapter(1, "/read/1.html", "第一章")
        val context = contextOf(chapter)

        context.close()

        assertFalse(context.saveContent(chapter, "late body"))
        assertTrue(context.missingChapters().contains(chapter))
    }

    @Test
    fun `unknown url resolves to null`() {
        val context = contextOf(chapter(1, "/read/1.html", "第一章"))

        assertNull(context.resolveChapter("/read/999.html"))
        assertNull(context.resolveChapter(""))
    }

    @Test
    fun `missing chapters keep batch order and drop only saved ones`() {
        val first = chapter(1, "/read/1.html", "第一章")
        val second = chapter(2, "/read/2.html", "第二章")
        val third = chapter(3, "/read/3.html", "第三章")
        val context = contextOf(first, second, third)

        context.markSaved(second)

        assertEquals(listOf(first, third), context.missingChapters())
    }

    @Test
    fun `content replace is a no-op without a replace rule`() {
        val only = chapter(1, "/read/1.html", "第一章")
        val context = contextOf(only)

        val content = "正文内容\n第二段"
        assertSame(content, context.applyContentReplace(only, content))
    }
    @Test
    fun `request token factory rejects foreign chapter before acquiring any lease`() {
        val foreign = chapter(8, "/read/8.html", "外书章节").copy(
            bookUrl = "https://example.com/book/foreign"
        )
        var acquisitions = 0

        try {
            BatchContentContext.createWithTokens(
                bookSource, book, listOf(foreign),
                tokenReleaser = { it.released.set(true) },
            ) { chapter ->
                acquisitions++
                io.legado.app.help.book.ContentSaveToken(
                    io.legado.app.help.book.ContentSaveKey(book.bookUrl, chapter.index),
                    "folder",
                    0L,
                )
            }
            throw AssertionError("Expected foreign chapter to be rejected")
        } catch (expected: io.legado.app.exception.NoStackTraceException) {
            assertEquals(0, acquisitions)
        }
    }
    @Test
    fun `request token factory rejects source mismatch before acquiring any lease`() {
        val validChapter = chapter(9, "/read/9.html", "第九章")
        val invalidPairs = listOf(
            bookSource.copy(bookSourceUrl = "https://other.example/source") to book,
            bookSource.copy(bookSourceUrl = "") to book,
            bookSource to book.copy(origin = "https://other.example/source"),
        )

        invalidPairs.forEach { (source, candidateBook) ->
            var acquisitions = 0
            try {
                BatchContentContext.createWithTokens(
                    source, candidateBook, listOf(validChapter.copy(bookUrl = candidateBook.bookUrl)),
                    tokenReleaser = { it.released.set(true) },
                ) { chapter ->
                    acquisitions++
                    io.legado.app.help.book.ContentSaveToken(
                        io.legado.app.help.book.ContentSaveKey(candidateBook.bookUrl, chapter.index),
                        "folder",
                        0L,
                    )
                }
                throw AssertionError("Expected mismatched Book/BookSource identity to be rejected")
            } catch (expected: io.legado.app.exception.NoStackTraceException) {
                assertEquals(0, acquisitions)
            }
        }
    }
    @Test
    fun `request token factory creates one lease per distinct chapter index`() {
        val first = chapter(5, "/read/5.html", "第一份")
        val duplicate = chapter(5, "/read/5-duplicate.html", "重复索引")
        val created = mutableListOf<io.legado.app.help.book.ContentSaveToken>()
        val context = BatchContentContext.createWithTokens(
            bookSource, book, listOf(first, duplicate),
            tokenReleaser = { token -> token.released.set(true) },
        ) { chapter ->
            io.legado.app.help.book.ContentSaveToken(
                io.legado.app.help.book.ContentSaveKey(book.bookUrl, chapter.index),
                "folder",
                0L,
            ).also { created.add(it) }
        }

        assertEquals(1, created.size)
        context.close()
        assertTrue(created.single().released.get())
    }

    @Test
    fun `request token factory releases acquired leases when acquisition fails`() {
        val first = chapter(6, "/read/6.html", "第一章")
        val second = chapter(7, "/read/7.html", "第二章")
        val created = mutableListOf<io.legado.app.help.book.ContentSaveToken>()

        try {
            BatchContentContext.createWithTokens(
                bookSource, book, listOf(first, second),
                tokenReleaser = { token -> token.released.set(true) },
            ) { chapter ->
                if (chapter.index == second.index) error("simulated token acquisition failure")
                io.legado.app.help.book.ContentSaveToken(
                    io.legado.app.help.book.ContentSaveKey(book.bookUrl, chapter.index),
                    "folder",
                    0L,
                ).also { created.add(it) }
            }
            throw AssertionError("Expected token acquisition to fail")
        } catch (expected: IllegalStateException) {
            assertEquals("simulated token acquisition failure", expected.message)
        }

        assertEquals(1, created.size)
        assertTrue(created.single().released.get())
    }

}
