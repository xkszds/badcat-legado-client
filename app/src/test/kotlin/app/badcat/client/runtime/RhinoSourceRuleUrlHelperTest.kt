package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RhinoSourceRuleUrlHelperTest {
    @Test
    fun getStringListUrlModeResolvesAndDeduplicatesAgainstRedirectUrl() {
        val rawValues = listOf(
            "chapter/1",
            "/chapter/2",
            "chapter/1",
            "https://cdn.example/chapter/3",
        )
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "rule-url-helper",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringListReader = { rawValues },
        )
        helper.setRedirectUrl("https://reader.example/catalog/list")

        assertEquals(rawValues, helper.getStringList("nextUrls", null, false))
        assertEquals(
            listOf(
                "https://reader.example/catalog/chapter/1",
                "https://reader.example/chapter/2",
                "https://cdn.example/chapter/3",
            ),
            helper.getStringList("nextUrls", null, true),
        )
    }

    @Test
    fun getStringListUrlModeKeepsBlankRuleNullable() {
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "rule-url-helper-empty",
            store = InMemorySourceScriptKeyValueStore,
            ruleStringListReader = { listOf("unused") },
        )
        assertNull(helper.getStringList("", null, true))
    }
    @Test
    fun setRedirectUrlKeepsLastValidUrlWhenNextValueIsInvalidOrDataUrl() {
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "redirect-url-retention",
            store = InMemorySourceScriptKeyValueStore,
        )
        val validUrl = helper.setRedirectUrl("https://reader.example/catalog/list")

        assertEquals(validUrl, helper.setRedirectUrl("://invalid-url"))
        assertEquals(validUrl, helper.setRedirectUrl("data:text/plain,ignored"))
    }

}
