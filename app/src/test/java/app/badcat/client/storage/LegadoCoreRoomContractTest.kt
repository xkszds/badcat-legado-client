package app.badcat.client.storage

import com.google.gson.JsonParser

import app.badcat.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoCoreRoomContractTest {
    @Test
    fun runtimeBookSourceEntryPointsUseTheSharedLosslessModelMapper() {
        val sourceHelp = appSourceFile(
            "src/main/java/io/legado/app/help/source/SourceHelp.kt",
        ).readText()
        val sourcePart = appSourceFile(
            "src/main/java/io/legado/app/help/source/BookSourceExtensions.kt",
        ).readText()

        assertTrue(
            "SourceHelp.getSource must materialize the pinned runtime model through the shared mapper",
            sourceHelp.contains("LegadoUpstreamBookSource.decode(rawJson).toRuntimeBookSource()"),
        )
        assertTrue(
            "SourceHelp.getSource must not bypass the lossless model through direct Gson decoding",
            !sourceHelp.contains("GSON.fromJson(rawJson, BookSource::class.java)"),
        )
        assertTrue(
            "BookSourcePart.getBookSource must use the same model mapper",
            sourcePart.contains("LegadoUpstreamBookSource.decode(rawJson).toRuntimeBookSource()"),
        )
        assertTrue(
            "BookSourcePart must validate source identity after materialization",
            sourcePart.contains("source.bookSourceUrl == bookSourceUrl"),
        )
        assertTrue(
            "BookSourcePart must not bypass the shared model through direct BookSource decoding",
            !sourcePart.contains("fromJsonObject<BookSource>(rawJson)"),
        )
    }

    @Test
    fun sourceHelpLoadsOneValidatedRawSnapshotWithoutScanningWholeCatalog() {
        val sourceHelp = appSourceFile(
            "src/main/java/io/legado/app/help/source/SourceHelp.kt",
        ).readText()
        val catalog = appSourceFile(
            "src/main/java/app/badcat/client/FileBookSourceCatalog.kt",
        ).readText()
        val roomCatalog = appSourceFile(
            "src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt",
        ).readText()

        assertTrue(
            "SourceHelp must use a direct source-key raw snapshot lookup",
            sourceHelp.contains("catalog.rawJson(key)"),
        )
        assertTrue(
            "SourceHelp must not load and validate every source to resolve one source",
            !sourceHelp.contains("catalog.all()"),
        )
        assertTrue(
            "The compatibility facade must delegate the direct lookup to Room",
            catalog.contains("room.rawJson(sourceId)"),
        )
        assertTrue(
            "The Room lookup must read and validate the selected typed/raw pair in one transaction",
            roomCatalog.contains("db.withTransaction") &&
                roomCatalog.contains("checkedBookSourceEntity(entity,raw!!.rawJson).rawJson"),
        )
    }

    @Test
    fun roomEntityFieldsMatchPinned102ColumnManifest() {
        assertEntityColumns(LegadoBookSourceEntity::class.java, LegadoPinnedRoomSchema.bookSource)
        assertEntityColumns(LegadoBookEntity::class.java, LegadoPinnedRoomSchema.book)
        assertEntityColumns(LegadoBookChapterEntity::class.java, LegadoPinnedRoomSchema.bookChapter)
        assertEntityColumns(LegadoSearchBookEntity::class.java, LegadoPinnedRoomSchema.searchBook)
    }

    @Test
    fun roomKspSchemaMatchesPinnedKeysIndexesForeignKeysAndSqlDefaults() {
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.bookSource)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.book)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.bookChapter)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.searchBook)
    }

    private fun assertRoomEntityMetadata(contract: LegadoRoomEntityContract) {
        val entity = roomSchemaEntity(contract.tableName)
        val fields = entity.getAsJsonArray("fields")
        val actualColumnShapes = fields.associate { element ->
            val field = element.asJsonObject
            field.get("columnName").asString to (
                field.get("affinity").asString to
                    !(field.get("notNull")?.asBoolean ?: false)
                )
        }
        val expectedColumnShapes = contract.columns.associate {
            it.name to (it.affinity to it.nullable)
        }
        assertEquals(expectedColumnShapes, actualColumnShapes)
        assertEquals(
            contract.primaryKey,
            entity.getAsJsonObject("primaryKey").getAsJsonArray("columnNames").map { it.asString },
        )
        val actualIndices = entity.getAsJsonArray("indices")?.map { element ->
            val index = element.asJsonObject
            LegadoRoomIndexContract(
                index.getAsJsonArray("columnNames").map { it.asString },
                index.get("unique").asBoolean,
            )
        } ?: emptyList()
        assertEquals(contract.indices, actualIndices)
        val actualForeignKeys = entity.getAsJsonArray("foreignKeys")?.map { element ->
            val key = element.asJsonObject
            LegadoRoomForeignKeyContract(
                parentTable = key.get("table").asString,
                parentColumns = key.getAsJsonArray("referencedColumns").map { it.asString },
                childColumns = key.getAsJsonArray("columns").map { it.asString },
                onDelete = key.get("onDelete").asString,
            )
        } ?: emptyList()
        assertEquals(contract.foreignKeys, actualForeignKeys)
        val actualDefaults = fields.mapNotNull { element ->
            val field = element.asJsonObject
            if (!field.has("defaultValue")) null
            else field.get("columnName").asString to field.get("defaultValue").asString
        }.toMap()
        assertEquals(contract.columnDefaults, actualDefaults)
    }

    @Test
    fun bookSourceRawFullScanMustNotHideOrphanRowsBehindAnInnerJoin() {
        val source = appSourceFile(
            "src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt",
        ).readText()
        val query = Regex(
            """@Query\("([^"]+)"\)\s+suspend fun all\(\): List<LegadoBookSourceRawEntity>""",
        ).find(source)?.groupValues?.get(1)
            ?: error("LegadoBookSourceRawDao.all query is missing from the Room source")
        assertTrue(query.contains("FROM legado_book_source_raw", ignoreCase = true))
        assertTrue(
            "Raw extension full scans must include orphan rows so integrity checks can reject them",
            !query.contains("JOIN", ignoreCase = true),
        )
    }

    @Test
    fun allSixBookSourceRuleConvertersRoundTripTypedValues() {
        val c = LegadoRoomConverters()
        val explore = LegadoExploreRule(bookList = "div.book", name = "h1")
        val search = LegadoSearchRule(checkKeyWord = "keyword", bookList = "li.book")
        val info = LegadoBookInfoRule(name = "h1", author = ".author")
        val toc = LegadoTocRule(chapterList = "dd", chapterName = "a@text")
        val content = LegadoContentRule(content = "#content", maxBatchSize = 12)
        val review = LegadoReviewRule(enabled = true, contentRule = ".review")

        val exploreJson = c.exploreTo(explore)
        val searchJson = c.searchTo(search)
        val infoJson = c.infoTo(info)
        val tocJson = c.tocTo(toc)
        val contentJson = c.contentTo(content)
        val reviewJson = c.reviewTo(review)
        assertEquals(explore.copy(rawJson = exploreJson), c.exploreFrom(exploreJson))
        assertEquals(search.copy(rawJson = searchJson), c.searchFrom(searchJson))
        assertEquals(info.copy(rawJson = infoJson), c.infoFrom(infoJson))
        assertEquals(toc.copy(rawJson = tocJson), c.tocFrom(tocJson))
        assertEquals(content.copy(rawJson = contentJson), c.contentFrom(contentJson))
        assertEquals(review.copy(rawJson = reviewJson), c.reviewFrom(reviewJson))
    }

    @Test
    fun nullableRuleColumnsFollowPinnedNullSemantics() {
        val c = LegadoRoomConverters()
        assertEquals("null", c.exploreTo(null))
        assertEquals("null", c.searchTo(null))
        assertEquals("null", c.infoTo(null))
        assertEquals("null", c.tocTo(null))
        assertEquals("null", c.contentTo(null))
        assertEquals("null", c.reviewTo(null))
        assertNull(c.exploreFrom(null))
        assertNull(c.exploreFrom("not-json"))
    }

    @Test
    fun readConfigConverterPreservesPinnedNullAndNestedFields() {
        val c = LegadoRoomConverters()
        assertEquals("null", c.readConfigTo(null))
        assertNull(c.readConfigFrom("null"))
        val config = LegadoReadConfig(
            reverseToc = true,
            manualReplaceRuleIds = listOf(3L, 7L),
            paragraphAnchor = LegadoParagraphAnchor("chapter", "paragraph", 42),
        )
        val decoded = c.readConfigFrom(c.readConfigTo(config))
        assertEquals(config, decoded?.copy(rawJson = ""))
    }

    @Test
    fun fourEntityMappersKeepAllPinnedColumns() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://source.example/","bookSourceName":"source","ruleSearch":{"bookList":"li"}}"""
        )
        assertEquals(source.bookSourceUrl, LegadoRoomEntityMapper.bookSource(source).bookSourceUrl)
        val sourceEntity = LegadoRoomEntityMapper.bookSource(source)
        assertEquals(source.ruleSearch, sourceEntity.ruleSearch)
        assertEquals(source.copy(rawJson = ""), LegadoRoomEntityMapper.bookSourceProjection(sourceEntity))

        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"book","name":"name","author":"author","type":8}"""
        )
        assertEquals(book.bookUrl, LegadoRoomEntityMapper.book(book).bookUrl)
        val bookEntity = LegadoRoomEntityMapper.book(book)
        assertEquals(book.readConfig, bookEntity.readConfig)
        assertEquals(book.copy(rawJson = ""), LegadoRoomEntityMapper.bookProjection(bookEntity))

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"chapter","bookUrl":"book","title":"title","index":2}"""
        )
        assertEquals(chapter.url, LegadoRoomEntityMapper.chapter(chapter).url)
        val chapterEntity = LegadoRoomEntityMapper.chapter(chapter)
        assertEquals(chapter.bookUrl, chapterEntity.bookUrl)
        assertEquals(chapter.copy(rawJson = ""), LegadoRoomEntityMapper.chapterProjection(chapterEntity))

        val result = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"book","origin":"source","originName":"source","name":"name","author":"author","tocUrl":"toc"}"""
        )
        assertEquals(result.bookUrl, LegadoRoomEntityMapper.searchBook(result).bookUrl)
        val resultEntity = LegadoRoomEntityMapper.searchBook(result)
        assertEquals(result.origin, resultEntity.origin)
        assertEquals(result.copy(rawJson = ""), LegadoRoomEntityMapper.searchBookProjection(resultEntity))
    }

    @Test
    fun fourEntityMappersRoundTripRichPinnedValuesWithoutColumnLoss() {
        val source = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://rich-source.example/","bookSourceName":"Rich source",
              "bookSourceGroup":"group-a,group-b","bookSourceType":3,"bookUrlPattern":"https://rich-source.example/.*",
              "customOrder":17,"enabled":false,"enabledExplore":false,"jsLib":"function lib(){return 1}",
              "enabledCookieJar":null,"concurrentRate":"4","header":"{\"X-Test\":\"yes\"}",
              "loginUrl":"https://rich-source.example/login","loginUi":"[]","loginCheckJs":"check()",
              "coverDecodeJs":"cover()","bookSourceComment":"source comment","variableComment":"variable comment",
              "lastUpdateTime":1700000000001,"respondTime":4321,"weight":19,
              "exploreUrl":"https://rich-source.example/explore","exploreScreen":"screen",
              "ruleExplore":{"bookList":"div.explore","name":"h2@text","futureExplore":true},
              "searchUrl":"https://rich-source.example/search?q={{key}}",
              "ruleSearch":{"checkKeyWord":"check","bookList":"div.search","name":"h3@text","futureSearch":"keep"},
              "ruleBookInfo":{"init":"init()","name":"h1@text","canReName":"true","futureInfo":7},
              "ruleToc":{"preUpdateJs":"pre()","chapterList":"dd","chapterName":"a@text","chapterUrl":"a@href","futureToc":8},
              "ruleContent":{"content":"#content","subContent":".sub","title":"h1","contentBatch":"batch()","maxBatchSize":23,"futureContent":9},
              "ruleReview":{"reviewUrl":"reviews","avatarRule":"img@src","enabled":true,"futureReview":"yes"},
              "mainJs":"function main(){}","eventListener":true,"customButton":true,
              "futureSourceField":{"keep":true}
            }"""
        )
        assertEquals(
            source.copy(rawJson = ""),
            LegadoRoomEntityMapper.bookSourceProjection(LegadoRoomEntityMapper.bookSource(source)),
        )

        val book = LegadoUpstreamModelJson.decodeBook(
            """{
              "bookUrl":"rich-book","tocUrl":"rich-toc","origin":"rich-source","originName":"Rich source",
              "name":"Rich novel","author":"Rich author","kind":"fantasy,adventure","customTag":"tag",
              "coverUrl":"cover","customCoverUrl":"custom-cover","intro":"intro","customIntro":"custom-intro",
              "charset":"UTF-8","type":5,"group":42,"latestChapterTitle":"latest","latestChapterTime":101,
              "lastCheckTime":102,"lastCheckCount":3,"totalChapterNum":88,"durChapterTitle":"current",
              "durChapterIndex":7,"durVolumeIndex":2,"chapterInVolumeIndex":4,"durChapterPos":321,
              "durChapterTime":103,"wordCount":"12万字","canUpdate":false,"order":11,"originOrder":12,
              "variable":"{\"v\":1}","readConfig":{"reverseToc":true,"reverseTocDisplay":true,
              "tocExpanded":false,"pageAnim":4,"reSegment":true,"imageStyle":"FULL",
              "useReplaceRule":false,"delTag":2,"ttsEngine":"engine","splitLongChapter":false,
              "readSimulating":true,"startDate":"2026-01-02","startChapter":8,"dailyChapters":9,
              "openCredits":10,"closeCredits":11,"playMode":2,"playSpeed":1.5,
              "useGlobalAudioSkip":true,"manualReplaceRuleIds":[2,4],
              "paragraphAnchor":{"chapterUrl":"chapter","itemId":"item","chapterPosition":77},
              "futureReadConfig":{"keep":true}},
              "syncTime":104,"persistedCoverUrl":"persisted-cover","futureBookField":"keep"
            }"""
        )
        assertEquals(
            book.copy(rawJson = ""),
            LegadoRoomEntityMapper.bookProjection(LegadoRoomEntityMapper.book(book)),
        )

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{
              "url":"rich-chapter","title":"Rich chapter","isVolume":true,"baseUrl":"https://rich-source.example/",
              "bookUrl":"rich-book","index":13,"isVip":true,"isPay":true,"resourceUrl":"audio",
              "tag":"tag","wordCount":"2300","start":14,"end":2314,"startFragmentId":"start",
              "endFragmentId":"end","variable":"{\"chapter\":1}","imgUrl":"image",
              "futureChapterField":{"keep":true}
            }"""
        )
        assertEquals(
            chapter.copy(rawJson = ""),
            LegadoRoomEntityMapper.chapterProjection(LegadoRoomEntityMapper.chapter(chapter)),
        )

        val search = LegadoUpstreamModelJson.decodeSearchBook(
            """{
              "bookUrl":"rich-search","origin":"rich-source","originName":"Rich source","type":4,
              "name":"Search result","author":"Search author","kind":"history","coverUrl":"search-cover",
              "intro":"search intro","wordCount":"3万字","latestChapterTitle":"search latest","tocUrl":"search-toc",
              "time":1700000000002,"variable":"{\"search\":1}","originOrder":21,
              "chapterWordCountText":"约三千字","chapterWordCount":3000,"respondTime":654,
              "futureSearchField":["keep",1]
            }"""
        )
        assertEquals(
            search.copy(rawJson = ""),
            LegadoRoomEntityMapper.searchBookProjection(LegadoRoomEntityMapper.searchBook(search)),
        )
    }


    @Test
    fun allFourRoomMappersCopyEveryPersistedFieldInBothDirections() {
        val source = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://mapper-complete.example",
              "bookSourceName":"Complete source",
              "enabled":false,
              "enabledCookieJar":null,
              "ruleSearch":{"bookList":"li.book","futureRule":{"keep":true}},
              "mainJs":"function main(){return 1}",
              "eventListener":true,
              "customButton":true
            }"""
        )
        val sourceEntity = LegadoRoomEntityMapper.bookSource(source)
        assertMappedFields(source, sourceEntity)
        assertMappedFields(sourceEntity, LegadoRoomEntityMapper.bookSourceProjection(sourceEntity))

        val book = LegadoUpstreamModelJson.decodeBook(
            """{
              "bookUrl":"mapper-complete-book","name":"Complete book","author":"Author",
              "type":40,"group":91,"readConfig":{"reverseToc":true,"playSpeed":1.25},
              "persistedCoverUrl":"persisted","syncTime":991
            }"""
        )
        val bookEntity = LegadoRoomEntityMapper.book(book)
        assertMappedFields(book, bookEntity)
        assertMappedFields(bookEntity, LegadoRoomEntityMapper.bookProjection(bookEntity))

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{
              "url":"mapper-complete-chapter","bookUrl":"mapper-complete-book",
              "title":"Chapter","index":12,"isVip":true,"start":101,"end":202,
              "startFragmentId":"start","endFragmentId":"end","imgUrl":"image"
            }"""
        )
        val chapterEntity = LegadoRoomEntityMapper.chapter(chapter)
        assertMappedFields(chapter, chapterEntity)
        assertMappedFields(chapterEntity, LegadoRoomEntityMapper.chapterProjection(chapterEntity))

        val search = LegadoUpstreamModelJson.decodeSearchBook(
            """{
              "bookUrl":"mapper-complete-search","origin":"https://mapper-complete.example",
              "originName":"Complete source","type":32,"name":"Search result","author":"Author",
              "time":1234,"originOrder":8,"chapterWordCount":456,"respondTime":789
            }"""
        )
        val searchEntity = LegadoRoomEntityMapper.searchBook(search)
        assertMappedFields(search, searchEntity)
        assertMappedFields(searchEntity, LegadoRoomEntityMapper.searchBookProjection(searchEntity))
    }

    private fun assertMappedFields(source: Any, target: Any) {
        fun persistedFields(type: Class<*>): Map<String, java.lang.reflect.Field> =
            type.declaredFields
                .filterNot { field ->
                    java.lang.reflect.Modifier.isStatic(field.modifiers) ||
                        java.lang.reflect.Modifier.isTransient(field.modifiers) ||
                        field.isSynthetic
                }
                .associateBy { it.name }

        val sourceFields = persistedFields(source.javaClass)
        val targetFields = persistedFields(target.javaClass)
        assertEquals(
            "Mapper field names differ for ${source.javaClass.simpleName} -> ${target.javaClass.simpleName}",
            sourceFields.keys,
            targetFields.keys,
        )
        sourceFields.forEach { (name, sourceField) ->
            val targetField = targetFields.getValue(name)
            sourceField.isAccessible = true
            targetField.isAccessible = true
            assertEquals(
                "Mapper lost or changed persisted field '$name' in ${source.javaClass.simpleName} -> ${target.javaClass.simpleName}",
                sourceField.get(source),
                targetField.get(target),
            )
        }
    }


    private fun roomSchemaFile(): java.io.File {
        val relativePath = "schemas/app.badcat.client.storage.LegadoCoreDatabase/1.json"
        return listOf(
            java.io.File(relativePath),
            java.io.File("app/$relativePath"),
        ).firstOrNull { it.isFile }
            ?: error("Room KSP schema export is missing; run :app:kspDebugKotlin")
    }

    private fun roomSchemaDatabase(): com.google.gson.JsonObject =
        JsonParser.parseString(roomSchemaFile().readText()).asJsonObject.getAsJsonObject("database")

    private fun roomSchemaEntity(tableName: String): com.google.gson.JsonObject =
        roomSchemaDatabase().getAsJsonArray("entities")
            .firstOrNull { it.asJsonObject.get("tableName").asString == tableName }
            ?.asJsonObject
            ?: error("Room schema does not contain table '$tableName'")

    private fun appSourceFile(relativePath: String): java.io.File =
        listOf(java.io.File(relativePath), java.io.File("app/$relativePath"))
            .firstOrNull { it.isFile }
            ?: error("Application source file is missing: $relativePath")

    private fun assertEntityColumns(
        entity: Class<*>,
        contract: LegadoRoomEntityContract,
    ) {
        val fields = entity.declaredFields
            .filterNot {
                java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                    java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                    it.isSynthetic
            }
        assertEquals(contract.columns.map { it.name }.toSet(), fields.map { it.name }.toSet())
        assertEquals(
            contract.columns.associate { it.name to it.jvmType },
            fields.associate { it.name to it.type.simpleName },
        )
    }

    @Test
    fun roomDatabaseRegistersPinnedCoreAndRawExtensionTables() {
        val database = roomSchemaDatabase()
        assertEquals(1, database.get("version").asInt)
        assertTrue("Room schema export file must exist", roomSchemaFile().isFile)
        assertEquals(
            setOf(
                "book_sources",
                "books",
                "chapters",
                "searchBooks",
                "legado_book_source_raw",
                "legado_book_raw",
                "legado_chapter_raw",
                "legado_search_book_raw",
                "legado_migration_markers",
            ),
            database.getAsJsonArray("entities").map {
                it.asJsonObject.get("tableName").asString
            }.toSet(),
        )
    }

    @Test
    fun rawJsonExtensionTablesCascadeWithTheirExactParentIdentities() {
        assertRawExtensionForeignKey(
            "legado_book_source_raw",
            "book_sources",
            listOf("sourceId"),
            listOf("bookSourceUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_book_raw",
            "books",
            listOf("bookUrl"),
            listOf("bookUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_chapter_raw",
            "chapters",
            listOf("url", "bookUrl"),
            listOf("url", "bookUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_search_book_raw",
            "searchBooks",
            listOf("bookUrl"),
            listOf("bookUrl"),
        )
    }

    private fun assertRawExtensionForeignKey(
        rawTableName: String,
        parentTableName: String,
        childColumns: List<String>,
        parentColumns: List<String>,
    ) {
        val entity = roomSchemaEntity(rawTableName)
        val foreignKeys = entity.getAsJsonArray("foreignKeys")
        assertEquals(1, foreignKeys.size())
        val foreignKey = foreignKeys.single().asJsonObject
        assertEquals(parentTableName, foreignKey.get("table").asString)
        assertEquals(parentColumns, foreignKey.getAsJsonArray("referencedColumns").map { it.asString })
        assertEquals(childColumns, foreignKey.getAsJsonArray("columns").map { it.asString })
        assertEquals("CASCADE", foreignKey.get("onDelete").asString)
    }
    @Test
    fun allSixRoomRuleConvertersPreserveLegacyStringWireTextAndNestedFutureFields() {
        val converters = LegadoRoomConverters()
        val exploreRaw = """ { "bookList" : "div.old", "futureExplore" : {"v":1} } """
        val searchRaw = """ { "bookList" : "li.old", "futureSearch" : {"v":2} } """
        val infoRaw = """ { "name" : "h1", "futureInfo" : {"v":3} } """
        val tocRaw = """ { "chapterList" : "dd", "futureToc" : {"v":4} } """
        val contentRaw = """ { "content" : "#old", "futureContent" : {"v":5} } """
        val reviewRaw = """ { "enabled" : true, "futureReview" : {"v":6} } """

        val explore = converters.exploreFrom(com.google.gson.Gson().toJson(exploreRaw))!!
        val search = converters.searchFrom(com.google.gson.Gson().toJson(searchRaw))!!
        val info = converters.infoFrom(com.google.gson.Gson().toJson(infoRaw))!!
        val toc = converters.tocFrom(com.google.gson.Gson().toJson(tocRaw))!!
        val content = converters.contentFrom(com.google.gson.Gson().toJson(contentRaw))!!
        val review = converters.reviewFrom(com.google.gson.Gson().toJson(reviewRaw))!!

        assertEquals(exploreRaw, explore.rawJson)
        assertEquals(searchRaw, search.rawJson)
        assertEquals(infoRaw, info.rawJson)
        assertEquals(tocRaw, toc.rawJson)
        assertEquals(contentRaw, content.rawJson)
        assertEquals(reviewRaw, review.rawJson)
        assertEquals(exploreRaw, converters.exploreTo(explore))
        assertEquals(searchRaw, converters.searchTo(search))
        assertEquals(infoRaw, converters.infoTo(info))
        assertEquals(tocRaw, converters.tocTo(toc))
        assertEquals(contentRaw, converters.contentTo(content))
        assertEquals(reviewRaw, converters.reviewTo(review))

        val changedExplore = converters.exploreTo(explore.copy(bookList = "div.new"))
        val changedSearch = converters.searchTo(search.copy(bookList = "li.new"))
        val changedInfo = converters.infoTo(info.copy(name = "h2"))
        val changedToc = converters.tocTo(toc.copy(chapterList = "section a"))
        val changedContent = converters.contentTo(content.copy(content = "#new"))
        val changedReview = converters.reviewTo(review.copy(enabled = false))

        assertEquals("div.new", JsonParser.parseString(changedExplore).asJsonObject.get("bookList").asString)
        assertEquals(1, JsonParser.parseString(changedExplore).asJsonObject.getAsJsonObject("futureExplore").get("v").asInt)
        assertEquals("li.new", JsonParser.parseString(changedSearch).asJsonObject.get("bookList").asString)
        assertEquals(2, JsonParser.parseString(changedSearch).asJsonObject.getAsJsonObject("futureSearch").get("v").asInt)
        assertEquals("h2", JsonParser.parseString(changedInfo).asJsonObject.get("name").asString)
        assertEquals(3, JsonParser.parseString(changedInfo).asJsonObject.getAsJsonObject("futureInfo").get("v").asInt)
        assertEquals("section a", JsonParser.parseString(changedToc).asJsonObject.get("chapterList").asString)
        assertEquals(4, JsonParser.parseString(changedToc).asJsonObject.getAsJsonObject("futureToc").get("v").asInt)
        assertEquals("#new", JsonParser.parseString(changedContent).asJsonObject.get("content").asString)
        assertEquals(5, JsonParser.parseString(changedContent).asJsonObject.getAsJsonObject("futureContent").get("v").asInt)
        assertEquals(false, JsonParser.parseString(changedReview).asJsonObject.get("enabled").asBoolean)
        assertEquals(6, JsonParser.parseString(changedReview).asJsonObject.getAsJsonObject("futureReview").get("v").asInt)
    }

    @Test
    fun allSixRuleConvertersFailClosedForMalformedAndWrongRootShapes() {
        val converters = LegadoRoomConverters()
        val invalid = listOf("{", "[]", "42", "true", "\"text\"")
        invalid.forEach { json ->
            assertNull(converters.exploreFrom(json))
            assertNull(converters.searchFrom(json))
            assertNull(converters.infoFrom(json))
            assertNull(converters.tocFrom(json))
            assertNull(converters.contentFrom(json))
            assertNull(converters.reviewFrom(json))
        }
        assertNull(converters.exploreFrom("null"))
        assertNull(converters.searchFrom("null"))
        assertNull(converters.infoFrom("null"))
        assertNull(converters.tocFrom("null"))
        assertNull(converters.contentFrom("null"))
        assertNull(converters.reviewFrom("null"))
    }

    @Test
    fun readConfigConverterPreservesExactNestedWireTextAndFutureFieldsAfterEdits() {
        val converters = LegadoRoomConverters()
        val raw = """ {
          "reverseToc" : false,
          "dailyChapters" : 3,
          "paragraphAnchor" : {
            "chapterUrl" : "chapter-1",
            "itemId" : "paragraph-1",
            "chapterPosition" : 12,
            "futureAnchor" : { "revision" : 7 }
          },
          "futureReadConfig" : { "revision" : 8 }
        } """
        val decoded = converters.readConfigFrom(raw)!!
        assertEquals(raw, converters.readConfigTo(decoded))

        val edited = decoded.copy(
            dailyChapters = 5,
            paragraphAnchor = decoded.paragraphAnchor!!.copy(chapterPosition = 13),
        )
        val encoded = com.google.gson.JsonParser.parseString(
            converters.readConfigTo(edited)
        ).asJsonObject
        assertEquals(5, encoded.get("dailyChapters").asInt)
        val anchor = encoded.getAsJsonObject("paragraphAnchor")
        assertEquals(13, anchor.get("chapterPosition").asInt)
        assertEquals(7, anchor.getAsJsonObject("futureAnchor").get("revision").asInt)
        assertEquals(8, encoded.getAsJsonObject("futureReadConfig").get("revision").asInt)
    }

    @Test
    fun readConfigConverterMapsAllInvalidAndNonObjectColumnsToPinnedNull() {
        val converters = LegadoRoomConverters()
        listOf(null, "null", "{broken", "[]", "42", "true", "\"text\"").forEach { value ->
            assertNull(converters.readConfigFrom(value))
        }
        assertEquals("null", converters.readConfigTo(null))
    }

}
