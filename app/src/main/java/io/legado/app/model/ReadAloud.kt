package io.legado.app.model

import android.content.Context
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

object ReadAloud {

    val isRun: Boolean
        get() = ReadAloudPlaybackService.isRunning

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
