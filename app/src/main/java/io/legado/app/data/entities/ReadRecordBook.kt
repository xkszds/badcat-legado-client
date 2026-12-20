package io.legado.app.data.entities

/** Book identity shared by one or more device-specific read-history rows. */
data class ReadRecordBook(
    var bookName: String,
    var author: String,
)
