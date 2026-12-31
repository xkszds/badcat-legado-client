package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class BadcatReadingEngineFactoryNestedAjaxHostContractTest {
    @Test
    fun cachedFactoryReassertsCookieStoreOwnerBeforeReturningItsEngine() {
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()
        assertTrue(factory.contains(
            "private val sourceCookieJar: SharedPreferencesSourceCookieJar\n        get() = SharedPreferencesSourceCookieJarOwner.get(context.applicationContext)",
        ))
        val create = factory.substringAfter("@Synchronized\n    fun create(): ReadingEngine")
        assertTrue(create.indexOf("val cookieJar = sourceCookieJar") >= 0)
        assertTrue(create.indexOf("val cookieJar = sourceCookieJar") <
            create.indexOf("createdEngine?.let { return it }"))
    }

    @Test
    fun cachedRuntimeBootstrapFactoryReassertsOwnerBeforeReturningHostServices() {
        val bootstrap = projectFile("src/main/java/app/badcat/client/BadcatApplication.kt").readText()
        val factory = bootstrap.substringAfter("fun factory(context: Context): BadcatReadingEngineFactory")
        assertTrue(factory.contains(
            "installedFactory?.let {\n            // Re-enter the factory's owner-binding path before exposing cached host services.\n            it.create()\n            return it\n        }",
        ))
        assertTrue(factory.contains("installedFactory?.also { it.create() }"))
    }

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


    @Test
    fun factoryCachesOneEngineAndRetainsTheRuntimeUsedByLoginUi() {
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()
        assertTrue(factory.contains("@Synchronized\n    fun create(): ReadingEngine"))
        assertTrue(factory.contains("createdEngine?.let { return it }"))
        assertTrue(factory.contains("createdEngine = readingEngine"))
        assertTrue(factory.contains("activeSourceScriptRuntime = activeScriptRuntime"))
        assertTrue(factory.contains("fun loginUiService(): LegadoSourceLoginUiV2Service"))
        assertTrue(factory.contains("return LegadoSourceLoginUiV2Service(runtime)"))
    }

    @Test
    fun androidRuntimeBootstrapOwnsOneFactoryAndAllProductionEntrypointsBorrowIt() {
        val bootstrap = projectFile("src/main/java/app/badcat/client/BadcatApplication.kt").readText()
        assertTrue(bootstrap.contains("private var installedFactory: BadcatReadingEngineFactory? = null"))
        assertTrue(bootstrap.contains("fun factory(context: Context): BadcatReadingEngineFactory"))
        assertTrue(bootstrap.contains("fun engine(context: Context): app.badcat.engine.ReadingEngine"))
        assertTrue(bootstrap.contains("installedFactory?.also { it.create() } ?: run {"))
        val productionPaths = listOf(
            "src/main/java/app/badcat/client/SourceBookActivity.kt",
            "src/main/java/app/badcat/client/SourceSearchActivity.kt",
            "src/main/java/app/badcat/client/SourceCatalogActivity.kt",
            "src/main/java/app/badcat/client/FavoritesActivity.kt",
            "src/main/java/app/badcat/client/BadcatPurificationActivity.kt",
            "src/main/java/app/badcat/client/ReadRecordCoverCache.kt",
            "src/main/java/io/legado/app/ui/association/OnLineImportViewModel.kt",
            "src/main/java/io/legado/app/ui/association/AddToBookshelfDialog.kt",
        )
        productionPaths.forEach { path ->
            val source = projectFile(path).readText()
            assertFalse("$path must not construct a second engine factory",
                source.contains("BadcatReadingEngineFactory("))
        }
        val catalog = projectFile("src/main/java/app/badcat/client/SourceCatalogActivity.kt").readText()
        assertTrue(catalog.contains("BadcatRuntimeBootstrap.factory(applicationContext).loginUiService()"))
        assertTrue(catalog.contains("BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog()"))
    }

    @Test
    fun loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceLoginUiV2Activity.kt")
            .readText()
        assertTrue(activity.contains("BadcatRuntimeBootstrap.factory(applicationContext)"))
        assertTrue(activity.contains("hostFactory.loginUiService()"))
        assertTrue(activity.contains("hostFactory.sourceCatalog().all()"))
        assertFalse(activity.contains("RhinoSourceScriptRuntime("))
        assertFalse(activity.contains("FileBookSourceCatalog(applicationContext).all()"))
    }

    @Test
    fun onlineBookSourceImportReusesApplicationHostCatalog() {
        val activity = projectFile(
            "src/main/java/io/legado/app/ui/association/OnLineImportActivity.kt",
        ).readText()
        assertTrue(activity.contains(
            "BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog().importJson(json)",
        ))
        assertFalse(activity.contains("FileBookSourceCatalog(applicationContext).importJson(json)"))
    }

    @Test
    fun legadoSourceHelpersBorrowTheApplicationHostCatalog() {
        val sourceHelp = projectFile("src/main/java/io/legado/app/help/source/SourceHelp.kt").readText()
        assertTrue(sourceHelp.contains(
            "BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()",
        ))
        assertFalse(sourceHelp.contains("FileBookSourceCatalog(appCtx)"))

        val sourceConfig = projectFile("src/main/java/io/legado/app/help/config/SourceConfig.kt").readText()
        assertTrue(sourceConfig.contains(
            "BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()",
        ))
        assertFalse(sourceConfig.contains("FileBookSourceCatalog(appCtx)"))
    }

    @Test
    fun productionCompositionSharesOneRequestAndScriptContextAcrossEngineStages() {
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()
        val graph = factory.substringAfter("val readingEngine = SourceReadingEngine(")
            .substringBefore("BadcatReadingEngineRegistry.install(readingEngine)")
        assertTrue(graph.contains("searchService = SourceSearchService(\n                gateway"))
        assertTrue(graph.contains("detailService = SourceBookDetailService(gateway, scriptRuntime = activeScriptRuntime)"))
        assertTrue(graph.contains("tocService = SourceTocService(\n                gateway,\n                scriptRuntime = activeScriptRuntime"))
        assertTrue(graph.contains("contentService = SourceChapterContentService(\n                http = gateway"))
        assertTrue(graph.contains("bookContentProcessor = LegadoBookContentProcessor()"))
        assertTrue(graph.contains("cache = FileChapterContentCache(context.applicationContext)"))
        assertTrue(graph.contains("coverGateway = gateway"))
        assertTrue(graph.contains("coverScriptRuntime = activeScriptRuntime"))
        assertEquals(2, Regex("initialTocResponseStore = initialTocResponseStore").findAll(graph).count())
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
