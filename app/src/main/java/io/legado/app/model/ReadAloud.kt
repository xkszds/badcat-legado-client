package io.legado.app.model

import android.content.Context
import android.os.Bundle
import app.badcat.client.runtime.ReadAloudPageOffsetTable
import io.legado.app.constant.EventBus
import io.legado.app.service.ReadAloudPlaybackService

/**
 * Typed control facade for the current Badcat read-aloud session.
 *
 * Unlike upstream's ReadBook-owned facade, all playback state is owned by the retained
 * ReadAloudReaderSession and ReadAloudPlaybackService. This facade never creates a second
 * reader/session or changes the reader UI.
 */
data class ParagraphTtsStart(
    val bookUrl: String,
    val chapterIndex: Int,
    val itemId: String,
    val chapterPosition: Int,
)

data class ParagraphTtsStopped(
    val bookUrl: String,
    val chapterIndex: Int,
    val readerSession: Long,
)

internal fun resolveReadAloudEventStartPosition(
    pageIndex: Int,
    startPos: Int,
    chapterLength: Int,
    pageOffsetTable: ReadAloudPageOffsetTable? = null,
): Int? {
    if (pageIndex < 0 || chapterLength < 0) return null
    val pageStart = if (pageIndex == 0) {
        0
    } else {
        pageOffsetTable
            ?.takeIf { it.complete && it.chapterLength == chapterLength }
            ?.pageStarts
            ?.getOrNull(pageIndex)
            ?: return null
    }
    return (pageStart.toLong() + startPos.toLong())
        .coerceIn(0L, chapterLength.toLong())
        .toInt()
}

object ReadAloud {

    /**
     * Delivers the pinned READ_ALOUD_PLAY Bundle contract to an active playback service.
     * The current reader exposes whole-chapter UTF-16 coordinates. Non-zero pages are
     * representable only when the reader host supplies a complete measured page-offset table.
     */
    fun playByEventBus(play: Boolean = true, pageIndex: Int = 0, startPos: Int = 0) {
        val bundle = Bundle().apply {
            putBoolean("play", play)
            putInt("pageIndex", pageIndex)
            putInt("startPos", startPos)
        }
        EventBus.post(EventBus.READ_ALOUD_PLAY, bundle)
    }

    val isRun: Boolean
        get() = ReadAloudPlaybackService.isRunning

    val isPlaying: Boolean
        get() = ReadAloudPlaybackService.isPlaying

    val followReadAloudPosition: Boolean
        get() = ReadAloudPlaybackService.followReadAloudPosition

    val readAloudChapterIndex: Int
        get() = ReadAloudPlaybackService.readAloudChapterIndex

    val readAloudChapterStart: Int
        get() = ReadAloudPlaybackService.readAloudChapterStart

    fun detachReadAloudFollow(): Boolean = ReadAloudPlaybackService.dispatchDetachFollow()

    fun restoreReadAloudFollow(): Boolean = ReadAloudPlaybackService.dispatchRestoreFollow()

    fun play(context: Context, sessionId: Long, positionUtf16: Int = 0) {
        ReadAloudPlaybackService.start(context.applicationContext, sessionId, positionUtf16)
    }

    fun playParagraph(context: Context, sessionId: Long, positionUtf16: Int, itemId: String? = null, play: Boolean = true, preservePlaybackState: Boolean = false) {
        ReadAloudPlaybackService.startParagraph(context.applicationContext, sessionId, positionUtf16, itemId, play, preservePlaybackState)
    }

    fun changeParagraphChapter(next: Boolean): Boolean = ReadAloudPlaybackService.dispatchParagraphChapter(next)

    fun cancelParagraphChapterPlayback(): Boolean = ReadAloudPlaybackService.dispatchCancelParagraphChapterPlayback()

    fun pause(context: Context): Boolean = ReadAloudPlaybackService.dispatchPause()

    fun resume(context: Context): Boolean = ReadAloudPlaybackService.dispatchResume()

    fun stop(context: Context): Boolean = ReadAloudPlaybackService.dispatchStop()

    fun prevParagraph(context: Context): Boolean =
        ReadAloudPlaybackService.dispatchPreviousParagraph()

    fun nextParagraph(context: Context): Boolean =
        ReadAloudPlaybackService.dispatchNextParagraph()

    fun prevChapter(context: Context): Boolean =
        ReadAloudPlaybackService.dispatchPreviousChapter()

    fun nextChapter(context: Context): Boolean =
        ReadAloudPlaybackService.dispatchNextChapter()

    fun addTimer(context: Context): Boolean = ReadAloudPlaybackService.dispatchAddTimer()

    fun setTimer(context: Context, minute: Int): Boolean =
        ReadAloudPlaybackService.dispatchSetTimer(minute)

    fun setChapterStop(context: Context, count: Int): Boolean =
        ReadAloudPlaybackService.dispatchSetChapterStop(count)
}
