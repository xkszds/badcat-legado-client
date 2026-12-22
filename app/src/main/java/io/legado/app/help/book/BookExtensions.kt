package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book

val Book.isLocal: Boolean
    get() = if (type == 0) {
        origin == BookType.localTag || origin.startsWith(BookType.webDavTag)
    } else {
        isType(BookType.local)
    }

fun Book.isType(bookType: Int): Boolean = type and bookType > 0

fun Book.update() {
    appDb.bookDao.update(this)
}
