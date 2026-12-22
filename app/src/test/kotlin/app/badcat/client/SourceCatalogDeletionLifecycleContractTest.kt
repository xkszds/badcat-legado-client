package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceCatalogDeletionLifecycleContractTest {

    @Test
    fun catalogDeleteUsesTheSharedSourceLifecycleOwner() {
        val activity = File("src/main/java/app/badcat/client/SourceCatalogActivity.kt").readText()
        val sourceHelp = File("src/main/java/io/legado/app/help/source/SourceHelp.kt").readText()
        val runtime = File("src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt").readText()

        assertTrue(activity.contains("SourceHelp.deleteBookSource(source.id)"))
        assertTrue(activity.contains("withContext(Dispatchers.IO)"))
        assertFalse(activity.contains("catalog.remove(source.id)"))
        assertTrue(sourceHelp.contains("fun deleteBookSource(key: String): Boolean"))
        assertTrue(sourceHelp.contains("RhinoSourceRuntimeRegistry.clearSourceStateBlocking(key)"))
        assertTrue(sourceHelp.contains("clearSharedGlobalStateBySourceKey(BookSource::class.java, key)"))
        assertTrue(sourceHelp.contains("SharedPreferencesSourceScriptKeyValueStore(appCtx).clearSource(key)"))
        assertTrue(sourceHelp.contains("SharedPreferencesSourceLoginSessionStore(appCtx).clearSource(key)"))
        assertTrue(runtime.contains("sourceLoginSessionStore.clearSource(sourceId)"))
    }

    @Test
    fun clearingOneSourceLoginUsesPinnedDomainWideCookieRemoval() {
        val activity = File("src/main/java/app/badcat/client/SourceCatalogActivity.kt").readText()

        assertTrue(activity.contains("SharedPreferencesSourceLoginSessionStore(applicationContext).clearSource(source.id)"))
        assertTrue(activity.contains("SharedPreferencesSourceCookieJarOwner.get(applicationContext).removeForUrl(source.baseUrl)"))
        assertFalse(activity.contains("SharedPreferencesSourceCookieJar(applicationContext"))
        assertFalse(activity.contains("CookieStore.clear()"))
        assertTrue(activity.contains("同域名其他书源也会受到影响"))
    }

    @Test
    fun clearingLoginUsesTheSingletonCookieOwnerAndPinnedDomainWideRemoval() {
        val activity = File("src/main/java/app/badcat/client/SourceCatalogActivity.kt").readText()

        assertTrue(activity.contains("SharedPreferencesSourceLoginSessionStore(applicationContext).clearSource(source.id)"))
        assertTrue(activity.contains("SharedPreferencesSourceCookieJarOwner.get(applicationContext).removeForUrl(source.baseUrl)"))
        assertFalse(activity.contains("SharedPreferencesSourceCookieJar(applicationContext"))
        assertTrue(activity.contains("同域名其他书源也会受到影响"))
        assertTrue(activity.contains("同域名共享 HTTP Cookie 已清除"))
    }

    @Test
    fun missingBookSourceDoesNotInvalidateUnrelatedRuntimeState() {
        val sourceHelp = File("src/main/java/io/legado/app/help/source/SourceHelp.kt").readText()
        assertTrue(sourceHelp.contains("val removedCount = runCatalog { catalog.removeAll(sourceKeys) }"))
        assertTrue(sourceHelp.contains("if (removedCount == 0) return 0"))
        assertTrue(sourceHelp.contains("deleteBookSourceKeys(listOf(key)) > 0"))
    }
}
