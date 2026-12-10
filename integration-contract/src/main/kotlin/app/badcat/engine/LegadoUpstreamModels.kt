package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.JsonParser

/**
 * Typed projection of LegadoTeam/legado BookSource at
 * 330e606c4d57e08adc056ff8ab7a4132c784da9a.
 *
 * Data/serialization contract only: BaseSource services, Room/Parcelable
 * behavior, initialization and rule execution are separate integration work.
 */
data class LegadoUpstreamBookSource(
    val bookSourceUrl: String = "",
    val bookSourceName: String = "",
    val bookSourceGroup: String? = null,
    val bookSourceType: Int = 0,
    val bookUrlPattern: String? = null,
    val customOrder: Int = 0,
    val enabled: Boolean = true,
    val enabledExplore: Boolean = true,
    val jsLib: String? = null,
    val enabledCookieJar: Boolean? = true,
    val concurrentRate: String? = null,
    val header: String? = null,
    val loginUrl: String? = null,
    val loginUi: String? = null,
    val loginCheckJs: String? = null,
    val coverDecodeJs: String? = null,
    val bookSourceComment: String? = null,
    val variableComment: String? = null,
    val lastUpdateTime: Long = 0L,
    val respondTime: Long = 180000L,
    val weight: Int = 0,
    val exploreUrl: String? = null,
    val exploreScreen: String? = null,
    val ruleExplore: LegadoExploreRule? = null,
    val searchUrl: String? = null,
    val ruleSearch: LegadoSearchRule? = null,
    val ruleBookInfo: LegadoBookInfoRule? = null,
    val ruleToc: LegadoTocRule? = null,
    val ruleContent: LegadoContentRule? = null,
    val ruleReview: LegadoReviewRule? = null,
    val mainJs: String? = null,
    val eventListener: Boolean = false,
    val customButton: Boolean = false,
    @Transient val rawJson: String = "",
) {
    companion object {
        private val gson = Gson()
        private val ruleFields = listOf(
            "ruleExplore", "ruleSearch", "ruleBookInfo", "ruleToc", "ruleContent", "ruleReview"
        )

        /** Decode upstream field names and normalize legacy JSON-string rule objects. */
        fun decode(rawJson: String): LegadoUpstreamBookSource {
            val root = JsonParser.parseString(rawJson)
            require(root.isJsonObject) { "Legado BookSource must be a JSON object" }
            LegadoUpstreamModelJson.validateBookSource(root.asJsonObject)
            val normalized = root.asJsonObject.deepCopy()
            ruleFields.forEach { key ->
                val value = normalized.get(key) ?: return@forEach
                if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                    val parsed = runCatching { JsonParser.parseString(value.asString) }.getOrNull()
                    if (parsed != null && parsed.isJsonObject) normalized.add(key, parsed)
                }
            }
            val decoded = gson.fromJson(normalized, LegadoUpstreamBookSource::class.java).copy(rawJson = rawJson)
            require(decoded.bookSourceUrl.isNotBlank()) { "bookSourceUrl is required" }
            require(decoded.bookSourceName.isNotBlank()) { "bookSourceName is required" }
            return decoded
        }
    }
}

data class LegadoBookListRule(
    val bookList: String? = null,
    val name: String? = null,
    val author: String? = null,
    val intro: String? = null,
    val kind: String? = null,
    val lastChapter: String? = null,
    val updateTime: String? = null,
    val bookUrl: String? = null,
    val coverUrl: String? = null,
    val wordCount: String? = null,
)

data class LegadoExploreRule(
    val bookList: String? = null,
    val name: String? = null,
    val author: String? = null,
    val intro: String? = null,
    val kind: String? = null,
    val lastChapter: String? = null,
    val updateTime: String? = null,
    val bookUrl: String? = null,
    val coverUrl: String? = null,
    val wordCount: String? = null,
)

