package io.legado.app.help.glide

import com.bumptech.glide.load.data.DataFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException

class FilePathLoaderTest {

    @Test
    fun existingFileIsReturnedAsLocalData() {
        val file = File.createTempFile("legado-glide-path", ".img")
        try {
            var loaded: File? = null
            var failure: Exception? = null
            FilePathLoader.FilePathFetcher(file.absolutePath).loadData(
                com.bumptech.glide.Priority.NORMAL,
                object : DataFetcher.DataCallback<File> {
                    override fun onDataReady(data: File?) {
                        loaded = data
                    }

                    override fun onLoadFailed(e: Exception) {
                        failure = e
                    }
                },
            )
            assertEquals(null, failure)
            assertEquals(file, loaded)
        } finally {
            file.delete()
        }
    }

    @Test
    fun missingPathReturnsAnIOException() {
        var failure: Exception? = null
        FilePathLoader.FilePathFetcher("/badcat/nonexistent/glide-file").loadData(
            com.bumptech.glide.Priority.NORMAL,
            object : DataFetcher.DataCallback<File> {
                override fun onDataReady(data: File?) = fail("missing file must not load")

                override fun onLoadFailed(e: Exception) {
                    failure = e
                }
            },
        )
        if (failure !is IOException) fail("Expected IOException, got $failure")
    }
}
