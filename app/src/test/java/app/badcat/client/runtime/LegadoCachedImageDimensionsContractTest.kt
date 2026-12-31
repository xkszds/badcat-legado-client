package app.badcat.client.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class LegadoCachedImageDimensionsContractTest {
    @Test
    fun pageMeasurementReadsOnlyExistingImageFilesWithoutCachingOrDownloading() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("BookHelp.getImage(book, source)"))
        assertTrue(source.contains("if (file.isFile)"))
        assertTrue(source.contains("BitmapUtils.getImageSize(file.absolutePath)"))
        assertTrue(source.contains("SvgUtils.getSize(file.absolutePath)"))
        assertTrue(source.contains("withContext(Dispatchers.IO)"))
        assertFalse(source.contains("ImageProvider.cacheImage"))
        assertFalse(source.contains("BookHelp.saveImage"))
        assertFalse(source.contains("FileOutputStream"))
        assertTrue(source.contains("else -> null"))
    }

    @Test
    fun uncachedMobiImagesDispatchToBoundedReadOnlyPdbResolver() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()
        assertTrue(source.contains("import io.legado.app.help.book.isMobi"))
        assertTrue(source.contains("book.isMobi -> LegadoMobiImageDimensions.readInfo(book, source)"))
        assertTrue(source.indexOf("book.isEpub ->") < source.indexOf("book.isMobi ->"))
    }

    @Test
    fun uncachedPdfDimensionsUsePageMetadataWithoutRenderingOrCaching() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("book.isPdf -> readPdfPageSize(book, source)?.let { ImageInfo(it, false) }"))
        assertTrue(source.contains("PdfRenderer(fileDescriptor)"))
        assertTrue(source.contains("renderer.openPage(pageIndex).use"))
        assertTrue(source.contains("page.width"))
        assertTrue(source.contains("page.height"))
        assertTrue(source.contains("SystemUtils.screenWidthPx"))
        assertFalse(source.contains("page.render("))
        assertFalse(source.contains("createBitmap("))
        assertFalse(source.contains("FileOutputStream"))
    }


    @Test
    fun uncachedEpubDimensionsUseReadOnlyBoundedZipResources() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("book.isEpub -> readEpubImageInfo(book, source)"))
        assertTrue(source.contains("URLDecoder.decode(source, \"UTF-8\")"))
        assertTrue(source.contains("BookHelp.getBookPFD(book)"))
        assertTrue(source.contains("AndroidZipFile(descriptor, book.originName)"))
        assertTrue(source.contains("entry.size > MAX_EPUB_IMAGE_BYTES"))
        assertTrue(source.contains("readBoundedImageBytes(input, MAX_EPUB_IMAGE_BYTES)"))
        assertTrue(source.contains("if (source == \"cover.jpeg\") return readEpubCoverImageInfo(zip)"))
        assertTrue(source.contains("zip.close()"))
        assertFalse(source.contains("EpubFile.getImage"))
        assertFalse(source.contains("ImageProvider.cacheImage"))
        assertFalse(source.contains("FileOutputStream"))
    }

    @Test
    fun syntheticEpubCoverUsesPinnedOpfCoverResourceWithoutEpubFileOwner() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("if (source == \"cover.jpeg\") return readEpubCoverImageInfo(zip)"))
        assertTrue(source.contains("PackageDocumentReader.read(Resource(packageBytes, packageHref)"))
        assertTrue(source.contains("EpubResourceProvider(ZipFileWrapper(zip))"))
        assertTrue(source.contains("LazyResource(provider, entry.size, entry.name)"))
        assertTrue(source.contains("MAX_EPUB_METADATA_BYTES"))
        assertTrue(source.contains("MAX_EPUB_ENTRY_COUNT"))
        assertTrue(source.contains("if (zip.size() > MAX_EPUB_ENTRY_COUNT) return null"))
        assertTrue(source.contains("coverResource.inputStream.use"))
        assertFalse(source.contains("EpubFile.getImage"))
        assertFalse(source.contains("upBookCover"))
        assertFalse(source.contains("FileOutputStream"))
    }

    @Test
    fun readOnlyArchiveImageMetadataCarriesGifFormatWithTheMeasuredDimensions() {
        val cached = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()
        val mobi = projectFile("src/main/java/app/badcat/client/runtime/LegadoMobiImageDimensions.kt").readText()
        val resolver = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        assertTrue(cached.contains("imageInfo(bytes)"))
        assertTrue(cached.contains("LegadoPageImageFormat.isAnimatedBytes(bytes)"))
        assertTrue(mobi.contains("LegadoPageImageFormat.isAnimatedBytes(imageBytes)"))
        assertTrue(resolver.contains("existingImageInfo = LegadoCachedImageDimensions.readExistingInfo(models.book, source)"))
        assertTrue(resolver.contains("if (existingImageInfo?.isAnimated == true) return null"))
        assertTrue(resolver.contains("if (cachedFileAnimated) return null"))
    }

    @Test
    fun boundedEpubReaderPreservesShortReadsAndRejectsOversizedResources() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5, 6)
        val shortReader = object : ByteArrayInputStream(bytes) {
            override fun read(target: ByteArray, offset: Int, length: Int): Int {
                return super.read(target, offset, minOf(length, 2))
            }
        }
        assertArrayEquals(bytes, LegadoCachedImageDimensions.readBoundedImageBytes(shortReader, bytes.size))
        assertNull(LegadoCachedImageDimensions.readBoundedImageBytes(ByteArrayInputStream(bytes), bytes.size - 1))

        val zeroThenData = object : ByteArrayInputStream(bytes) {
            private var returnZero = true
            override fun read(target: ByteArray, offset: Int, length: Int): Int {
                if (returnZero) {
                    returnZero = false
                    return 0
                }
                return super.read(target, offset, length)
            }
        }
        assertArrayEquals(bytes, LegadoCachedImageDimensions.readBoundedImageBytes(zeroThenData, bytes.size))
    }


    @Test
    fun visibleDataImagesWithUnsupportedFormatsFailClosedBeforeCanvasErrorBitmap() {
        val embedded = listOf(
            "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAAAAAA6fptVAAAACklEQVR4nGNgAAAAAgABSK+kcQAAAABJRU5ErkJggg==",
            "DATA:IMAGE/JPEG;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRofHh0aHBwgJC4nICIsIxwcKDcpLDAxNDQ0Hyc5PTgyPC4zNDL/2wBDAQkJCQwLDBgNDRgyIRwhMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjL/wAARCAABAAEDASIAAhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQAAAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RFRkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSExBhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVFVWV1hZWVpjZGVmZ2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwDi6KKK+ZP3E//Z",
            "data:image/svg+xml,%3Csvg%3E",
        )
        assertFalse(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(embedded.take(2)))
        assertTrue(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(listOf("data:image/svg+xml,%3Csvg%3E")))
        assertFalse(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(
            listOf("https://cdn.example/book-cover.jpg", "epub/image/cover.png", "badcat-inline-svg:0"),
        ))
        assertTrue(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(
            listOf("data:image/png;base64,not-valid-base64"),
        ))

        val hidden = LegadoPageLayoutInputResolver.visibleImageSources(
            titleImageSource = null,
            bodyImageSources = embedded,
            showTitle = true,
            showTitleImage = false,
            enableImage = false,
        )
        assertFalse(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(hidden))

        val visible = LegadoPageLayoutInputResolver.visibleImageSources(
            titleImageSource = null,
            bodyImageSources = embedded,
            showTitle = true,
            showTitleImage = false,
            enableImage = true,
        )
        assertTrue(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(visible))
    }

    @Test
    fun gifUrlsAreRejectedByNativeLayoutAndCachedExtensionlessGifIsDetectedByBytes() {
        assertTrue(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(
            listOf(
                "https://cdn.example/animation.gif",
                "https://cdn.example/image.GIF?token=reader#frame",
                "data:image/gif;base64,not-even-decoded",
            ),
        ))
        assertFalse(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(
            listOf("https://cdn.example/cover.jpg?format=gif"),
        ))

        val file = File.createTempFile("reader-gif-", ".cache")
        try {
            file.writeBytes(byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 0x00))
            assertTrue(LegadoPageImageFormat.isGifFile(file))
            file.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a))
            assertFalse(LegadoPageImageFormat.isGifFile(file))
        } finally {
            file.delete()
        }
    }


    @Test
    fun animatedImageMetadataFlowsThroughArchiveAndRemoteResolverBeforeCanvasPublication() {
        val format = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageImageFormat.kt").readText()
        val dataImage = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageDataImage.kt").readText()
        val cached = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()
        val mobi = projectFile("src/main/java/app/badcat/client/runtime/LegadoMobiImageDimensions.kt").readText()
        val resolver = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        assertTrue(format.contains("private fun isAnimatedPng"))
        assertTrue(format.contains("private fun isAnimatedWebp"))
        assertTrue(format.contains("MAX_HEADER_SCAN_BYTES"))
        assertTrue(dataImage.contains("LegadoPageImageFormat.isAnimatedBytes(payload.bytes)"))
        assertTrue(cached.contains("data class ImageInfo(val size: Size, val isAnimated: Boolean)"))
        assertTrue(cached.contains("LegadoPageImageFormat.isAnimatedBytes(bytes)"))
        assertTrue(mobi.contains("LegadoPageImageFormat.isAnimatedBytes(imageBytes)"))
        assertTrue(resolver.contains("LegadoPageImageFormat.isAnimatedSource(it)"))
        assertTrue(resolver.contains("existingImageInfo?.isAnimated == true"))
        assertTrue(resolver.contains("LegadoPageImageFormat.isAnimatedFile(BookHelp.getImage(models.book, source))"))
        assertTrue(resolver.contains("if (cachedFileAnimated) return null"))
    }

    @Test
    fun cachedGifSignatureIsCheckedAfterDimensionResolutionBeforeCanvasSizePublication() {
        val resolver = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        val measured = resolver.indexOf("val measured = try")
        val gifProbe = resolver.indexOf("LegadoPageImageFormat.isAnimatedFile(BookHelp.getImage(models.book, source))")
        val publishSize = resolver.indexOf("snapshotImageSize(measured)?.let { sizes[source] = it }")
        assertTrue(measured >= 0)
        assertTrue(gifProbe > measured)
        assertTrue(publishSize > gifProbe)
        assertTrue(resolver.contains("withContext(Dispatchers.IO)"))
        assertTrue(resolver.indexOf("if (!isRequestCurrent()) return null", gifProbe) > gifProbe)
        assertTrue(resolver.contains("import io.legado.app.help.book.isPdf"))
    }

    @Test
    fun unsupportedImageSourceGateRunsBeforePinnedImageProviderDimensionRequests() {
        val resolver = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        val unsupportedGate = resolver.indexOf("if (containsUnsupportedNativeImageSource(requestedImageSources)) return null")
        val imageProvider = resolver.indexOf("ImageProvider.getImageSize(models.book, source, requestSource)")
        assertTrue(unsupportedGate >= 0)
        assertTrue(imageProvider > unsupportedGate)
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
