package app.badcat.client.runtime

import io.legado.app.data.entities.BookProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderProgressSyncPolicyTest {

    @Test
    fun missingOrOlderRemoteProgressUploadsTheLocalSnapshot() {
        assertEquals(
            ReaderProgressSyncAction.UPLOAD_LOCAL,
            ReaderProgressSyncPolicy.decide(4, 120, null),
        )
        assertEquals(
            ReaderProgressSyncAction.UPLOAD_LOCAL,
            ReaderProgressSyncPolicy.decide(4, 120, progress(index = 3, position = 900)),
        )
        assertEquals(
            ReaderProgressSyncAction.UPLOAD_LOCAL,
            ReaderProgressSyncPolicy.decide(4, 120, progress(index = 4, position = 119)),
        )
    }

    @Test
    fun newerRemoteProgressRequiresUserRestore() {
        assertEquals(
            ReaderProgressSyncAction.RESTORE_REMOTE,
            ReaderProgressSyncPolicy.decide(4, 120, progress(index = 5, position = 0)),
        )
        assertEquals(
            ReaderProgressSyncAction.RESTORE_REMOTE,
            ReaderProgressSyncPolicy.decide(4, 120, progress(index = 4, position = 121)),
        )
    }

    @Test
    fun identicalProgressIsAlreadySynchronized() {
        assertEquals(
            ReaderProgressSyncAction.ALREADY_SYNCED,
            ReaderProgressSyncPolicy.decide(4, 120, progress(index = 4, position = 120)),
        )
    }

    private fun progress(index: Int, position: Int) = BookProgress(
        name = "小说",
        author = "作者",
        durChapterIndex = index,
        durChapterPos = position,
        durChapterTime = 1L,
        durChapterTitle = "章节",
    )
}
