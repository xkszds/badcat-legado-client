package app.badcat.engine

import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonParser
import com.google.gson.stream.JsonWriter
import com.google.gson.reflect.TypeToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import java.io.StringReader
import java.io.StringWriter
import kotlin.test.assertNull

class LegadoBookSourceCodecTest {

    @Test
    fun streamedExistingSourceCopyMatchesGsonCanonicalJsonAndMergeMetadata() {
        val raw = """{"bookSourceUrl":"https://stream-copy.example","bookSourceName":"<雪 & 猫>","lastUpdateTime":27,"customOrder":19,"ruleContent":{"maxBatchSize":4,"nested":[null,true,1.00]},"unknown":{"future":"保留","html":"<tag>&"},"enabled":false}"""
        val canonical = JsonParser.parseString(raw).asJsonObject.toString()
        val output = StringWriter()
        val writer = JsonWriter(output).apply {
            setLenient(true)
            setSerializeNulls(true)
            setHtmlSafe(false)
        }

        val metadata = LegadoBookSourceCodec.copyStoredSourceForMerge(
            com.google.gson.stream.JsonReader(StringReader(canonical)),
            writer,
        )
        writer.flush()

        assertEquals(canonical, output.toString())
        assertEquals("https://stream-copy.example", metadata.sourceId)
        assertEquals(27L, metadata.lastUpdateTime)
        assertEquals(19, metadata.customOrder)
    }

