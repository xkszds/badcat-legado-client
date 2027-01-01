package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceChapterImageLongPressContractTest {
    @Test
    fun nativeCanvasLongPressRoutesImageActionsIntoTheLiveReaderActivity() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val longPress = reader.substringAfter("private fun beginTextSelection(")
            .substringBefore("private fun extendTextSelection(")
        assertTrue(longPress.indexOf("imageColumnAt(x, y)") < longPress.indexOf("textHitAt(x, y)"))
        assertTrue(longPress.contains("onImageLongPress?.invoke(image)"))
        assertTrue(activity.contains("onImageLongPress = { column ->"))
        assertTrue(activity.contains("showNativeReaderImageActions(column)"))
        assertTrue(activity.contains("?: clickAnchor.imageClickScript"))
        assertTrue(activity.contains("showNativeReaderImagePreview(column)"))
        val actions = activity.substringAfter("private fun showNativeReaderImageActions(")
            .substringBefore("private fun chooseNativeReaderImageFolder(")
        assertTrue(actions.contains("查看图片"))
        assertTrue(actions.contains("刷新图片"))
        assertTrue(actions.contains("保存图片"))
        assertTrue(actions.contains("阅读菜单"))
        assertTrue(actions.contains("选择保存目录"))
    }

    @Test
    fun nativeImagePreviewUsesFullLegadoExpressionThroughBookScopedImageProvider() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val preview = File("src/main/java/app/badcat/client/ReaderImagePreview.kt").readText()
        val imageProvider = File("src/main/java/io/legado/app/model/ImageProvider.kt").readText()
        val bookHelp = File("src/main/java/io/legado/app/help/book/BookHelp.kt").readText()
        val helper = activity.substringAfter("private fun showNativeReaderImagePreview(")
            .substringBefore("private fun showNativeReaderImageActions(")

        assertTrue(activity.contains("showNativeReaderImagePreview(column)"))
        assertTrue(helper.contains("ImageProvider.cacheImage(book, sourceExpression, source)"))
        assertTrue(helper.contains("ReaderImagePreview.showFile"))
        assertTrue(helper.contains("book.origin != expectedSourceId"))
        assertTrue(helper.contains("currentChapterUrl != expectedChapterUrl"))
        assertTrue(preview.contains("fun showFile("))
        assertTrue(preview.contains("Glide.with(activity).load(model)"))
        assertTrue(imageProvider.contains("val vFile = BookHelp.getImage(book, src)"))
        assertTrue(imageProvider.contains("BookHelp.saveImage(bookSource, book, src)"))
        assertTrue(bookHelp.contains("AnalyzeUrl(src, source = bookSource, coroutineContext = context).getByteArrayAwait()"))
        assertTrue(File("src/main/java/io/legado/app/utils/UrlUtil.kt").readText()
            .contains("""value.replace(Regex(",\\s*\\{.*$"), "")"""))
    }

    @Test
    fun nativeImageRefreshAndSaveUseBookScopedSourceAwareCachesAndFolderContract() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val save = activity.substringAfter("private fun saveNativeReaderImageToFolder(")
            .substringBefore("private fun refreshNativeReaderImage(")
        val refresh = activity.substringAfter("private fun refreshNativeReaderImage(")
            .substringBefore("private fun executeImageClickScript(")
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(activity.contains("registerForActivityResult(HandleFileContract())"))
        assertTrue(activity.contains("ACache.get().put(AppConst.imagePathKey, uri.toString())"))
        assertTrue(save.contains("ImageProvider.cacheImage(book, sourceExpression, source)"))
        assertTrue(save.contains("FileDoc.fromDir(folderUri).createFileIfNotExist(fileName)"))
        assertTrue(save.contains("target.openOutputStream().getOrThrow()"))
        assertTrue(save.contains("chapter.url != expectedChapterUrl"))
        assertTrue(save.contains("readerImageSaveGeneration"))
        assertTrue(refresh.contains("ImageProvider.clearImage(book, sourceExpression)"))
        assertTrue(refresh.contains("pageReaderView.refreshVisibleImages()"))
        assertTrue(reader.contains("clearImageRequests()"))
        assertTrue(reader.contains("requestVisiblePageImages()"))
        assertTrue(activity.contains("readerImageRefreshJob?.cancel()"))
        assertTrue(activity.contains("readerImageSaveJob?.cancel()"))
    }
}