data class LegadoSearchRule(
    val checkKeyWord: String? = null,
    val bookList: String? = null,
    val name: String? = null,
    val author: String? = null,
    val intro: String? = null,
    val kind: String? = null,
    val lastChapter: String? = null,
    val updateTime: String? = null,
    val bookUrl: String? = null,
    val coverUrl: String? = null,
    val wordCount: String? = null,
)

data class LegadoBookInfoRule(
    val init: String? = null,
    val name: String? = null,
    val author: String? = null,
    val intro: String? = null,
    val kind: String? = null,
    val lastChapter: String? = null,
    val updateTime: String? = null,
    val coverUrl: String? = null,
    val tocUrl: String? = null,
    val wordCount: String? = null,
    val canReName: String? = null,
    val downloadUrls: String? = null,
)

data class LegadoTocRule(
    val preUpdateJs: String? = null,
    val chapterList: String? = null,
    val chapterName: String? = null,
    val chapterUrl: String? = null,
    val formatJs: String? = null,
    val isVolume: String? = null,
    val isVip: String? = null,
    val isPay: String? = null,
    val updateTime: String? = null,
    val nextTocUrl: String? = null,
)

data class LegadoContentRule(
    val content: String? = null,
    val subContent: String? = null,
    val title: String? = null,
    val nextContentUrl: String? = null,
    val webJs: String? = null,
    val sourceRegex: String? = null,
    val replaceRegex: String? = null,
    val imageStyle: String? = null,
    val imageDecode: String? = null,
    val payAction: String? = null,
    val callBackJs: String? = null,
    val contentBatch: String? = null,
    val maxBatchSize: Int? = null,
)

data class LegadoReviewRule(
    val reviewUrl: String? = null,
    val avatarRule: String? = null,
    val contentRule: String? = null,
    val postTimeRule: String? = null,
    val reviewQuoteUrl: String? = null,
    val voteUpUrl: String? = null,
    val voteDownUrl: String? = null,
    val postReviewUrl: String? = null,
    val postQuoteUrl: String? = null,
    val deleteUrl: String? = null,
    val enabled: Boolean = false,
    val reviewSummaryUrl: String? = null,
    val summaryListRule: String? = null,
    val summaryParagraphIndexRule: String? = null,
    val summaryParagraphDataRule: String? = null,
    val summaryCountRule: String? = null,
    val reviewDetailUrl: String? = null,
    val reviewDetailNextPageUrl: String? = null,
    val detailListRule: String? = null,
    val detailIdRule: String? = null,
    val detailAvatarRule: String? = null,
    val detailNameRule: String? = null,
    val detailBadgeRule: String? = null,
    val detailContentRule: String? = null,
    val replyListRule: String? = null,
    val replyIdRule: String? = null,
    val replyAvatarRule: String? = null,
    val replyNameRule: String? = null,
    val replyBadgeRule: String? = null,
    val replyContentRule: String? = null,
)


// The following projections mirror the pinned upstream Book.kt, BookChapter.kt and
// SearchBook.kt constructor properties. rawJson is intentionally transient: it is
// the authoritative lossless wire representation, including fields unknown to this
// client version. Runtime-only properties (HTML caches, lazy maps, folder names,
// database helpers and Parcelable behavior) are deliberately not serialized here.
data class LegadoBook(
    val bookUrl: String = "",
    val tocUrl: String = "",
    val origin: String = "loc_book",
    val originName: String = "",
    val name: String = "",
    val author: String = "",
    val kind: String? = null,
    val customTag: String? = null,
    val coverUrl: String? = null,
    val customCoverUrl: String? = null,
    val intro: String? = null,
    val customIntro: String? = null,
    val charset: String? = null,
    val type: Int = 8,
    val group: Long = 0L,
    val latestChapterTitle: String? = null,
    val latestChapterTime: Long = System.currentTimeMillis(),
    val lastCheckTime: Long = System.currentTimeMillis(),
    val lastCheckCount: Int = 0,
    val totalChapterNum: Int = 0,
    val durChapterTitle: String? = null,
    val durChapterIndex: Int = 0,
    val durVolumeIndex: Int = 0,
    val chapterInVolumeIndex: Int = 0,
    val durChapterPos: Int = 0,
    val durChapterTime: Long = System.currentTimeMillis(),
    val wordCount: String? = null,
    val canUpdate: Boolean = true,
    val order: Int = 0,
    val originOrder: Int = 0,
    val variable: String? = null,
    val readConfig: LegadoReadConfig? = null,
    val syncTime: Long = 0L,
    val persistedCoverUrl: String? = null,
    @Transient val rawJson: String = "",
)

