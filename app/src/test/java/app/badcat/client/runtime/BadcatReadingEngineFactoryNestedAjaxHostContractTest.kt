package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BadcatReadingEngineFactoryNestedAjaxHostContractTest {
    @Test
    fun productionReadingEngineCompositionRootInjectsTheSameNestedAjaxHostFactory() {
        val source = File("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt")
            .readText()
        val gateway = File("src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt")
            .readText()

        assertTrue(source.contains("sourceAjax = javaAjaxAdapter::execute"))
        assertTrue(source.contains("sourceAjaxHostCall = createLegadoJavaAjaxHostCall(javaAjaxAdapter)"))
        assertTrue(gateway.contains("sourceAjaxHostCall = createLegadoJavaAjaxHostCall(javaAjaxAdapter)"))
    }
}
