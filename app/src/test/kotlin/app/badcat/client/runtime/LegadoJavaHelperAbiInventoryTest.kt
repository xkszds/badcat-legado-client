package app.badcat.client.runtime

import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import io.legado.app.help.http.StrResponse
import io.legado.app.utils.JsURL
import io.legado.app.help.crypto.AsymmetricCrypto
import io.legado.app.help.crypto.Sign
import io.legado.app.help.crypto.SymmetricCryptoAndroid
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * Freezes source bridge methods, replacement-script Java helpers and crypto-adapter declarations visible to imported Legado source scripts.
 * Crypto adapters inherit the pinned Hutool 5.8.22 public API; only their local overrides are listed here.
 * Update the resource only with an explicit upstream-compatibility rationale.
 */
class LegadoJavaHelperAbiInventoryTest {
    @Test
    fun exposedHelperMethodsMatchFrozenJvmManifest() {
        val exposedTypes = listOf(
            RhinoSafeSourceJavaExtensions::class.java,
            LegadoRegexJsExtensions::class.java,
            RhinoSourceCookieExtensions::class.java,
            RhinoSourceLoginExtensions::class.java,
            RhinoSourceCacheExtensions::class.java,
            StrResponse::class.java,
            JsURL::class.java,
            AsymmetricCrypto::class.java,
            Sign::class.java,
            SymmetricCryptoAndroid::class.java,
            LegadoSourceElement::class.java,
            LegadoSourceElementList::class.java,
        )
        val cryptoAdapterTypes = setOf(
            AsymmetricCrypto::class.java,
            Sign::class.java,
            SymmetricCryptoAndroid::class.java,
        )
        val actual = exposedTypes.flatMap { type ->
            (if (type in cryptoAdapterTypes) type.declaredMethods.asSequence() else type.methods.asSequence())
                .filter { it.declaringClass != Any::class.java }
                .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && !it.isBridge && !Modifier.isStatic(it.modifiers) }
                .map { method ->
                    val parameters = method.parameterTypes.joinToString(",") { it.canonicalName ?: it.name }
                    val result = method.returnType.canonicalName ?: method.returnType.name
                    "${type.name}#${method.name}($parameters):$result"
                }.toList()
        }.sorted()
        val expected = javaClass.getResourceAsStream("/legado-java-helper-abi.txt")
            ?.bufferedReader()
            ?.useLines { sequence -> sequence.filter { it.isNotBlank() && !it.startsWith("#") }.toList().sorted() }
            ?: error("Missing frozen Legado Java helper ABI manifest resource")
        assertEquals(expected, actual)
    }
}
