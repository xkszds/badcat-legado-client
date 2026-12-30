package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Test

class BookHelpMetadataFormatTest {
    @Test
    fun bookNameUsesPinnedAuthorSuffixRemoval() {
        assertEquals("Novel", BookHelp.formatBookName("Novel 作者：Writer"))
        assertEquals("Novel", BookHelp.formatBookName("Novel Writer 著"))
        assertEquals("Novel", BookHelp.formatBookName("  Novel  "))
    }

    @Test
    fun authorUsesPinnedAuthorPrefixAndSuffixRemoval() {
        assertEquals("Writer", BookHelp.formatBookAuthor("作者：Writer"))
        assertEquals("Writer", BookHelp.formatBookAuthor("Writer 著"))
        assertEquals("Writer", BookHelp.formatBookAuthor("  Writer  "))
    }
}