package app.badcat.client.runtime

import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.help.CacheManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test

class AutoTaskRhinoExecutionBridgeTest {

    @Test
    fun baseSourceTaskExecutionUsesItsRuntimeCacheAndRestoresPreviousBackend() = runBlocking {
        val previous = RhinoSourceCacheExtensions(InMemorySourceScriptKeyValueStore)
        CacheManager.install(previous)
        val taskStore = InMemorySourceScriptKeyValueStore
        val runtime = RhinoSourceScriptRuntime(
            sourceKeyValueStore = taskStore,
            sourceFileCacheStore = InMemorySourceScriptFileCacheStore,
        )
        val source = LegadoBookSource(
            bookSourceUrl = "auto_task:cache-restore-fixture",
            bookSourceName = "AutoTask cache restore fixture",
            jsLib = "function autoTaskSharedHelper() { return 'shared-helper-ready'; }",
        )
        try {
            val result = runtime.evaluateBaseSourceScript(
                source,
                "cache.put('auto-task-cache-fixture', 'task-value'); " +
                    "cache.get('auto-task-cache-fixture') + ':' + autoTaskSharedHelper()",
            )

            assertEquals("task-value:shared-helper-ready", result)
            assertSame("The prior process backend must be restored", previous, CacheManager.currentBackend())
        } finally {
            CacheManager.install(null)
        }
    }

    @Test
    fun factoryCanInstallAColdStartBackendWithoutReplacingAnExistingOwner() {
        val existing = RhinoSourceCacheExtensions(InMemorySourceScriptKeyValueStore)
        CacheManager.install(existing)
        try {
            val runtime = RhinoSourceScriptRuntime()
            runtime.installDefaultCacheManagerBackend()
            assertSame(existing, CacheManager.currentBackend())

            CacheManager.install(null)
            runtime.installDefaultCacheManagerBackend()
            assertNotNull(CacheManager.currentBackend())
        } finally {
            CacheManager.install(null)
        }
    }
}
