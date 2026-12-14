package app.badcat.client.runtime

import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * Freezes the exact public instance-method ABI visible to imported Legado source scripts.
 * Update the resource only with an explicit upstream-compatibility rationale.
 */
class LegadoJavaHelperAbiInventoryTest {
    @Test
    fun exposedHelperMethodsMatchFrozenJvmManifest() {
        val exposedTypes = listOf(
            RhinoSafeSourceJavaExtensions::class.java,
            RhinoSourceCookieExtensions::class.java,
            RhinoSourceLoginExtensions::class.java,
            RhinoSourceCacheExtensions::class.java,
            RhinoSourceHttpResponse::class.java,
            RhinoSourceErrorBody::class.java,
            RhinoSourceRawResponse::class.java,
            RhinoSourceRawRequest::class.java,
            RhinoLegadoUrl::class.java,
            RhinoLegadoSymmetricCrypto::class.java,
            LegadoSourceElement::class.java,
            LegadoSourceElementList::class.java,
        )
        val actual = exposedTypes.flatMap { type ->
            type.methods.asSequence()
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
