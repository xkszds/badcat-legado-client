package app.badcat.engine

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LegadoBookSourceCodecTest {

    @Test
    fun toEngineSourcePreservesCustomOrderAlongsideBookUrlPattern() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://reader.example/","bookSourceName":"Fixture",
                "bookUrlPattern":"https://reader\\.example/book/\\d+$","customOrder":23}""",
        ).single()
        val engineSource = source.toEngineSource()
        assertEquals("https://reader\\.example/book/\\d+$", engineSource.bookUrlPattern)
        assertEquals(23, engineSource.customOrder)
    }

    @Test
    fun carriesBookUrlPatternIntoEngineSource() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://reader.example/","bookSourceName":"Fixture",
                "bookUrlPattern":"https://reader\\.example/book/\\d+$"}""",
        ).single()

        assertEquals(
            "https://reader\\.example/book/\\d+$",
            source.toEngineSource().bookUrlPattern,
        )
    }

    @Test
    fun decodesUtf8WithoutCorruptingChineseSourceNames() {
        val json = """{"bookSourceUrl":"https://utf8.example","bookSourceName":"雪猫书源"}"""
        val decoded = LegadoBookSourceCodec.decodeUtf8ToString(json.toByteArray(Charsets.UTF_8))
        assertEquals("雪猫书源", LegadoBookSourceCodec.decode(decoded).single().name)
    }

    @Test
    fun rejectsMalformedUtf8AndOversizedDocuments() {
        assertFailsWith<java.nio.charset.CharacterCodingException> {
            LegadoBookSourceCodec.decodeUtf8ToString(byteArrayOf(0xC3.toByte(), 0x28))
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decodeUtf8ToString(
                ByteArray(LegadoBookSourceCodec.MAX_IMPORT_BYTES + 1)
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(" ".repeat(LegadoBookSourceCodec.MAX_IMPORT_BYTES + 1))
        }
        // Character count is below 5 MiB, but UTF-8 byte count is above it.
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode("雪".repeat(LegadoBookSourceCodec.MAX_IMPORT_BYTES / 2))
        }
    }

    @Test
    fun decodesSingleSourceAndKeepsUnknownRuleFields() {
        val input = """
            {
              "bookSourceUrl": "https://reader.example/",
              "bookSourceName": "Example source",
              "bookSourceGroup": "test",
              "bookSourceType": 0,
              "enabled": true,
              "enabledExplore": false,
              "enabledCookieJar": true,
              "header": "{\"User-Agent\":\"fixture\"}",
              "jsLib": "https://reader.example/lib.js",
              "loginUrl": "https://reader.example/login",
              "loginUi": "{\"version\":2}",
              "loginCheckJs": "typeof login === 'function'",
              "exploreUrl": "https://reader.example/explore",
              "searchUrl": "https://reader.example/search?q={{key}}",
              "ruleExplore": {"bookList": "div.explore"},
              "ruleSearch": {"bookList": "div.book", "name": "h3@text", "rawJson": {"wireFuture": true}},
              "ruleBookInfo": {"name": "h1@text"},
              "ruleToc": {"chapterList": "a.chapter"},
              "ruleContent": {"content": "#content"},
              "mainJs": "function search() { return []; }",
              "futureField": {"keep": true}
            }
        """.trimIndent()

        val source = LegadoBookSourceCodec.decode(input).single()
        assertEquals(input, source.rawJson)
        assertEquals("https://reader.example/", source.sourceId)
        assertEquals("Example source", source.name)
        assertEquals("test", source.group)
        assertTrue(source.enabled)
        val engineSource = source.toEngineSource()
        assertEquals(source.sourceId, engineSource.id)
        assertEquals(source.name, engineSource.name)
        assertEquals(source.group, engineSource.group)
        assertEquals(source.rawJson, engineSource.rawJson)
        assertFalse(engineSource.enabledExplore)
        assertEquals(true, engineSource.enabledCookieJar)
        assertEquals("https://reader.example/search?q={{key}}", engineSource.searchUrl)
        assertEquals("https://reader.example/explore", engineSource.exploreUrl)
        assertEquals("https://reader.example/login", engineSource.loginUrl)
        assertEquals("{\"version\":2}", engineSource.loginUi)
        assertEquals("typeof login === 'function'", engineSource.loginCheckJs)
        assertEquals("https://reader.example/lib.js", engineSource.jsLib)
        assertEquals("function search() { return []; }", engineSource.mainJs)
        val searchRuleWire = JsonParser.parseString(engineSource.ruleSearchJson!!).asJsonObject
        assertTrue(searchRuleWire.getAsJsonObject("rawJson").get("wireFuture").asBoolean)
        assertTrue(engineSource.ruleContentJson!!.contains("#content"))

        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(source)))
            .asJsonArray.single().asJsonObject
        assertEquals("https://reader.example/search?q={{key}}", exported.get("searchUrl").asString)
        assertEquals("function search() { return []; }", exported.get("mainJs").asString)
        assertTrue(exported.getAsJsonObject("futureField").get("keep").asBoolean)
    }

    @Test
    fun decodesArrayAndUsesUpstreamDefaults() {
        val input = """
            [
              {"bookSourceUrl":"https://a.example","bookSourceName":"A"},
              {"bookSourceUrl":"https://b.example","bookSourceName":"B","enabled":false,"bookSourceType":4}
            ]
        """.trimIndent()

        val sources = LegadoBookSourceCodec.decode(input)
        assertEquals(2, sources.size)
        assertTrue(sources[0].enabled)
        assertEquals(0, sources[0].sourceType)
        assertEquals(true, sources[0].toEngineSource().enabledCookieJar)
        assertFalse(sources[1].enabled)
        assertEquals(4, sources[1].sourceType)
    }

    @Test
    fun decodesArrayAndPreservesEachOriginalSourceJsonSlice() {
        val first = """
            {
              "bookSourceUrl" : "https://slice-a.example",
              "bookSourceName" : "A",
              "header" : "{\"X-Value\":\"a,b}[]\\\"c\"}",
              "future" : { "decimal" : 3.00 }
            }
        """.trimIndent()
        val second = """
            {
                "bookSourceUrl" : "https://slice-b.example",
                "bookSourceName" : "B",
                "future" : [ 1, 2, { "value" : "x\\\\y" } ]
            }
        """.trimIndent()
        val input = "[\n$first,\n$second\n]"

        val decoded = LegadoBookSourceCodec.decode(input)

        assertEquals(2, decoded.size)
        assertEquals(first, decoded[0].rawJson)
        assertEquals(second, decoded[1].rawJson)
        assertEquals(first, decoded[0].toEngineSource().rawJson)
        assertEquals(second, decoded[1].toEngineSource().rawJson)

        val reimported = LegadoBookSourceCodec.decode(LegadoBookSourceCodec.encode(decoded))
        assertEquals(first, reimported[0].rawJson)
        assertEquals(second, reimported[1].rawJson)
    }

    @Test
    fun changingEnabledFlagPreservesUnknownFieldsAndRules() {
        val originalRaw = """
            {
              "bookSourceUrl" : "https://toggle.example",
              "bookSourceName" : "Toggle",
              "enabled" : true,
              "future" : { "x" : 7 },
              "ruleSearch" : { "bookList" : "main" }
            }
        """.trimIndent()
        val original = LegadoBookSourceCodec.decode(originalRaw).single()
        assertEquals(originalRaw, original.rawJson)
        assertEquals(
            originalRaw,
            LegadoBookSourceCodec.withEnabled(original, true).rawJson
        )

        val disabled = LegadoBookSourceCodec.withEnabled(original, false)
        assertFalse(disabled.enabled)
        val exported = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(disabled))
        ).asJsonArray.single().asJsonObject
        assertFalse(exported.get("enabled").asBoolean)
        assertEquals(7, exported.getAsJsonObject("future").get("x").asInt)
        assertEquals("main", exported.getAsJsonObject("ruleSearch").get("bookList").asString)
    }


    @Test
    fun projectsAllPinnedBookSourceMetadataAndReviewRuleWithoutDroppingRawFields() {
        val input = """{"bookSourceUrl":"https://full-model.example","bookSourceName":"Full model","bookUrlPattern":"/book/.*","customOrder":17,"enabledCookieJar":null,"concurrentRate":"2","coverDecodeJs":"decodeCover()","bookSourceComment":"comment","variableComment":"variables","lastUpdateTime":1760000000123,"respondTime":4321,"weight":8,"exploreScreen":"category","ruleReview":{"reviewUrl":"reviews","enabled":true,"futureReviewField":{"x":1}},"eventListener":true,"customButton":true,"futureTopLevel":{"keep":[1,2,3]}}"""
        val source = LegadoBookSourceCodec.decode(input).single()
        assertEquals("/book/.*", source.bookUrlPattern)
        assertEquals(17, source.customOrder)
        assertEquals(null, source.enabledCookieJar)
        assertEquals("2", source.concurrentRate)
        assertEquals("decodeCover()", source.coverDecodeJs)
        assertEquals("comment", source.bookSourceComment)
        assertEquals("variables", source.variableComment)
        assertEquals(1760000000123L, source.lastUpdateTime)
        assertEquals(4321L, source.respondTime)
        assertEquals(8, source.weight)
        assertEquals("category", source.exploreScreen)
        assertTrue(source.ruleReviewJson!!.contains("reviewUrl"))
        assertTrue(source.ruleReviewJson!!.contains("futureReviewField"))
        assertTrue(source.eventListener)
        assertTrue(source.customButton)
        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(source)))
            .asJsonArray.single().asJsonObject
        assertEquals(JsonParser.parseString(input), exported)
        assertEquals(source.rawJson, source.toEngineSource().rawJson)
        assertEquals("decodeCover()", source.toEngineSource().coverDecodeJs)
    }

    @Test
    fun requiresBookSourceUrlButAllowsMissingOptionalName() {
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode("""{"bookSourceName":"missing url"}""")
        }
        val source = LegadoBookSourceCodec.decode("""{"bookSourceUrl":"https://optional-name.example"}""").single()
        assertEquals("", source.name)
        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(source)))
            .asJsonArray.single().asJsonObject
        assertFalse(exported.has("bookSourceName"))
    }

    @Test
    fun matchesPinnedGsonCoercionForSourceAndRuleFields() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":123,"bookSourceName":{"name":"coerced"},"bookSourceType":4.8,"customOrder":1.9,"header":{"User-Agent":"fixture"},"bookUrlPattern":42,"ruleSearch":{"bookList":42},"ruleContent":{"maxBatchSize":1.8}}"""
        ).single()
        assertEquals("123", source.sourceId)
        assertEquals("""{"name":"coerced"}""", source.name)
        assertEquals(4, source.sourceType)
        assertEquals(1, source.customOrder)
        assertEquals("""{"User-Agent":"fixture"}""", source.header)
        assertEquals("42", source.bookUrlPattern)
        assertEquals(
            42,
            JsonParser.parseString(source.ruleSearchJson!!).asJsonObject.get("bookList").asInt,
        )
        assertEquals("42", LegadoUpstreamBookSource.decode(source.rawJson).ruleSearch?.bookList)
        assertEquals(
            1.0,
            JsonParser.parseString(source.ruleContentJson!!).asJsonObject
                .get("maxBatchSize").asDouble,
        )
        assertEquals(
            1.8,
            JsonParser.parseString(source.rawJson).asJsonObject
                .getAsJsonObject("ruleContent").get("maxBatchSize").asDouble,
        )
        assertEquals(1, LegadoUpstreamBookSource.decode(source.rawJson).ruleContent?.maxBatchSize)
    }

    @Test
    fun followsPinnedRuleDeserializerForArrayAndMalformedLegacyString() {
        val arrayRule = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://array-rule.example","ruleContent":[]}"""
        ).single()
        assertEquals(null, arrayRule.ruleContentJson)

        assertFailsWith<com.google.gson.JsonSyntaxException> {
            LegadoBookSourceCodec.decode(
                """{"bookSourceUrl":"https://bad-rule.example","ruleSearch":"div.book"}"""
            )
        }
    }

    @Test
    fun decodesLegacyStringEncodedRuleObjects() {
        val rule = JsonParser.parseString(
            """{"bookList":"div.book","name":"h2@text"}"""
        ).asJsonObject
        val sourceJson = JsonParser.parseString(
            """{"bookSourceUrl":"https://legacy.example","bookSourceName":"Legacy"}"""
        ).asJsonObject.apply {
            addProperty("ruleSearch", rule.toString())
        }
        val source = LegadoBookSourceCodec.decode(sourceJson.toString()).single()
        assertTrue(source.ruleSearchJson!!.contains("div.book"))
        assertTrue(source.ruleSearchJson!!.contains("h2@text"))
        val exported = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(source))
        ).asJsonArray.single().asJsonObject
        assertTrue(exported.get("ruleSearch").asString.contains("div.book"))
    }
    @Test
    fun followsPinnedIntDeserializerForContentBatchSize() {
        val fractional = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://fractional.example","ruleContent":{"maxBatchSize":1.8}}"""
        ).single()
        assertEquals(
            1.0,
            JsonParser.parseString(fractional.ruleContentJson!!).asJsonObject
                .get("maxBatchSize").asDouble,
        )
        assertEquals(
            1.8,
            JsonParser.parseString(fractional.rawJson).asJsonObject
                .getAsJsonObject("ruleContent").get("maxBatchSize").asDouble,
        )
        assertEquals(
            1,
            LegadoUpstreamBookSource.decode(fractional.rawJson).ruleContent?.maxBatchSize,
        )

        val stringValue = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://string.example","ruleContent":{"maxBatchSize":"10"}}"""
        ).single()
        assertFalse(
            JsonParser.parseString(stringValue.ruleContentJson!!).asJsonObject
                .has("maxBatchSize"),
        )
        assertEquals(
            "10",
            JsonParser.parseString(stringValue.rawJson).asJsonObject
                .getAsJsonObject("ruleContent").get("maxBatchSize").asString,
        )
        assertEquals(null, LegadoUpstreamBookSource.decode(stringValue.rawJson).ruleContent?.maxBatchSize)
    }

    @Test
    fun preservesDuplicateSourceEntriesLikePinnedLegadoImportAndExport() {
        val duplicate = """
            [
              {"bookSourceUrl":"https://same.example","bookSourceName":"First","future":{"n":1}},
              {"bookSourceUrl":"https://same.example","bookSourceName":"Second","future":{"n":2}}
            ]
        """.trimIndent()
        val decoded = LegadoBookSourceCodec.decode(duplicate)
        assertEquals(listOf("First", "Second"), decoded.map { it.name })
        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(decoded)).asJsonArray
        assertEquals(2, exported.size())
        assertEquals("First", exported[0].asJsonObject.get("bookSourceName").asString)
        assertEquals("Second", exported[1].asJsonObject.get("bookSourceName").asString)
        assertEquals(1, exported[0].asJsonObject.getAsJsonObject("future").get("n").asInt)
        assertEquals(2, exported[1].asJsonObject.getAsJsonObject("future").get("n").asInt)
    }

    @Test
    fun rejectsExcessiveJsonNestingBeforeParsing() {
        val json = """{"bookSourceUrl":"https://depth.example","bookSourceName":"Depth","future":""" +
            "[".repeat(LegadoBookSourceCodec.MAX_JSON_NESTING) + "0" +
            "]".repeat(LegadoBookSourceCodec.MAX_JSON_NESTING) + "}"
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(json)
        }
    }

    @Test
    fun boundsSourceCountAndPerSourceFieldCount() {
        val sources = List(LegadoBookSourceCodec.MAX_SOURCES + 1) { index ->
            """{"bookSourceUrl":"https://$index.example","bookSourceName":"Source $index"}"""
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(sources.joinToString(prefix = "[", postfix = "]"))
        }

        val fields = buildString {
            append("""{"bookSourceUrl":"https://fields.example","bookSourceName":"Fields"""")
            repeat(LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) { index ->
                append(""","future$index":$index""")
            }
            append("}")
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(fields)
        }
    }

    @Test
    fun rejectsOversizedSourceExports() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://export.example","bookSourceName":"Export"}"""
        ).single()
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.encode(List(LegadoBookSourceCodec.MAX_SOURCES + 1) { source })
        }
    }


    @Test
    fun acceptsLongTimestampsAndValidUpstreamMetadata() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://metadata.example","bookSourceName":"Metadata","bookUrlPattern":"https://metadata.example/book/*","enabledReview":false,"customOrder":12,"weight":3,"lastUpdateTime":1760000000000,"respondTime":2400}"""
        ).single()
        assertEquals("Metadata", source.name)
    }


    @Test
    fun exportsEditedTypedBookSourceFieldsAndRulesWithoutDroppingWireData() {
        val input = """{"bookSourceUrl":"https://edit-source.example","bookSourceName":"Before","header":"old","enabled":true,"ruleSearch":"{\"bookList\":\"div.old\",\"futureRule\":{\"keep\":true}}","futureTop":{"v":9}}"""
        val original = LegadoBookSourceCodec.decode(input).single()
        val edited = original.copy(
            name = "After",
            header = """{"User-Agent":"updated"}""",
            enabledExplore = false,
            lastUpdateTime = 1761111111111L,
            ruleSearchJson = """{"bookList":"ul.new","futureRule":{"keep":true}}"""
        )
        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(edited)))
            .asJsonArray.single().asJsonObject
        assertEquals("After", exported.get("bookSourceName").asString)
        assertEquals("""{"User-Agent":"updated"}""", exported.get("header").asString)
        assertEquals(false, exported.get("enabledExplore").asBoolean)
        assertEquals(1761111111111L, exported.get("lastUpdateTime").asLong)
        assertTrue(exported.get("ruleSearch").isJsonPrimitive)
        val rule = JsonParser.parseString(exported.get("ruleSearch").asString).asJsonObject
        assertEquals("ul.new", rule.get("bookList").asString)
        assertEquals(true, rule.getAsJsonObject("futureRule").get("keep").asBoolean)
        assertEquals(9, exported.getAsJsonObject("futureTop").get("v").asInt)

        val engine = edited.toEngineSource()
        assertEquals("After", engine.name)
        assertEquals("After", JsonParser.parseString(engine.rawJson).asJsonObject.get("bookSourceName").asString)
    }

    @Test
    fun editsAllSixRuleModelsWithoutDroppingUnknownFieldsOrChangingWireShape() {
        val input = """{
            "bookSourceUrl":"https://six-rule-edit.example",
            "bookSourceName":"Six rules",
            "ruleExplore":"{\"bookList\":\"div.old-explore\",\"futureExplore\":{\"keep\":1}}",
            "ruleSearch":{"bookList":"div.old-search","futureSearch":{"keep":2}},
            "ruleBookInfo":"{\"name\":\"h1.old\",\"futureBookInfo\":{\"keep\":3}}",
            "ruleToc":{"chapterList":"dd.old","futureToc":{"keep":4}},
            "ruleContent":"{\"content\":\"#old\",\"maxBatchSize\":4,\"futureContent\":{\"keep\":5}}",
            "ruleReview":{"reviewUrl":"#old","enabled":false,"futureReview":{"keep":6}},
            "futureTopLevel":{"keep":"top"}
        }""".trimIndent()
        val original = LegadoBookSourceCodec.decode(input).single()

        fun editRule(json: String?, field: String, value: String): String {
            val rule = JsonParser.parseString(json ?: error("Missing rule JSON")).asJsonObject
            rule.addProperty(field, value)
            return rule.toString()
        }

        val edited = original.copy(
            ruleExploreJson = editRule(original.ruleExploreJson, "bookList", "div.new-explore"),
            ruleSearchJson = editRule(original.ruleSearchJson, "bookList", "div.new-search"),
            ruleBookInfoJson = editRule(original.ruleBookInfoJson, "name", "h1.new"),
            ruleTocJson = editRule(original.ruleTocJson, "chapterList", "dd.new"),
            ruleContentJson = editRule(original.ruleContentJson, "content", "#new")
                .let { json ->
                    JsonParser.parseString(json).asJsonObject.apply {
                        addProperty("maxBatchSize", 8)
                    }.toString()
                },
            ruleReviewJson = editRule(original.ruleReviewJson, "reviewUrl", "#new")
                .let { json ->
                    JsonParser.parseString(json).asJsonObject.apply {
                        addProperty("enabled", true)
                    }.toString()
                },
        )

        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(edited)))
            .asJsonArray.single().asJsonObject

        fun assertRule(
            key: String,
            expectedStringWire: Boolean,
            field: String,
            expectedValue: String,
            futureField: String,
            futureValue: Int,
        ) {
            val wire = exported.get(key)
            assertEquals(expectedStringWire, wire.isJsonPrimitive && wire.asJsonPrimitive.isString, "$key wire shape")
            val rule = if (expectedStringWire) {
                JsonParser.parseString(wire.asString).asJsonObject
            } else {
                wire.asJsonObject
            }
            assertEquals(expectedValue, rule.get(field).asString, "$key.$field")
            assertEquals(
                futureValue,
                rule.getAsJsonObject(futureField).get("keep").asInt,
                "$key.$futureField",
            )
        }

        assertRule("ruleExplore", true, "bookList", "div.new-explore", "futureExplore", 1)
        assertRule("ruleSearch", false, "bookList", "div.new-search", "futureSearch", 2)
        assertRule("ruleBookInfo", true, "name", "h1.new", "futureBookInfo", 3)
        assertRule("ruleToc", false, "chapterList", "dd.new", "futureToc", 4)
        assertRule("ruleContent", true, "content", "#new", "futureContent", 5)
        assertEquals(8, JsonParser.parseString(exported.get("ruleContent").asString)
            .asJsonObject.get("maxBatchSize").asInt)
        assertRule("ruleReview", false, "reviewUrl", "#new", "futureReview", 6)
        assertEquals(true, exported.getAsJsonObject("ruleReview").get("enabled").asBoolean)
        assertEquals("top", exported.getAsJsonObject("futureTopLevel").get("keep").asString)

        val redecoded = LegadoBookSourceCodec.decode(exported.toString()).single()
        assertEquals("div.new-explore", JsonParser.parseString(redecoded.ruleExploreJson!!).asJsonObject.get("bookList").asString)
        assertEquals("div.new-search", JsonParser.parseString(redecoded.ruleSearchJson!!).asJsonObject.get("bookList").asString)
        assertEquals("h1.new", JsonParser.parseString(redecoded.ruleBookInfoJson!!).asJsonObject.get("name").asString)
        assertEquals("dd.new", JsonParser.parseString(redecoded.ruleTocJson!!).asJsonObject.get("chapterList").asString)
        assertEquals("#new", JsonParser.parseString(redecoded.ruleContentJson!!).asJsonObject.get("content").asString)
        assertEquals("#new", JsonParser.parseString(redecoded.ruleReviewJson!!).asJsonObject.get("reviewUrl").asString)
        assertEquals(exported.toString(), edited.toEngineSource().rawJson)
    }

    @Test
    fun clearingTypedNullableBookSourceFieldOmitsItLikePinnedGsonExport() {
        val original = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://clear-source.example","bookSourceName":"Clear","header":"old","future":true}"""
        ).single()
        val exported = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(original.copy(header = null)))
        ).asJsonArray.single().asJsonObject
        assertFalse(exported.has("header"))
        assertEquals(true, exported.get("future").asBoolean)
    }

    @Test
    fun preservesUnknownNumericBookSourceTypeAndBitmaskBookTypeValues() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://future-type.example","bookSourceType":77}"""
        ).single()
        assertEquals(77, source.sourceType)
        val exportedSource = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(source))
        ).asJsonArray.single().asJsonObject
        assertEquals(77, exportedSource.get("bookSourceType").asInt)

        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"future-book","type":1032}"""
        )
        assertEquals(1032, book.type)
        val exportedBook = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(book.rawJson, book)
        ).asJsonObject
        assertEquals(1032, exportedBook.get("type").asInt)
    }

    @Test
    fun engineSourceProjectionCarriesUpstreamConcurrentRate() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://rate.example/","bookSourceName":"Rate","concurrentRate":"3/1200"}""",
        ).single().toEngineSource()

        assertEquals("3/1200", source.concurrentRate)
    }

}