data class LegadoBookChapter(
    val url: String = "",
    val title: String = "",
    val isVolume: Boolean = false,
    val baseUrl: String = "",
    val bookUrl: String = "",
    val index: Int = 0,
    val isVip: Boolean = false,
    val isPay: Boolean = false,
    val resourceUrl: String? = null,
    val tag: String? = null,
    val wordCount: String? = null,
    val start: Long? = null,
    val end: Long? = null,
    val startFragmentId: String? = null,
    val endFragmentId: String? = null,
    val variable: String? = null,
    val imgUrl: String? = null,
    @Transient val rawJson: String = "",
)

data class LegadoSearchBook(
    val bookUrl: String = "",
    val origin: String = "",
    val originName: String = "",
    val type: Int = 8,
    val name: String = "",
    val author: String = "",
    val kind: String? = null,
    val coverUrl: String? = null,
    val intro: String? = null,
    val wordCount: String? = null,
    val latestChapterTitle: String? = null,
    val tocUrl: String = "",
    val time: Long = System.currentTimeMillis(),
    val variable: String? = null,
    val originOrder: Int = 0,
    val chapterWordCountText: String? = null,
    val chapterWordCount: Int = -1,
    val respondTime: Int = -1,
    @Transient val rawJson: String = "",
)

data class LegadoReadConfig(
    val reverseToc: Boolean = false,
    val reverseTocDisplay: Boolean = false,
    val tocExpanded: Boolean = true,
    val pageAnim: Int? = null,
    val reSegment: Boolean = false,
    val imageStyle: String? = null,
    val useReplaceRule: Boolean? = null,
    val delTag: Long = 0L,
    val ttsEngine: String? = null,
    val splitLongChapter: Boolean = true,
    val readSimulating: Boolean = false,
    val startDate: java.time.LocalDate? = null,
    val startChapter: Int? = null,
    val dailyChapters: Int = 3,
    val openCredits: Int = 0,
    val closeCredits: Int = 0,
    val playMode: Int = 0,
    val playSpeed: Float = 1.0f,
    val useGlobalAudioSkip: Boolean = false,
    val manualReplaceRuleIds: List<Long> = emptyList(),
    val paragraphAnchor: LegadoParagraphAnchor? = null,
)

data class LegadoParagraphAnchor(
    val chapterUrl: String = "",
    val itemId: String = "",
    val chapterPosition: Int = 0,
)

/**
 * JSON boundary for pinned upstream model fixtures. Decoders retain the exact input
 * bytes-as-text; encodeLossless returns that original document instead of rebuilding
 * it from a projection, so unknown top-level/nested properties and explicit nulls
 * survive import/export. This does not claim Room/Parcelable parity.
 */
object LegadoUpstreamModelJson {
    private val gson = com.google.gson.GsonBuilder()
        .registerTypeAdapter(
            java.time.LocalDate::class.java,
            object : com.google.gson.JsonDeserializer<java.time.LocalDate>,
                com.google.gson.JsonSerializer<java.time.LocalDate> {
                override fun deserialize(
                    json: com.google.gson.JsonElement,
                    typeOfT: java.lang.reflect.Type,
                    context: com.google.gson.JsonDeserializationContext,
                ): java.time.LocalDate? =
                    if (json.isJsonNull) null else java.time.LocalDate.parse(json.asString)

                override fun serialize(
                    src: java.time.LocalDate,
                    typeOfSrc: java.lang.reflect.Type,
                    context: com.google.gson.JsonSerializationContext,
                ): com.google.gson.JsonElement = com.google.gson.JsonPrimitive(src.toString())
            }
        )
        .create()