    @Test
    fun streamedExistingSourceCopyRejectsNonCanonicalDuplicateTopLevelKeys() {
        val duplicate = """{"bookSourceUrl":"https://first.example","bookSourceUrl":"https://last.example"}"""
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.copyStoredSourceForMerge(
                com.google.gson.stream.JsonReader(StringReader(duplicate)),
                JsonWriter(StringWriter()),
            )
        }
    }

    @Test
    fun streamedExistingSourceCopyRejectsInvalidFinalKnownFields() {
        val invalid = """{"bookSourceUrl":"https://invalid-stream-copy.example","lastUpdateTime":"not-a-number"}"""
        val writer = JsonWriter(StringWriter())
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.copyStoredSourceForMerge(
                com.google.gson.stream.JsonReader(StringReader(invalid)),
                writer,
            )
        }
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
              "ruleSearch": {"bookList": "div.book", "name": "h3@text"},
              "ruleBookInfo": {"name": "h1@text"},
              "ruleToc": {"chapterList": "a.chapter"},
              "ruleContent": {"content": "#content"},
              "mainJs": "function search() { return []; }",
              "coverDecodeJs": "function decode(x) { return x; }",
              "bookUrlPattern": "https://reader.example/book/*",
              "bookSourceComment": "source note",
              "variableComment": "token: access token",
              "exploreScreen": "category",
              "lastUpdateTime": 1760000000000,
              "respondTime": 2400,
              "weight": 3,
              "customOrder": 41,
              "eventListener": true,
              "customButton": false,
              "ruleReview": {"reviewList":"div.review"},
              "concurrentRate": "2/500",
              "futureField": {"keep": true}
            }
        """.trimIndent()

        val source = LegadoBookSourceCodec.decode(input).single()
        assertEquals("https://reader.example/", source.sourceId)
        assertEquals("Example source", source.name)
        assertEquals("test", source.group)
        assertTrue(source.enabled)
        val engineSource = source.toEngineSource()
        assertEquals(source.sourceId, engineSource.id)
        assertEquals(source.name, engineSource.name)
        assertEquals(source.group, engineSource.group)
        assertEquals(source.rawJson, engineSource.rawJson)
        assertEquals("2/500", source.concurrentRate)
        assertEquals("2/500", engineSource.concurrentRate)
        assertFalse(engineSource.enabledExplore)
        assertEquals(true, engineSource.enabledCookieJar)
        assertEquals("https://reader.example/search?q={{key}}", engineSource.searchUrl)
        assertEquals("https://reader.example/explore", engineSource.exploreUrl)
        assertEquals("https://reader.example/login", engineSource.loginUrl)
        assertEquals("{\"version\":2}", engineSource.loginUi)
        assertEquals("typeof login === 'function'", engineSource.loginCheckJs)
        assertEquals("https://reader.example/lib.js", engineSource.jsLib)
        assertEquals("function search() { return []; }", engineSource.mainJs)
        assertEquals("function decode(x) { return x; }", engineSource.coverDecodeJs)
        assertEquals("https://reader.example/book/*", engineSource.bookUrlPattern)
        assertEquals("source note", engineSource.bookSourceComment)
        assertEquals("token: access token", engineSource.variableComment)
        assertEquals("category", engineSource.exploreScreen)
        assertEquals(1760000000000L, engineSource.lastUpdateTime)
        assertEquals(2400L, engineSource.respondTime)
        assertEquals(3, engineSource.weight)
        assertEquals(41, source.customOrder)
        assertEquals(41, engineSource.customOrder)
        assertTrue(engineSource.eventListener)
        assertEquals(false, engineSource.customButton)
        assertTrue(engineSource.ruleReviewJson!!.contains("reviewList"))
        assertTrue(engineSource.ruleSearchJson!!.contains("div.book"))
        assertTrue(engineSource.ruleContentJson!!.contains("#content"))

        val exported = JsonParser.parseString(LegadoBookSourceCodec.encode(listOf(source)))
            .asJsonArray.single().asJsonObject
        assertEquals("https://reader.example/search?q={{key}}", exported.get("searchUrl").asString)
        assertEquals("function search() { return []; }", exported.get("mainJs").asString)
        assertEquals(41, exported.get("customOrder").asInt)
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
        assertEquals(0, sources[0].customOrder)
        assertEquals(0, sources[0].sourceType)
        assertEquals(true, sources[0].toEngineSource().enabledCookieJar)
        assertFalse(sources[1].enabled)
        assertEquals(4, sources[1].sourceType)
        assertEquals(0, sources[1].toEngineSource().customOrder)
    }


    @Test
    fun preservesNullableEnabledCookieJarMissingNullAndBooleanValues() {
        val missing = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://missing-cookie-jar.example","bookSourceName":"Missing"}"""
        ).single()
        val explicitNull = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://null-cookie-jar.example","bookSourceName":"Null","enabledCookieJar":null}"""
        ).single()
        val explicitTrue = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://true-cookie-jar.example","bookSourceName":"True","enabledCookieJar":true}"""
        ).single()
        val explicitFalse = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://false-cookie-jar.example","bookSourceName":"False","enabledCookieJar":false}"""
        ).single()

        assertEquals(true, missing.enabledCookieJar)
        assertNull(explicitNull.enabledCookieJar)
        assertNull(explicitNull.toEngineSource().enabledCookieJar)
        assertEquals(true, explicitTrue.enabledCookieJar)
        assertEquals(false, explicitFalse.enabledCookieJar)

        val exportedNull = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(explicitNull))
        ).asJsonArray.single().asJsonObject
        assertTrue(exportedNull.get("enabledCookieJar").isJsonNull)

        val stringBoolean = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://string-cookie-jar.example","bookSourceName":"String","enabledCookieJar":"true"}"""
        ).single()
        assertEquals(true, stringBoolean.enabledCookieJar)

        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(
                """{"bookSourceUrl":"https://bad-cookie-jar.example","bookSourceName":"Bad","enabledCookieJar":1}"""
            )
        }
    }

    @Test
    fun changingEnabledFlagPreservesUnknownFieldsAndRules() {
        val original = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://toggle.example","bookSourceName":"Toggle","enabled":true,"customOrder":27,"future":{"x":7},"ruleSearch":{"bookList":"main"}}"""
        ).single()

        val disabled = LegadoBookSourceCodec.withEnabled(original, false)
        assertFalse(disabled.enabled)
        assertEquals(27, disabled.customOrder)
        val exported = JsonParser.parseString(
            LegadoBookSourceCodec.encode(listOf(disabled))
        ).asJsonArray.single().asJsonObject
        assertFalse(exported.get("enabled").asBoolean)
        assertEquals(27, exported.get("customOrder").asInt)
        assertEquals(7, exported.getAsJsonObject("future").get("x").asInt)
        assertEquals("main", exported.getAsJsonObject("ruleSearch").get("bookList").asString)
    }

    @Test
    fun parsesSourceUrlsManifestWithPinnedUpstreamGsonStringSemantics() {
        val cases = listOf(
            """{"sourceUrls":["https://one.example/sources.json","https://two.example/sources.json"]}""" to
                listOf("https://one.example/sources.json", "https://two.example/sources.json"),
            """{"sourceUrls":[]}""" to emptyList(),
            """{"sourceUrls":[123,true,{"url":"https://nested.example"},["nested"]]}""" to
                listOf("123", "true", """{"url":"https://nested.example"}""", """["nested"]"""),
            // Upstream checks sourceUrls first, even if ordinary source fields are also present.
            """{"sourceUrls":["https://manifest.example/list.json"],"bookSourceUrl":"https://ignored.example","bookSourceName":"Ignored"}""" to
                listOf("https://manifest.example/list.json"),
        )

        cases.forEach { (json, expected) ->
            assertEquals(expected, parsePinnedSourceUrls(json))
            val parsed = LegadoBookSourceCodec.decodeImportDocument(json)
            assertTrue(parsed is LegadoBookSourceImportDocument.SourceUrls)
            assertEquals(expected, (parsed as LegadoBookSourceImportDocument.SourceUrls).items)
        }
    }

    @Test
    fun rejectsInvalidSourceUrlsManifestShapesAndEntriesLikePinnedUpstream() {
        val invalid = listOf(
            """{"sourceUrls":null}""",
            """{"sourceUrls":""}""",
            """{"sourceUrls":{}}""",
            """{"sourceUrls":1}""",
            """{"sourceUrls":[null]}""",
            """{"sourceUrls":[""]}""",
            """{"sourceUrls":["   "]}""",
        )
        invalid.forEach { json ->
            assertFailsWith<Exception> { parsePinnedSourceUrls(json) }
            assertFailsWith<IllegalArgumentException> {
                LegadoBookSourceCodec.decodeImportDocument(json)
            }
        }

        val validManifest = """{"sourceUrls":["https://one.example/list.json"]}"""
        assertFailsWith<Exception> { parsePinnedSourceUrls(validManifest, allowSourceUrls = false) }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decodeImportDocument(validManifest, allowSourceUrls = false)
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(validManifest)
        }
    }

    @Test
    fun keepsOrdinaryBookSourceDocumentsDistinctFromSourceUrlsManifests() {
        val parsed = LegadoBookSourceCodec.decodeImportDocument(
            """{"bookSourceUrl":"https://ordinary.example","bookSourceName":"Ordinary"}"""
        )
        assertTrue(parsed is LegadoBookSourceImportDocument.Sources)
        assertEquals(
            listOf("https://ordinary.example"),
            (parsed as LegadoBookSourceImportDocument.Sources).items.map { it.sourceId },
        )
    }

    /**
     * Executable source-derived fixture for the pinned upstream StringJsonDeserializer
     * and Gson.fromJsonArray<String> null/blank checks in GsonExtensions.kt.
     */
    private fun parsePinnedSourceUrls(
        json: String,
        allowSourceUrls: Boolean = true,
    ): List<String>? {
        val root = JsonParser.parseString(json)
        if (!root.isJsonObject || !root.asJsonObject.has("sourceUrls")) return null
        if (!allowSourceUrls) throw IllegalArgumentException("不是书源")
        val element = root.asJsonObject.get("sourceUrls")
        if (element == null || element.isJsonNull) throw IllegalArgumentException("不是书源")
        val type = TypeToken.getParameterized(List::class.java, String::class.java).type
        val adapter = GsonBuilder()
            .registerTypeAdapter(
                String::class.java,
                JsonDeserializer<String?> { value, _, _ ->
                    when {
                        value.isJsonPrimitive -> value.asString
                        value.isJsonNull -> null
                        else -> value.toString()
                    }
                },
            )
            .create()
        @Suppress("UNCHECKED_CAST")
        val values = adapter.fromJson(element, type) as List<String?>
        if (values.any { it == null }) throw IllegalArgumentException("列表不能存在null元素")
        val urls = values.filterNotNull()
        if (urls.any { it.isBlank() }) throw IllegalArgumentException("不是书源")
        return urls
    }

    @Test
    fun rejectsMissingSourceUrlButAcceptsMissingSourceName() {
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode("""{"bookSourceName":"missing url"}""")
        }

        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://missing-name.example"}"""
        ).single()
        assertEquals("", source.name)
        assertEquals("", source.toEngineSource().name)
        assertEquals("https://missing-name.example", source.toEngineSource().id)
    }

    @Test
    fun acceptsEmptySourceNameButRejectsExplicitNull() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://empty-name.example","bookSourceName":""}"""
        ).single()
        assertEquals("", source.name)

        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.decode(
                """{"bookSourceUrl":"https://null-name.example","bookSourceName":null}"""
            )
        }
    }

    @Test
    fun coercesKnownFieldTypesLikePinnedGsonAdapters() {
        val stringBoolean = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"String boolean","enabled":"yes","eventListener":"true"}"""
        ).single()
        assertFalse(stringBoolean.enabled)
        assertTrue(stringBoolean.eventListener)

        val nonNumericInt = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"String int","bookSourceType":"web"}"""
        ).single()
        assertEquals(0, nonNumericInt.sourceType)

        val fractionalInt = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"Fractional int","bookSourceType":1.5,"customOrder":1.25}"""
        ).single()
        assertEquals(1, fractionalInt.sourceType)
        assertEquals(1, fractionalInt.customOrder)

        val overflowInt = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"Overflow int","bookSourceType":2147483648}"""
        ).single()
        assertEquals(Int.MIN_VALUE, overflowInt.sourceType)
    }

    @Test
    fun coercesKnownStringFieldsLikePinnedGsonStringJsonDeserializer() {
        val source = LegadoBookSourceCodec.decode(
            """{
                "bookSourceUrl":"https://coerce.example",
                "bookSourceName":123,
                "bookSourceGroup":true,
                "header":{"User-Agent":"fixture"},
                "coverDecodeJs":["return", "value"],
                "exploreScreen":{"layout":"grid"}
            }"""
        ).single()

        assertEquals("123", source.name)
        assertEquals("true", source.group)
        assertEquals("""{"User-Agent":"fixture"}""", source.header)
        assertEquals("""["return","value"]""", source.coverDecodeJs)
        assertEquals("""{"layout":"grid"}""", source.exploreScreen)
        assertEquals(123, JsonParser.parseString(source.rawJson).asJsonObject.get("bookSourceName").asInt)
    }

    @Test
    fun validatesAllPinnedBookSourceMetadataFields() {
        val accepted = """{
            "bookSourceUrl":"https://full.example",
            "bookSourceName":"Full metadata",
            "coverDecodeJs":"function decode(x) { return x; }",
            "variableComment":"token: access token",
            "exploreScreen":"category",
            "eventListener":true,
            "customButton":false,
            "ruleReview":{"reviewList":"div.review","reviewContent":"p@text"}
        }""".trimIndent()
        assertEquals(
            "Full metadata",
            LegadoBookSourceCodec.decode(accepted).single().name,
        )

        val stringBoolean = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://bool.example","bookSourceName":"String boolean","eventListener":"true"}"""
        ).single()
        assertTrue(stringBoolean.eventListener)

        val malformed = listOf(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"Bad custom button","customButton":1}""",
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"Bad review rule","ruleReview":"div.review"}"""
        )
        malformed.forEach { json ->
            assertFailsWith<IllegalArgumentException> {
                LegadoBookSourceCodec.decode(json)
            }
        }
    }

    @Test
    fun rejectsMalformedRuleObjectsInsteadOfSilentlyDroppingThem() {
        val malformedSources = listOf(
            """{"bookSourceUrl":"https://bad.example","bookSourceName":"Bad search","ruleSearch":"div.book"}"""
        )
        malformedSources.forEach { json ->
            assertFailsWith<IllegalArgumentException> {
                LegadoBookSourceCodec.decode(json)
            }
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
    fun acceptsPinnedContentRuleIntDeserializerCoercions() {
        val ruleValues = listOf(
            """{"maxBatchSize":1.5}""",
            """{"maxBatchSize":2147483648}""",
            """{"maxBatchSize":"10"}""",
            """{"maxBatchSize":true}"""
        )
        ruleValues.forEach { rule ->
            val source = JsonParser.parseString(
                """{"bookSourceUrl":"https://batch.example","bookSourceName":"Batch","ruleContent":$rule}"""
            )
            assertEquals(1, LegadoBookSourceCodec.decode(source.toString()).size)
        }
        val legacyStringRule = """{"maxBatchSize":1.5}"""
        val legacySource = JsonParser.parseString(
            """{"bookSourceUrl":"https://batch-legacy.example","bookSourceName":"Batch legacy"}"""
        ).asJsonObject.apply {
            addProperty("ruleContent", legacyStringRule)
        }
        assertEquals(1, LegadoBookSourceCodec.decode(legacySource.toString()).size)
    }

    @Test
    fun preservesDuplicateSourceOrderForPinnedDaoReplaceSemantics() {
        val duplicate = """
            [
              {"bookSourceUrl":"https://same.example","bookSourceName":"First"},
              {"bookSourceUrl":"https://same.example","bookSourceName":"Second"}
            ]
        """.trimIndent()
        val decoded = LegadoBookSourceCodec.decode(duplicate)
        assertEquals(listOf("First", "Second"), decoded.map { it.name })
        assertEquals(listOf("https://same.example", "https://same.example"), decoded.map { it.sourceId })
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
    fun rejectsOversizedAndDuplicateSourceExports() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://export.example","bookSourceName":"Export"}"""
        ).single()
        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.encode(List(LegadoBookSourceCodec.MAX_SOURCES + 1) { source })
        }
        val duplicateError = assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.encode(listOf(source, source))
        }
        assertTrue(duplicateError.message.orEmpty().contains(source.sourceId))
    }


    @Test
    fun acceptsLongTimestampsAndValidUpstreamMetadata() {
        val source = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://metadata.example","bookSourceName":"Metadata","bookUrlPattern":"https://metadata.example/book/*","enabledReview":false,"customOrder":12,"weight":3,"lastUpdateTime":1760000000000,"respondTime":2400}"""
        ).single()
        assertEquals("Metadata", source.name)
        assertEquals(12, source.customOrder)
        assertEquals(12, source.toEngineSource().customOrder)
    }


    @Test
    fun acceptsPinnedUpstreamQuotedLongTimestampsAndEmptyRuleArrays() {
        val sources = LegadoBookSourceCodec.decode(
            """[
                {
                    "bookSourceUrl":"https://quoted-time.example",
                    "bookSourceName":"Quoted timestamp",
                    "lastUpdateTime":"1768584833228",
                    "respondTime":"2400"
                },
                {
                    "bookSourceUrl":"https://empty-rules.example",
                    "bookSourceName":"Empty rule arrays",
                    "ruleExplore":[],
                    "ruleSearch":[],
                    "ruleBookInfo":[],
                    "ruleToc":[],
                    "ruleContent":[],
                    "ruleReview":[]
                }
            ]"""
        )

        assertEquals(2, sources.size)
        assertEquals(1768584833228L, sources[0].lastUpdateTime)
        assertEquals(2400L, sources[0].respondTime)
        assertNull(sources[1].ruleExploreJson)
        assertNull(sources[1].ruleSearchJson)
        assertNull(sources[1].ruleBookInfoJson)
        assertNull(sources[1].ruleTocJson)
        assertNull(sources[1].ruleContentJson)
        assertNull(sources[1].ruleReviewJson)
    }

    @Test
    fun matchesPinnedIntJsonDeserializerForTopLevelMetadata() {
        val stringValues = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://int-string.example","bookSourceName":"Int string","bookSourceType":"3","customOrder":"12","weight":"9"}"""
        ).single()
        assertEquals(0, stringValues.sourceType)
        assertEquals(0, stringValues.customOrder)
        assertEquals(0, stringValues.weight)

        val fractionalValues = LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"https://int-fraction.example","bookSourceName":"Int fraction","customOrder":12.9,"weight":3.8}"""
        ).single()
        assertEquals(12, fractionalValues.customOrder)
        assertEquals(3, fractionalValues.weight)
    }

    @Test
    fun streamedMergeAcceptsPinnedQuotedLongAndEmptyRuleArrays() {
        val raw = """{"bookSourceUrl":"https://merge-compat.example","bookSourceName":"Merge compatibility","lastUpdateTime":"1768584833228","customOrder":19,"enabled":"true","ruleExplore":[],"ruleContent":{"maxBatchSize":"10"},"ruleReview":[]}"""
        val output = StringWriter()
        val writer = JsonWriter(output)
        val metadata = LegadoBookSourceCodec.copyStoredSourceForMerge(
            com.google.gson.stream.JsonReader(StringReader(raw)),
            writer,
        )
        writer.flush()

        assertEquals("https://merge-compat.example", metadata.sourceId)
        assertEquals(1768584833228L, metadata.lastUpdateTime)
        assertEquals(19, metadata.customOrder)
        val treeMetadata = LegadoBookSourceCodec.readMergeMetadata(
            JsonParser.parseString(raw).asJsonObject
        )
        assertEquals(1768584833228L, treeMetadata.lastUpdateTime)
        assertEquals(19, treeMetadata.customOrder)
        assertEquals(JsonParser.parseString(raw), JsonParser.parseString(output.toString()))
    }

    @Test
    fun callbackDecoderStreamsArrayEntriesAndRetainsDuplicateInputOrder() {
        val emitted = mutableListOf<String>()
        val manifest = LegadoBookSourceCodec.forEachImportDocument(
            """[
                {"bookSourceUrl":"https://callback.example","bookSourceName":"First"},
                {"bookSourceUrl":"https://callback.example","bookSourceName":"Second"}
            ]""",
        ) { emitted += it.name }
        assertEquals(null, manifest)
        assertEquals(listOf("First", "Second"), emitted)
    }


    @Test
    fun readerCallbackRejectsExcessiveJsonNestingWithoutBuildingAStringTree() {
        val nested = "[".repeat(LegadoBookSourceCodec.MAX_JSON_NESTING) +
            "0" +
            "]".repeat(LegadoBookSourceCodec.MAX_JSON_NESTING)
        val json = """{"bookSourceUrl":"https://reader-depth.example","bookSourceName":"Depth","future":$nested}"""

        assertFailsWith<IllegalArgumentException> {
            LegadoBookSourceCodec.forEachImportDocument(StringReader(json)) { }
        }
    }

    @Test
    fun utf8SizeMatchesEncodedByteLengthWithoutChangingUnicodeAccounting() {
        val values = listOf("", "plain ASCII", "中文书源", "emoji 📚 and supplementary characters")
        values.forEach { value ->
            assertEquals(value.toByteArray(Charsets.UTF_8).size.toLong(), LegadoBookSourceCodec.utf8Size(value))
        }
    }

}