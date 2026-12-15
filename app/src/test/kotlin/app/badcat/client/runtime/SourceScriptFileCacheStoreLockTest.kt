package app.badcat.client.runtime

import java.io.File
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class SourceScriptFileCacheStoreLockTest {
    @Test
    fun cacheDirectoryLockIsSharedAcrossInstancesAndSeparatedForShareJs() {
        val cacheDirectory = File(System.getProperty("java.io.tmpdir"), "badcat-acache")
        val sameDirectory = File(cacheDirectory, ".")
        val shareJsDirectory = File(cacheDirectory.parentFile, "shareJs")

        assertSame(aCacheDirectoryLock(cacheDirectory), aCacheDirectoryLock(sameDirectory))
        assertNotSame(aCacheDirectoryLock(cacheDirectory), aCacheDirectoryLock(shareJsDirectory))
        assertSame(aCacheDirectoryLruManager(cacheDirectory), aCacheDirectoryLruManager(sameDirectory))
        assertNotSame(aCacheDirectoryLruManager(cacheDirectory), aCacheDirectoryLruManager(shareJsDirectory))
    }
}
