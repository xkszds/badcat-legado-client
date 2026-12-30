package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book

/** Pinned Legado web-file type predicate used by BookInfo and later WebBook flows. */
val Book.isWebFile: Boolean
    get() = type and BookType.webFile > 0
