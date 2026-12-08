package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegadoUpstreamModelsTest {

    @Test
    fun decodesPinnedBookSourceAndAllRuleStages() {
        val source = LegadoUpstreamBookSource.decode(
            """
            {
              "bookSourceUrl":"https://model.example/",
              "bookSourceName":"模型兼容测试",
              "bookSourceGroup":"测试,模型",
              "bookSourceType":0,
              "bookUrlPattern":"https://model.example/book/.*",
              "customOrder":7,
              "enabled":true,
              "enabledExplore":false,
              "jsLib":"function helper(){}",
              "enabledCookieJar":true,
              "concurrentRate":"1",
              "header":"{\"User-Agent\":\"fixture\"}",
              "loginUrl":"https://model.example/login",
              "loginUi":"[]",
              "loginCheckJs":"true",
              "coverDecodeJs":"decode()",
              "bookSourceComment":"fixture",
              "variableComment":"vars",
              "lastUpdateTime":1760000000000,
              "respondTime":2500,
              "weight":9,
              "exploreUrl":"https://model.example/explore",
              "exploreScreen":"category",
              "ruleExplore":{"bookList":"div.item","name":"h2@text"},
              "searchUrl":"https://model.example/search?q={{key}}",
              "ruleSearch":"{\"checkKeyWord\":\"ok\",\"bookList\":\"div.book\",\"name\":\"h3@text\",\"wordCount\":\".count@text\"}",
              "ruleBookInfo":{"init":"init()","name":"h1@text","canReName":"true","downloadUrls":"a@href"},
              "ruleToc":{"preUpdateJs":"before()","chapterList":"a.chapter","chapterName":"@text","chapterUrl":"@href","formatJs":"format()","isVolume":"volume","isVip":"vip","isPay":"pay","updateTime":"time","nextTocUrl":"next"},
              "ruleContent":{"content":"#content","subContent":".extra","title":"h1@text","nextContentUrl":"next","webJs":"web()","sourceRegex":"regex","replaceRegex":"replace","imageStyle":"FULL","imageDecode":"decode()","payAction":"pay()","callBackJs":"callback()","contentBatch":"batch()","maxBatchSize":12},
              "ruleReview":{"reviewUrl":"reviews","avatarRule":"img@src","enabled":true,"replyContentRule":"p@text"},
              "mainJs":"function search(){}",
              "eventListener":true,
              "customButton":true
            }
            """.trimIndent()
        )

        assertEquals("https://model.example/", source.bookSourceUrl)
        assertEquals("模型兼容测试", source.bookSourceName)
        assertEquals("测试,模型", source.bookSourceGroup)
        assertEquals(7, source.customOrder)
        assertFalse(source.enabledExplore)
        assertEquals(1760000000000L, source.lastUpdateTime)
        assertEquals("div.item", source.ruleExplore?.bookList)
        assertEquals("ok", source.ruleSearch?.checkKeyWord)
        assertEquals("h3@text", source.ruleSearch?.name)
        assertEquals("h1@text", source.ruleBookInfo?.name)
        assertEquals("true", source.ruleBookInfo?.canReName)
        assertEquals("a.chapter", source.ruleToc?.chapterList)
        assertEquals("pay", source.ruleToc?.isPay)
        assertEquals("#content", source.ruleContent?.content)
        assertEquals("batch()", source.ruleContent?.contentBatch)
        assertEquals(12, source.ruleContent?.maxBatchSize)
        assertTrue(source.ruleReview?.enabled == true)
        assertEquals("p@text", source.ruleReview?.replyContentRule)
        assertTrue(source.eventListener)
        assertTrue(source.customButton)
    }

    @Test
    fun keepsUpstreamDefaultsForOmittedFields() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://defaults.example","bookSourceName":"Defaults"}"""
        )
        assertEquals(0, source.bookSourceType)
        assertTrue(source.enabled)
        assertTrue(source.enabledExplore)
        assertEquals(true, source.enabledCookieJar)
        assertEquals(180000L, source.respondTime)
        assertFalse(source.eventListener)
        assertFalse(source.customButton)
    }

    @Test
    fun acceptsLegacyJsonStringRuleObjects() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://legacy-model.example","bookSourceName":"Legacy","ruleSearch":"{\"bookList\":\".book\",\"name\":\"h2@text\"}"}"""
        )
        assertEquals(".book", source.ruleSearch?.bookList)
        assertEquals("h2@text", source.ruleSearch?.name)
    }

    @Test
    fun rejectsMissingUpstreamIdentity() {
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamBookSource.decode("""{"bookSourceName":"missing url"}""")
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"https://missing-name.example"}""")
        }
    }
}
