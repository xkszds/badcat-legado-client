package io.legado.app.model.localBook

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LocalBookTxtTocContractTest {
    private fun source(path: String): String {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) { it.parentFile }
            .first { File(it, "app/src/main").isDirectory }
        return File(root, path).readText()
    }

    @Test
    fun localBookRoutesTxtTocAndContentThroughThePinnedParser() {
        val localBook = source("app/src/main/java/io/legado/app/model/localBook/LocalBook.kt")
        assertTrue(localBook.contains("TextFile.getChapterList(book)"))
        assertTrue(localBook.contains("throw TocEmptyException"))
        assertTrue(localBook.contains("TextFile.getContent(book, chapter)"))
        assertTrue(localBook.contains("TextFile.clear()"))
        assertTrue(localBook.contains("fun getLastModified(book: Book)"))
    }

    @Test
    fun txtParserUsesTheSingleDaoAndPinnedDefaultRulesAsset() {
        val parser = source("app/src/main/java/io/legado/app/model/localBook/TextFile.kt")
        assertTrue(parser.contains("appDb.txtTocRuleDao.enabled"))
        assertTrue(parser.contains("appDb.txtTocRuleDao.insert"))
        assertTrue(parser.contains("defaultData/txtTocRule.json"))
        assertTrue(parser.contains("book.getSplitLongChapter()"))
        assertTrue(parser.contains("book.toReplaceBook()"))
    }
}
