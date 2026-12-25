package app.badcat.client.runtime

import io.legado.app.data.entities.BookProgress

internal enum class ReaderProgressSyncAction {
    UPLOAD_LOCAL,
    RESTORE_REMOTE,
    ALREADY_SYNCED,
}

/** Mirrors the pinned Legado ReadBook.syncProgress comparison order. */
internal object ReaderProgressSyncPolicy {
    fun decide(
        localChapterIndex: Int,
        localChapterPosition: Int,
        remote: BookProgress?,
    ): ReaderProgressSyncAction {
        if (remote == null ||
            remote.durChapterIndex < localChapterIndex ||
            (remote.durChapterIndex == localChapterIndex &&
                remote.durChapterPos < localChapterPosition)
        ) return ReaderProgressSyncAction.UPLOAD_LOCAL

        if (remote.durChapterIndex > localChapterIndex ||
            remote.durChapterPos > localChapterPosition
        ) return ReaderProgressSyncAction.RESTORE_REMOTE

        return ReaderProgressSyncAction.ALREADY_SYNCED
    }
}
