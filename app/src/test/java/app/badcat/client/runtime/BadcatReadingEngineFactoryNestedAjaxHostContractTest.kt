package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class BadcatReadingEngineFactoryNestedAjaxHostContractTest {
    @Test
    fun productionReadingEngineCompositionRootInjectsTheSameNestedAjaxHostFactory() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()
        val gateway = projectFile("src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt")
            .readText()

        assertTrue(source.contains("createLegadoJavaAjaxRequestAdapter(durableRequestClient, requestRateLimiter)"))
        assertTrue(gateway.contains("createLegadoJavaAjaxRequestAdapter(client, requestRateLimiter)"))
        assertTrue(source.contains("sourceAjax = javaAjaxAdapter::execute"))
        assertTrue(source.contains("sourceAjaxWithTimeout = { source, baseUrl, urlAndOptions, timeoutMillis ->"))
        assertTrue(gateway.contains("sourceAjaxWithTimeout = { source, baseUrl, urlAndOptions, timeoutMillis ->"))
        assertTrue(source.contains("javaAjaxAdapter.execute(source, baseUrl, urlAndOptions, timeoutMillis)"))
        assertTrue(gateway.contains("javaAjaxAdapter.execute(source, baseUrl, urlAndOptions, timeoutMillis)"))
        assertFalse(source.contains("sourceAjaxHostCall = createLegadoJavaAjaxHostCall(javaAjaxAdapter)"))
        assertFalse(gateway.contains("sourceAjaxHostCall = createLegadoJavaAjaxHostCall(javaAjaxAdapter)"))
    }

    @Test
    fun productionTocPaginationUsesPinnedLegadoThreadCount() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()

        assertTrue(source.contains(
            "maxConcurrentPages = io.legado.app.help.config.AppConfig.threadCount.coerceAtLeast(1)",
        ))
    }

    @Test
    fun nestedWebViewUsesPinnedSourceKeyForItsConsoleTag() {
        val adapter = projectFile(
            "src/main/java/app/badcat/client/runtime/LegadoJavaAjaxRequestAdapter.kt",
        ).readText()

        assertEquals(2, Regex("tag = activeSource.getKey\\(\\)").findAll(adapter).count())
        assertFalse(adapter.contains("tag = activeSource.getTag()"))
    }

    @Test
    fun nestedWebViewRetainsPinnedDefaultTimeoutInsteadOfAnalyzeUrlReadTimeout() {
        val adapter = projectFile(
            "src/main/java/app/badcat/client/runtime/LegadoJavaAjaxRequestAdapter.kt",
        ).readText()

        assertFalse(adapter.contains("timeout = prepared.request.timeoutMillis"))
    }

    @Test
    fun replacingEngineAlwaysReplacesOrRetiresTheGlobalRhinoTaskRuntime() {
        val factory = projectFile(
            "src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt",
        ).readText()
        val registry = projectFile(
            "src/main/java/app/badcat/client/BadcatReadingEngineRegistry.kt",
        ).readText()

        assertTrue(registry.contains(
            "fun installTaskScriptRuntime(runtime: app.badcat.client.runtime.RhinoSourceScriptRuntime?)",
        ))
        assertTrue(factory.contains(
            "val taskScriptRuntime = activeScriptRuntime as? RhinoSourceScriptRuntime",
        ))
        assertTrue(factory.contains(
            "BadcatReadingEngineRegistry.installTaskScriptRuntime(taskScriptRuntime)",
        ))
        assertFalse(factory.contains("taskScriptRuntime?.let"))
        assertTrue(factory.indexOf("taskScriptRuntime?.installDefaultCacheManagerBackend()") <
            factory.indexOf("BadcatReadingEngineRegistry.installTaskScriptRuntime(taskScriptRuntime)"))
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