    fun decodeBook(rawJson: String): LegadoBook {
        val root = objectRoot(rawJson, "Book")
        validate(root,
            strings = setOf("bookUrl", "tocUrl", "origin", "originName", "name", "author", "kind", "customTag", "coverUrl", "customCoverUrl", "intro", "customIntro", "charset", "latestChapterTitle", "durChapterTitle", "wordCount", "variable", "persistedCoverUrl"),
            integers = setOf("type", "lastCheckCount", "totalChapterNum", "durChapterIndex", "durVolumeIndex", "chapterInVolumeIndex", "durChapterPos", "order", "originOrder"),
            longs = setOf("group", "latestChapterTime", "lastCheckTime", "durChapterTime", "syncTime"),
            booleans = setOf("canUpdate"),
            objects = setOf("readConfig"),
            nonNull = setOf("bookUrl", "tocUrl", "origin", "originName", "name", "author", "type", "group", "latestChapterTime", "lastCheckTime", "lastCheckCount", "totalChapterNum", "durChapterIndex", "durVolumeIndex", "chapterInVolumeIndex", "durChapterPos", "durChapterTime", "canUpdate", "order", "originOrder", "syncTime")
        )
        root.get("readConfig")?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonObject) { "Book.readConfig must be an object or null" }
            decodeReadConfig(it.toString())
        }
        return gson.fromJson(root, LegadoBook::class.java).copy(rawJson = rawJson)
    }

    fun decodeBookChapter(rawJson: String): LegadoBookChapter {
        val root = objectRoot(rawJson, "BookChapter")
        validate(root,
            strings = setOf("url", "title", "baseUrl", "bookUrl", "resourceUrl", "tag", "wordCount", "startFragmentId", "endFragmentId", "variable", "imgUrl"),
            integers = setOf("index"),
            longs = setOf("start", "end"),
            booleans = setOf("isVolume", "isVip", "isPay"),
            nonNull = setOf("url", "title", "isVolume", "baseUrl", "bookUrl", "index", "isVip", "isPay")
        )
        return gson.fromJson(root, LegadoBookChapter::class.java).copy(rawJson = rawJson)
    }

    fun decodeSearchBook(rawJson: String): LegadoSearchBook {
        val root = objectRoot(rawJson, "SearchBook")
        validate(root,
            strings = setOf("bookUrl", "origin", "originName", "name", "author", "kind", "coverUrl", "intro", "wordCount", "latestChapterTitle", "tocUrl", "variable", "chapterWordCountText"),
            integers = setOf("type", "originOrder", "chapterWordCount", "respondTime"),
            longs = setOf("time"),
            nonNull = setOf("bookUrl", "origin", "originName", "type", "name", "author", "tocUrl", "time", "originOrder", "chapterWordCount", "respondTime")
        )
        return gson.fromJson(root, LegadoSearchBook::class.java).copy(rawJson = rawJson)
    }

    fun decodeReadConfig(rawJson: String): LegadoReadConfig {
        val root = objectRoot(rawJson, "ReadConfig")
        validate(root,
            strings = setOf("imageStyle", "ttsEngine", "startDate"),
            integers = setOf("pageAnim", "startChapter", "dailyChapters", "openCredits", "closeCredits", "playMode"),
            longs = setOf("delTag"),
            decimals = setOf("playSpeed"),
            booleans = setOf("reverseToc", "reverseTocDisplay", "tocExpanded", "reSegment", "useReplaceRule", "splitLongChapter", "readSimulating", "useGlobalAudioSkip"),
            arrays = setOf("manualReplaceRuleIds"),
            objects = setOf("paragraphAnchor"),
            nonNull = setOf("reverseToc", "reverseTocDisplay", "tocExpanded", "reSegment", "delTag", "splitLongChapter", "readSimulating", "dailyChapters", "openCredits", "closeCredits", "playMode", "playSpeed", "useGlobalAudioSkip", "manualReplaceRuleIds")
        )
        root.get("manualReplaceRuleIds")?.takeUnless { it.isJsonNull }?.asJsonArray?.forEach {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber &&
                runCatching { it.asBigDecimal.longValueExact() }.isSuccess) {
                "ReadConfig.manualReplaceRuleIds must contain integers"
            }
        }
        root.get("paragraphAnchor")?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonObject) { "ReadConfig.paragraphAnchor must be an object or null" }
            val anchor = it.asJsonObject
            validate(anchor,
                strings = setOf("chapterUrl", "itemId"),
                integers = setOf("chapterPosition"),
                nonNull = setOf("chapterUrl", "itemId", "chapterPosition")
            )
        }
        return gson.fromJson(root, LegadoReadConfig::class.java)
    }

    fun decodeBooks(rawJson: String): List<LegadoBook> =
        decodeArrayOrSingle(rawJson, ::decodeBook)

    fun decodeBookChapters(rawJson: String): List<LegadoBookChapter> =
        decodeArrayOrSingle(rawJson, ::decodeBookChapter)

    fun decodeSearchBooks(rawJson: String): List<LegadoSearchBook> =
        decodeArrayOrSingle(rawJson, ::decodeSearchBook)

    fun encodeBooksLossless(books: List<LegadoBook>): String =
        books.joinToString(prefix = "[", postfix = "]") { encodeLossless(it.rawJson, it) }

    fun encodeBookChaptersLossless(chapters: List<LegadoBookChapter>): String =
        chapters.joinToString(prefix = "[", postfix = "]") { encodeLossless(it.rawJson, it) }

    fun encodeSearchBooksLossless(books: List<LegadoSearchBook>): String =
        books.joinToString(prefix = "[", postfix = "]") { encodeLossless(it.rawJson, it) }

    fun encodeLossless(rawJson: String, projectedValue: Any): String =
        rawJson.takeIf { it.isNotEmpty() } ?: gson.toJson(projectedValue)

    internal fun validateBookSource(root: com.google.gson.JsonObject) {
        validate(root,
            strings = setOf("bookSourceUrl", "bookSourceName", "bookSourceGroup", "bookUrlPattern", "jsLib", "concurrentRate", "header", "loginUrl", "loginUi", "loginCheckJs", "coverDecodeJs", "bookSourceComment", "variableComment", "exploreUrl", "exploreScreen", "searchUrl", "mainJs"),
            integers = setOf("bookSourceType", "customOrder", "weight"),
            longs = setOf("lastUpdateTime", "respondTime"),
            booleans = setOf("enabled", "enabledExplore", "enabledCookieJar", "eventListener", "customButton"),
            nonNull = setOf("bookSourceUrl", "bookSourceName", "bookSourceType", "customOrder", "enabled", "enabledExplore", "lastUpdateTime", "respondTime", "weight", "eventListener", "customButton")
        )
        val ruleStringFields = mapOf(
            "ruleExplore" to setOf("bookList", "name", "author", "intro", "kind", "lastChapter", "updateTime", "bookUrl", "coverUrl", "wordCount"),
            "ruleSearch" to setOf("checkKeyWord", "bookList", "name", "author", "intro", "kind", "lastChapter", "updateTime", "bookUrl", "coverUrl", "wordCount"),
            "ruleBookInfo" to setOf("init", "name", "author", "intro", "kind", "lastChapter", "updateTime", "coverUrl", "tocUrl", "wordCount", "canReName", "downloadUrls"),
            "ruleToc" to setOf("preUpdateJs", "chapterList", "chapterName", "chapterUrl", "formatJs", "isVolume", "isVip", "isPay", "updateTime", "nextTocUrl"),
            "ruleContent" to setOf("content", "subContent", "title", "nextContentUrl", "webJs", "sourceRegex", "replaceRegex", "imageStyle", "imageDecode", "payAction", "callBackJs", "contentBatch"),
            "ruleReview" to setOf("reviewUrl", "avatarRule", "contentRule", "postTimeRule", "reviewQuoteUrl", "voteUpUrl", "voteDownUrl", "postReviewUrl", "postQuoteUrl", "deleteUrl", "reviewSummaryUrl", "summaryListRule", "summaryParagraphIndexRule", "summaryParagraphDataRule", "summaryCountRule", "reviewDetailUrl", "reviewDetailNextPageUrl", "detailListRule", "detailIdRule", "detailAvatarRule", "detailNameRule", "detailBadgeRule", "detailContentRule", "replyListRule", "replyIdRule", "replyAvatarRule", "replyNameRule", "replyBadgeRule", "replyContentRule")
        )
        ruleStringFields.forEach { (key, fields) ->
            root.get(key)?.takeUnless { it.isJsonNull }?.let { value ->
                val parsed = if (value.isJsonObject) value else if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                    runCatching { JsonParser.parseString(value.asString) }.getOrNull()
                } else null
                require(parsed?.isJsonObject == true) { "BookSource.$key must be an object or legacy JSON object string" }
                validate(parsed.asJsonObject, strings = fields)
                if (key == "ruleContent") {
                    validate(parsed.asJsonObject, integers = setOf("maxBatchSize"))
                }
                if (key == "ruleReview") {
                    validate(parsed.asJsonObject, booleans = setOf("enabled"), nonNull = setOf("enabled"))
                }
            }
        }
    }

    private fun objectRoot(rawJson: String, label: String): com.google.gson.JsonObject {
        val root = JsonParser.parseString(rawJson)
        require(root.isJsonObject) { "Legado $label must be a JSON object" }
        return root.asJsonObject
    }

    private fun <T : Any> decodeArrayOrSingle(rawJson: String, decoder: (String) -> T): List<T> {
        val root = JsonParser.parseString(rawJson)
        return when {
            root.isJsonArray -> root.asJsonArray.map { decoder(it.toString()) }
            root.isJsonObject -> listOf(decoder(root.toString()))
            else -> throw IllegalArgumentException("Expected a JSON object or array")
        }
    }

    private fun validate(
        root: com.google.gson.JsonObject,
        strings: Set<String> = emptySet(),
        integers: Set<String> = emptySet(),
        longs: Set<String> = emptySet(),
        decimals: Set<String> = emptySet(),
        booleans: Set<String> = emptySet(),
        objects: Set<String> = emptySet(),
        arrays: Set<String> = emptySet(),
        nonNull: Set<String> = emptySet(),
    ) {
        nonNull.forEach { key ->
            if (root.has(key)) require(!root.get(key).isJsonNull) { "Field '$key' cannot be null" }
        }
        strings.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isString) { "Field '$key' must be a string or null" }
        } }
        booleans.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isBoolean) { "Field '$key' must be a boolean or null" }
        } }
        integers.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber &&
                runCatching { it.asBigDecimal.intValueExact() }.isSuccess) { "Field '$key' must be an integer or null" }
        } }
        longs.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber &&
                runCatching { it.asBigDecimal.longValueExact() }.isSuccess) { "Field '$key' must be a long integer or null" }
        } }
        decimals.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber) { "Field '$key' must be numeric or null" }
        } }
        objects.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonObject) { "Field '$key' must be an object or null" }
        } }
        arrays.forEach { key -> root.get(key)?.takeUnless { it.isJsonNull }?.let {
            require(it.isJsonArray) { "Field '$key' must be an array or null" }
        } }
    }
}
