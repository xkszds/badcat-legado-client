@file:Suppress("unused")

package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book

fun Book.setType(vararg types: Int) {
    type = 0
    addType(*types)
}

fun Book.addType(vararg types: Int) {
    types.forEach { type = type or it }
}

fun Book.removeType(vararg types: Int) {
    types.forEach { type = type and it.inv() }
}

fun Book.removeAllBookType() {
    removeType(BookType.allBookType)
}

fun Book.clearType() {
    type = 0
}

fun Book.isType(bookType: Int): Boolean = type and bookType > 0
