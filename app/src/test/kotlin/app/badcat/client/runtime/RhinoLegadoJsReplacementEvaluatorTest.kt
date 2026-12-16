package app.badcat.client.runtime

import app.badcat.engine.LegadoJsReplacementContext
import app.badcat.engine.LegadoJsReplacementSession
import app.badcat.engine.LegadoRegexTimeoutException
import app.badcat.engine.LegadoReplacementBookContext
import app.badcat.engine.LegadoReplacementChapterContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class RhinoLegadoJsReplacementEvaluatorTest {
    private fun evaluate(
        session: LegadoJsReplacementSession,
        script: String,
        context: LegadoJsReplacementContext,
    ): String = runBlocking { session.evaluate(script, context) }

    private fun context(
        result: String = "123",
        timeout: Long = 1_000,
    ) = LegadoJsReplacementContext(
        ruleId = 17,
        ruleName = "fixture @js",
        result = result,
        timeoutMillisecond = timeout,
        configuredTimeoutMillisecond = timeout,
        book = LegadoReplacementBookContext(
            bookUrl = "https://source.example/book/1",
            origin = "https://source.example/",
            originName = "Fixture Source",
            name = "Fixture Book",
        ),
        chapter = LegadoReplacementChapterContext(
            url = "https://source.example/chapter/1",
            title = "Chapter 1",
            bookUrl = "https://source.example/book/1",
            index = 0,
            baseUrl = "https://source.example/",
        ),
    )

    @Test
    fun evaluatesResultBookAndChapterBindings() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("fixture @js")

        val result = evaluate(session, 
            "book.name + ':' + chapter.title + ':' + result.toUpperCase()",
            context(),
        )

        assertEquals("Fixture Book:Chapter 1:123", result)
    }

    @Test
    fun exposesPinnedSymmetricCryptoFactoryAndLegacyAesHelpers() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("crypto fixture")
        val encoded = evaluate(session, 
            "java.createSymmetricCrypto('AES/ECB/PKCS5Padding', '0123456789abcdef').encryptBase64('hello')",
            context(),
        )
        val decoded = evaluate(session, 
            "java.aesDecodeToString('$encoded', '0123456789abcdef', 'AES/ECB/PKCS5Padding', '')",
            context(),
        )

        assertEquals("hello", decoded)
    }

    @Test
    fun exposesPinnedChineseConversionHelpersFromJsEncodeUtils() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("conversion fixture")

        assertEquals("汉字", evaluate(session, "java.t2s('漢字')", context()))
        assertEquals("漢字", evaluate(session, "java.s2t('汉字')", context()))
    }

    @Test
    fun keepsJavaHelperVariablesAcrossMatchesAndExposesDigestHelpers() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("fixture @js")

        evaluate(session, "java.put('memo', result)", context(result = "stored"))
        val remembered = evaluate(session, "java.get('memo')", context(result = "next"))
        val md5 = evaluate(session, "java.md5Encode('abc')", context())
        val sha224 = evaluate(session, "java.digestHex('abc', 'SHA-224')", context())
        val hmacSha224 = evaluate(session, "java.HMacHex('abc', 'HmacSHA224', 'key')", context())

        assertEquals("stored", remembered)
        assertEquals("900150983cd24fb0d6963f7d28e17f72", md5)
        assertEquals("23097d223405d8228642a477bda255b32aadbce4bda0b3f7e36c9da7", sha224)
        assertEquals("f524670b7e34f31467de0aa96593861cf65117d414fb2d86158d760e", hmacSha224)
    }

    @Test
    fun interruptsInfiniteScriptsWithinRuleTimeout() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("timeout fixture")

        assertThrows(LegadoRegexTimeoutException::class.java) {
            evaluate(session, "while (true) {}", context(timeout = 250))
        }
    }
    @Test
    fun propagatesParentCoroutineCancellationIntoRhino() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("parent cancellation fixture")

        assertThrows(TimeoutCancellationException::class.java) {
            runBlocking {
                withTimeout(250) {
                    session.evaluate("while (true) {}", context(timeout = 5_000))
                }
            }
        }
    }

    @Test
    fun remainsUsableAfterTimedOutScript() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("timeout recovery fixture")

        assertThrows(LegadoRegexTimeoutException::class.java) {
            evaluate(session, "while (true) {}", context(timeout = 250))
        }

        assertEquals("recovered", evaluate(session, "'recovered'", context(timeout = 1_000)))
    }

    @Test
    fun acceptsLargeReplacementScriptsAndBindingsWithoutLocalSizeCaps() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("r".repeat(257))
        val largeScript = " ".repeat(128 * 1024 + 1) + "'accepted'"
        val largeContext = context(result = "x".repeat(64 * 1024 + 1))

        assertEquals("accepted", evaluate(session, largeScript, context()))
        assertEquals("65537", evaluate(session, "result.length", largeContext))
    }

    @Test
    fun blocksJavaRuntimeClassAccess() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("class shutter fixture")

        assertThrows(UnsupportedOperationException::class.java) {
            evaluate(session, "Packages.java.lang.Runtime.getRuntime()", context())
        }
    }


    @Test
    fun blocksDangerousSystemMethodsThroughProtectedJavaWrapper() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("system methods fixture")

        assertThrows(UnsupportedOperationException::class.java) {
            evaluate(session, "Packages.java.lang.System.exit(0)", context())
        }
        assertThrows(UnsupportedOperationException::class.java) {
            evaluate(session, "Packages.java.lang.System.loadLibrary('badcat-test')", context())
        }
    }

    @Test
    fun doesNotShareHelperStateAcrossRuleSessions() {
        val first = RhinoLegadoJsReplacementEvaluator().createSession("first rule")
        val second = RhinoLegadoJsReplacementEvaluator().createSession("second rule")

        evaluate(first, "java.put('privateKey', 'first-only')", context())
        assertEquals("", evaluate(second, "java.get('privateKey')", context()))
    }

    @Test
    fun blocksProtectedClassesThroughPackagesNamespace() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("packages fixture")

        assertThrows(UnsupportedOperationException::class.java) {
            evaluate(session, "new Packages.java.lang.ProcessBuilder()", context())
        }
    }

    @Test
    fun blocksReflectiveClassLookupFromExposedHelper() {
        val session = RhinoLegadoJsReplacementEvaluator().createSession("reflection fixture")

        assertThrows(UnsupportedOperationException::class.java) {
            evaluate(session, "java.getClass().forName('java.lang.Runtime')", context())
        }
    }

}
