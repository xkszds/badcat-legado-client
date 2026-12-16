package io.legado.app.utils

import java.io.File

internal fun File.isSameOrDescendantOf(parent: File): Boolean {
    val parentPath = parent.canonicalFile.toPath()
    return canonicalFile.toPath().startsWith(parentPath)
}

fun File.createFileReplace(): File {
    if (!exists()) {
        parent?.let { File(it).mkdirs() }
        createNewFile()
    } else {
        delete()
        createNewFile()
    }
    return this
}
