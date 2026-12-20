package app.badcat.client.runtime

import com.script.rhino.RhinoScriptEngine
import io.legado.app.model.SharedJsScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class RhinoSharedJsScopeManagerTest {
    @Test
    fun sharedJsLibScopeIsWeakCachedByLibraryAndRemoveClearsRemoteEntries() {
        var fetchCount = 0
        val manager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { null },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
            remoteJsLibFetcher = {
                fetchCount += 1
                "var remoteHelper = 'loaded';"
            },
        )
        val jsLib = """{"helper":"https://example.test/shared.js"}"""

        val first = manager.getScope(jsLib, null)
        val second = manager.getScope(jsLib, null)

        assertSame(first, second)
        assertEquals(1, fetchCount)
        assertEquals(
            "loaded",
            RhinoScriptEngine.eval("remoteHelper", first!!, null),
        )

        manager.remove(jsLib)
        val afterRemove = manager.getScope(jsLib, null)

        assertNotSame(first, afterRemove)
        assertEquals(2, fetchCount)
    }

    @Test
    fun jsLibScopesAreSharedAcrossRuntimeManagerInstances() {
        var firstFetchCount = 0
        var secondFetchCount = 0
        val jsLib = """{"helper":"https://example.test/cross-runtime-shared.js"}"""
        val firstManager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { null },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
            remoteJsLibFetcher = {
                firstFetchCount++
                "var crossRuntimeHelper = 'shared';"
            },
        )
        val secondManager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { null },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
            remoteJsLibFetcher = {
                secondFetchCount++
                "var crossRuntimeHelper = 'wrong';"
            },
        )

        val first = firstManager.getScope(jsLib, null)
        val second = secondManager.getScope(jsLib, null)

        assertSame(first, second)
        assertEquals(1, firstFetchCount)
        assertEquals(0, secondFetchCount)
        assertEquals("shared", RhinoScriptEngine.eval("crossRuntimeHelper", second!!, null))

        secondManager.remove(jsLib)
        val afterRemove = firstManager.getScope(jsLib, null)
        assertNotSame(first, afterRemove)
        assertEquals(2, firstFetchCount)
    }

    @Test
    fun remoteJsLibMapUsesPinnedGsonKeyOrderAndStringifiesNestedValues() {
        val fetched = mutableListOf<String>()
        val manager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { null },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
            remoteJsLibFetcher = { url ->
                fetched += url
                "var remoteOrder = (typeof remoteOrder === 'undefined' ? '' : remoteOrder + ',') + '$url';"
            },
        )
        val jsLib = """{"zeta":"https://example.test/z.js","nested":{"ignored":true},"empty":null,"alpha":"https://example.test/a.js"}"""

        val scope = manager.getScope(jsLib, null)

        assertEquals(listOf("https://example.test/a.js", "https://example.test/z.js"), fetched)
        assertEquals(
            "https://example.test/a.js,https://example.test/z.js",
            RhinoScriptEngine.eval("remoteOrder", scope!!, null),
        )
    }
    @Test
    fun cryptoScopeIsCachedByOwnerAndThreadAndUsesSecureRandomPatch() {
        val cryptoJs = """
            var CryptoJS = {
                lib: {
                    WordArray: {
                        create: function(words, sigBytes) {
                            return { words: words, sigBytes: sigBytes };
                        }
                    }
                }
            };
        """.trimIndent()
        val manager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { cryptoJs },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
        )
        val owner = Any()
        val first = manager.getCryptoScope(owner, null)
        val sameOwnerSameThread = manager.getCryptoScope(owner, null)

        assertSame(first, sameOwnerSameThread)
        assertEquals(
            4.0,
            RhinoScriptEngine.eval("CryptoJS.lib.WordArray.random(4).sigBytes", first!!, null),
        )

        val secondManager = RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { error("process-global CryptoJS should already be compiled") },
            remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            compatibilityScript = "",
        )
        assertSame(first, secondManager.getCryptoScope(owner, null))

        val otherOwner = manager.getCryptoScope(Any(), null)
        assertNotSame(first, otherOwner)

        var otherThreadScope: com.script.ScriptBindings? = null
        val thread = Thread {
            otherThreadScope = manager.getCryptoScope(owner, null)
        }
        thread.start()
        thread.join()

        assertNotSame(first, otherThreadScope)
    }

    @Test
    fun fixedPackageFacadeUsesFirstInstalledManagerAndRemoveInvalidatesItsScope() {
        RhinoSharedJsScopeRegistry.resetForTests()
        try {
            var firstFetchCount = 0
            var secondFetchCount = 0
            val firstManager = RhinoSharedJsScopeManager(
                cryptoJsTextProvider = { null },
                remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
                compatibilityScript = "",
                remoteJsLibFetcher = {
                    firstFetchCount++
                    "var facadeHelper = 'first';"
                },
            )
            val secondManager = RhinoSharedJsScopeManager(
                cryptoJsTextProvider = { null },
                remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
                compatibilityScript = "",
                remoteJsLibFetcher = {
                    secondFetchCount++
                    "var facadeHelper = 'second';"
                },
            )
            val jsLib = """{"helper":"https://example.test/facade-${System.nanoTime()}.js"}"""
            RhinoSharedJsScopeRegistry.install(firstManager)
            RhinoSharedJsScopeRegistry.install(secondManager)

            val first = SharedJsScope.getScope(jsLib, null)
            assertSame(firstManager.getScope(jsLib, null), first)
            assertEquals(1, firstFetchCount)
            assertEquals(0, secondFetchCount)
            assertEquals("first", RhinoScriptEngine.eval("facadeHelper", first!!, null))

            SharedJsScope.remove(jsLib)
            val afterRemove = SharedJsScope.getScope(jsLib, null)
            assertNotSame(first, afterRemove)
            assertEquals(2, firstFetchCount)
            assertEquals(0, secondFetchCount)
        } finally {
            RhinoSharedJsScopeRegistry.resetForTests()
        }
    }

}
