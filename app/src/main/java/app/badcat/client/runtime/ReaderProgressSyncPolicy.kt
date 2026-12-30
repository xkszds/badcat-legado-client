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
        val progress = remote ?: return ReaderProgressSyncAction.UPLOAD_LOCAL
        // Keep the nullable API boundary explicit before comparing the pinned BookProgress fields.
        if (progress.durChapterIndex < localChapterIndex ||
            (progress.durChapterIndex == localChapterIndex &&
                progress.durChapterPos < localChapterPosition)
        ) return ReaderProgressSyncAction.UPLOAD_LOCAL

        if (progress.durChapterIndex > localChapterIndex ||
            progress.durChapterPos > localChapterPosition
        ) return ReaderProgressSyncAction.RESTORE_REMOTE

        return ReaderProgressSyncAction.ALREADY_SYNCED
    }
}
