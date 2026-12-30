package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book

/** Pinned Legado media-type predicates; type flags may be combined on one Book. */
val Book.isAudio: Boolean
    get() = type and BookType.audio > 0

val Book.isVideo: Boolean
    get() = type and BookType.video > 0

val Book.isOnLineTxt: Boolean
    get() = type and BookType.text > 0 && type and BookType.local == 0
