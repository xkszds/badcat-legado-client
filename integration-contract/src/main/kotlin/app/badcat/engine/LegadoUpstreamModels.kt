package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.ToNumberPolicy
import com.google.gson.reflect.TypeToken
import com.google.gson.JsonDeserializer
import com.google.gson.JsonSerializer
import com.google.gson.JsonNull
import com.google.gson.JsonPrimitive
import com.google.gson.JsonParser
import java.time.LocalDate
import kotlin.math.ceil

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
    // Pinned upstream BookSource.equals/hashCode use bookSourceUrl identity.
    override fun equals(other: Any?): Boolean =
        other is LegadoUpstreamBookSource && other.bookSourceUrl == bookSourceUrl

    override fun hashCode(): Int = bookSourceUrl.hashCode()

    companion object {
        private val gson = LegadoUpstreamModelJson.gson

        /** Decode upstream BookSource fields through the pinned Gson and rule adapters. */
        fun decode(rawJson: String): LegadoUpstreamBookSource {
            val root = JsonParser.parseString(rawJson)
            require(root.isJsonObject) { "Legado BookSource must be a JSON object" }
            return gson.fromJson(root, LegadoUpstreamBookSource::class.java).copy(rawJson = rawJson)
        }
    }
}
private fun upstreamRuleProjectionFields(type: Class<*>): List<java.lang.reflect.Field> =
    type.declaredFields.filterNot { field ->
        java.lang.reflect.Modifier.isStatic(field.modifiers) ||
            java.lang.reflect.Modifier.isTransient(field.modifiers) ||
            field.isSynthetic
    }

private fun upstreamRuleEquals(value: Any, other: Any?): Boolean {
    if (value === other) return true
    if (other == null || value.javaClass != other.javaClass) return false
    return upstreamRuleProjectionFields(value.javaClass).all { field ->
        field.isAccessible = true
        field.get(value) == field.get(other)
    }
}

private fun upstreamRuleHashCode(value: Any): Int {
    var result = 1
    upstreamRuleProjectionFields(value.javaClass).forEach { field ->
        field.isAccessible = true
        result = 31 * result + (field.get(value)?.hashCode() ?: 0)
    }
    return result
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
    @Transient val rawJson: String = ""
) {
    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}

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
    @Transient val rawJson: String = ""
) {
    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}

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
    @Transient val rawJson: String = ""
) {
    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}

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
    @Transient val rawJson: String = ""
) {
    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}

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
    @Transient val rawJson: String = ""
) {
    // Match pinned upstream ContentRule.toString(): the transient lossless wire
    // snapshot is not part of the Java/Rhino-facing rule representation.
    override fun toString(): String = buildString {
        append("ContentRule(content=$content, subContent=$subContent, title=$title, ")
        append("nextContentUrl=$nextContentUrl, webJs=$webJs, sourceRegex=$sourceRegex, ")
        append("replaceRegex=$replaceRegex, imageStyle=$imageStyle, imageDecode=$imageDecode, ")
        append("payAction=$payAction, callBackJs=$callBackJs")
        if (contentBatch != null || maxBatchSize != null) {
            append(", contentBatch=$contentBatch, maxBatchSize=$maxBatchSize")
        }
        append(')')
    }

    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}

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
    @Transient val rawJson: String = ""
) {
    override fun equals(other: Any?): Boolean = upstreamRuleEquals(this, other)
    override fun hashCode(): Int = upstreamRuleHashCode(this)
}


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
    // Captures the decoded projection so dynamic System.currentTimeMillis()
    // constructor defaults do not appear as edits on later serialization.
    @Transient val rawProjectionJson: String = "",
) {
    // Pinned upstream Book.equals/hashCode use bookUrl identity, not all fields.
    override fun equals(other: Any?): Boolean =
        other is LegadoBook && other.bookUrl == bookUrl

    override fun hashCode(): Int = bookUrl.hashCode()

    /**
     * Mirrors Book.config's value when a legacy book row has no readConfig column.
     * The persisted ReadConfig model itself still defaults useGlobalAudioSkip=false.
     */
    fun effectiveReadConfig(): LegadoReadConfig =
        readConfig ?: LegadoReadConfig(useGlobalAudioSkip = true)
}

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
) {
    // Pinned upstream BookChapter.equals/hashCode use url identity only.
    override fun equals(other: Any?): Boolean =
        other is LegadoBookChapter && other.url == url

    override fun hashCode(): Int = url.hashCode()
}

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
    // Room projections need a stable baseline for the dynamic upstream time default.
    @Transient val rawProjectionJson: String = "",
) : Comparable<LegadoSearchBook> {
    // Pinned upstream SearchBook.equals/hashCode use bookUrl identity.
    override fun equals(other: Any?): Boolean =
        other is LegadoSearchBook && other.bookUrl == bookUrl

    override fun hashCode(): Int = bookUrl.hashCode()

    // SearchBook ordering is descending originOrder in the pinned upstream model.
    override fun compareTo(other: LegadoSearchBook): Int = other.originOrder - originOrder
}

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
    @Transient val rawJson: String = "",
)

data class LegadoParagraphAnchor(
    val chapterUrl: String,
    val itemId: String,
    val chapterPosition: Int,
)

/**
 * JSON boundary for pinned upstream model fixtures. Decoders retain the exact input
 * bytes-as-text; encodeLossless returns that original document instead of rebuilding
 * it from a projection, so unknown top-level/nested properties and explicit nulls
 * survive import/export. This does not claim Room/Parcelable parity.
 */
/**
 * Pinned integer flag contracts from upstream constant/BookType.kt.
 * Book.type is a bit field, not a closed enum: multiple media flags may coexist
 * with status/local flags, so callers must preserve unknown bits.
 */
object LegadoBookType {
    const val VIDEO = 0b100
    const val TEXT = 0b1000
    const val UPDATE_ERROR = 0b10000
    const val AUDIO = 0b100000
    const val IMAGE = 0b1000000
    const val WEB_FILE = 0b10000000
    const val LOCAL = 0b100000000
    const val ARCHIVE = 0b1000000000
    const val NOT_SHELF = 0b100_0000_0000

    const val LOCAL_TAG = "loc_book"
    const val WEBDAV_TAG_PREFIX = "webDav::"

    const val ALL_BOOK_TYPE = 236
    const val ALL_BOOK_TYPE_LOCAL = 492

    fun sameBookTypeLocal(actual: Int, requested: Int): Boolean =
        (actual and ALL_BOOK_TYPE_LOCAL) == (requested and ALL_BOOK_TYPE_LOCAL)
}

/** Pinned source-category values from upstream constant/BookSourceType.kt. */
object LegadoBookSourceType {
    const val DEFAULT = 0
    const val AUDIO = 1
    const val IMAGE = 2
    const val FILE = 3
    const val VIDEO = 4
}

enum class LegadoBookSourceRuleKind(val projectionType: Class<*>) {
    EXPLORE(LegadoExploreRule::class.java),
    SEARCH(LegadoSearchRule::class.java),
    BOOK_INFO(LegadoBookInfoRule::class.java),
    TOC(LegadoTocRule::class.java),
    CONTENT(LegadoContentRule::class.java),
    REVIEW(LegadoReviewRule::class.java),
}

object LegadoUpstreamModelJson {
    // Pinned INITIAL_GSON/GSON conversion semantics from GsonExtensions.kt.
    private val initialGson = GsonBuilder()
        .registerTypeAdapter(
            object : TypeToken<Map<String?, Any?>?>() {}.type,
            JsonDeserializer<Map<String?, Any?>?> { json, _, _ ->
                readUntypedMap(json)
            }
        )
        .registerTypeAdapter(
            String::class.java,
            JsonDeserializer<String?> { json, _, _ ->
                when {
                    json.isJsonNull -> null
                    json.isJsonPrimitive -> json.asString
                    else -> json.toString()
                }
            }
        )
        .registerTypeAdapter(
            Int::class.java,
            JsonDeserializer<Int?> { json, _, _ ->
                if (json.isJsonPrimitive && json.asJsonPrimitive.isNumber) json.asNumber.toInt()
                else null
            }
        )
        // Kotlin nullable Int properties are boxed java.lang.Integer fields.
        .registerTypeAdapter(
            Int::class.javaObjectType,
            JsonDeserializer<Int?> { json, _, _ ->
                if (json.isJsonPrimitive && json.asJsonPrimitive.isNumber) json.asNumber.toInt()
                else null
            }
        )
        .registerTypeAdapter(
            LocalDate::class.java,
            object : JsonDeserializer<LocalDate?>, JsonSerializer<LocalDate?> {
                override fun deserialize(
                    json: com.google.gson.JsonElement,
                    typeOfT: java.lang.reflect.Type,
                    context: com.google.gson.JsonDeserializationContext,
                ): LocalDate? {
                    return when {
                        json.isJsonNull -> null
                        json.isJsonPrimitive && json.asJsonPrimitive.isString ->
                            runCatching { LocalDate.parse(json.asString) }.getOrNull()
                        json.isJsonObject -> {
                            val fields = json.asJsonObject
                            fun part(key: String): Int? = fields.get(key)?.let { field ->
                                if (field.isJsonNull || !field.isJsonPrimitive) null
                                else runCatching { field.asString.toInt() }.getOrNull()
                            }
                            val year = part("year")
                            val month = part("month")
                            val day = part("day")
                            if (year == null || month == null || day == null) null
                            else runCatching { LocalDate.of(year, month, day) }.getOrNull()
                        }
                        else -> null
                    }
                }

                override fun serialize(
                    src: LocalDate?,
                    typeOfSrc: java.lang.reflect.Type,
                    context: com.google.gson.JsonSerializationContext,
                ): com.google.gson.JsonElement =
                    src?.let { JsonPrimitive(it.toString()) } ?: JsonNull.INSTANCE
            }
        )
        .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create()

    /**
     * Mirrors INITIAL_GSON's MapDeserializerDoubleAsIntFix. Untyped JSON maps
     * must retain integral numbers as Long (rather than Gson's default Double),
     * including recursively nested objects and arrays.
     */
    private fun readUntypedMap(json: com.google.gson.JsonElement): Map<String?, Any?>? =
        readUntypedValue(json) as? Map<String?, Any?>

    private fun readUntypedValue(json: com.google.gson.JsonElement): Any? = when {
        json.isJsonNull -> null
        json.isJsonArray -> json.asJsonArray.map(::readUntypedValue)
        json.isJsonObject -> linkedMapOf<String, Any?>().apply {
            json.asJsonObject.entrySet().forEach { (key, value) ->
                put(key, readUntypedValue(value))
            }
        }
        json.isJsonPrimitive -> {
            val primitive = json.asJsonPrimitive
            when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isString -> primitive.asString
                primitive.isNumber -> {
                    // Match the pinned upstream MapDeserializerDoubleAsIntFix exactly.
                    // Its ceil(Double) comparison intentionally follows Gson Number
                    // conversion semantics, including fractional tokens that round to
                    // an integral Double and extreme exponent underflow.
                    val number = primitive.asNumber
                    if (ceil(number.toDouble()) == number.toLong().toDouble()) {
                        number.toLong()
                    } else {
                        number.toDouble()
                    }
                }
                else -> null
            }
        }
        else -> null
    }

    private fun <T : Any> ruleAdapter(
        type: Class<T>,
        retainRawJson: (T, String) -> T,
    ) = JsonDeserializer<T?> { json, _, _ ->
        // Pinned rule adapters branch on JsonPrimitive, not only strings:
        // they pass primitive.asString back through INITIAL_GSON. Numeric/boolean
        // primitives therefore fail object decoding; arrays/null return null.
        val raw = when {
            json.isJsonObject -> json.toString()
            json.isJsonPrimitive -> json.asString
            else -> null
        }
        val decoded = when {
            json.isJsonObject -> initialGson.fromJson(json, type)
            json.isJsonPrimitive -> initialGson.fromJson(json.asString, type)
            else -> null
        }
        if (decoded == null || raw == null) null else retainRawJson(decoded, raw)
    }

    internal val gson = initialGson.newBuilder()
        .registerTypeAdapter(LegadoExploreRule::class.java, ruleAdapter(LegadoExploreRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .registerTypeAdapter(LegadoSearchRule::class.java, ruleAdapter(LegadoSearchRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .registerTypeAdapter(LegadoBookInfoRule::class.java, ruleAdapter(LegadoBookInfoRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .registerTypeAdapter(LegadoTocRule::class.java, ruleAdapter(LegadoTocRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .registerTypeAdapter(LegadoContentRule::class.java, ruleAdapter(LegadoContentRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .registerTypeAdapter(LegadoReviewRule::class.java, ruleAdapter(LegadoReviewRule::class.java) { v, raw -> v.copy(rawJson = raw) })
        .create()

    fun decodeBook(rawJson: String): LegadoBook {
        val root = objectRoot(rawJson, "Book")
        val decoded = gson.fromJson(root, LegadoBook::class.java)
        // Gson decodes the nested ReadConfig values but its transient rawJson
        // field is intentionally not populated. Capture that nested wire object
        // before Room's independent ReadConfig converter persists it.
        val readConfig = decoded.readConfig?.let { config ->
            val nested = root.get("readConfig")
            if (nested?.isJsonObject == true) config.copy(rawJson = nested.toString()) else config
        }
        return decoded.copy(
            readConfig = readConfig,
            rawJson = rawJson,
            rawProjectionJson = gson.toJsonTree(decoded).toString(),
        )
    }

    fun decodeBookChapter(rawJson: String): LegadoBookChapter {
        val root = objectRoot(rawJson, "BookChapter")
        return gson.fromJson(root, LegadoBookChapter::class.java).copy(rawJson = rawJson)
    }

    fun decodeSearchBook(rawJson: String): LegadoSearchBook {
        val root = objectRoot(rawJson, "SearchBook")
        val decoded = gson.fromJson(root, LegadoSearchBook::class.java)
        return decoded.copy(
            rawJson = rawJson,
            rawProjectionJson = gson.toJsonTree(decoded).toString(),
        )
    }

    /**
     * Reattach the exact Room projection as the no-op serialization baseline.
     * The typed row is the persisted value of upstream constructor defaults
     * which may be dynamic (for example System.currentTimeMillis()) and absent
     * from the original wire document.
     */
    fun withBookProjectionSnapshot(book: LegadoBook, rawJson: String): LegadoBook =
        book.copy(
            rawJson = rawJson,
            rawProjectionJson = gson.toJsonTree(book).toString(),
        )

    fun withSearchBookProjectionSnapshot(
        searchBook: LegadoSearchBook,
        rawJson: String,
    ): LegadoSearchBook = searchBook.copy(
        rawJson = rawJson,
        rawProjectionJson = gson.toJsonTree(searchBook).toString(),
    )

    fun decodeReadConfig(rawJson: String): LegadoReadConfig {
        val root = objectRoot(rawJson, "ReadConfig")
        return gson.fromJson(root, LegadoReadConfig::class.java).copy(rawJson = rawJson)
    }

    /**
     * Mirrors Book.Converters.stringToReadConfig at the pinned upstream revision.
     * Room treats null, JSON null, malformed JSON, and incompatible payloads as no
     * per-book override; the caller then applies Book.config's runtime defaults.
     */
    fun decodeReadConfigColumn(json: String?): LegadoReadConfig? {
        if (json == null) return null
        return runCatching {
            val root = JsonParser.parseString(json)
            if (root.isJsonNull) null else decodeReadConfig(json)
        }.getOrNull()
    }

    /**
     * Mirrors Book.Converters.readConfigToString. A null config is stored as the
     * JSON string "null"; existing configs use lossless merge so future fields survive.
     */
    fun encodeReadConfigColumn(config: LegadoReadConfig?): String =
        if (config == null) "null"
        else encodeReadConfigLossless(config)

    fun encodeReadConfigLossless(config: LegadoReadConfig): String =
        encodeLossless(config.rawJson, config)

    fun decodeBookSourceRuleColumn(
        kind: LegadoBookSourceRuleKind,
        json: String?,
    ): Any? = runCatching {
        require(json != null) { "Book-source rule column is null" }
        val root = JsonParser.parseString(json)
        val raw = if (root.isJsonPrimitive && root.asJsonPrimitive.isString) {
            root.asString
        } else {
            json
        }
        when (kind) {
            LegadoBookSourceRuleKind.EXPLORE ->
                gson.fromJson(raw, LegadoExploreRule::class.java)?.copy(rawJson = raw)
            LegadoBookSourceRuleKind.SEARCH ->
                gson.fromJson(raw, LegadoSearchRule::class.java)?.copy(rawJson = raw)
            LegadoBookSourceRuleKind.BOOK_INFO ->
                gson.fromJson(raw, LegadoBookInfoRule::class.java)?.copy(rawJson = raw)
            LegadoBookSourceRuleKind.TOC ->
                gson.fromJson(raw, LegadoTocRule::class.java)?.copy(rawJson = raw)
            LegadoBookSourceRuleKind.CONTENT ->
                gson.fromJson(raw, LegadoContentRule::class.java)?.copy(rawJson = raw)
            LegadoBookSourceRuleKind.REVIEW ->
                gson.fromJson(raw, LegadoReviewRule::class.java)?.copy(rawJson = raw)
        }
    }.getOrNull()

    fun encodeBookSourceRuleColumn(
        kind: LegadoBookSourceRuleKind,
        rule: Any?,
    ): String {
        require(rule == null || kind.projectionType.isInstance(rule)) {
            "Rule value does not match ${kind.name} column type"
        }
        val value = rule ?: return "null"
        return encodeLossless(rawJsonOfNestedProjection(value).orEmpty(), value)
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

    /**
     * Carries forward fields unknown to this client when a newer model snapshot
     * replaces an older persisted snapshot. Incoming values always win for keys
     * they contain (including explicit null); old unknown keys are copied only
     * when absent. Known nested model objects are merged recursively.
     */
    fun mergeUnknownFields(
        existingRawJson: String,
        incomingRawJson: String,
        projectedValue: Any,
    ): String {
        if (existingRawJson.isBlank()) return incomingRawJson
        if (incomingRawJson.isBlank()) return existingRawJson
        val existing = runCatching { JsonParser.parseString(existingRawJson) }.getOrNull()
        val incoming = runCatching { JsonParser.parseString(incomingRawJson) }.getOrNull()
        if (existing?.isJsonObject != true || incoming?.isJsonObject != true) {
            return incomingRawJson
        }
        val changed = mergeUnknownObjectFields(
            existing.asJsonObject, incoming.asJsonObject, projectedValue.javaClass, projectedValue
        )
        // A merge that adds no missing fields must not normalize the incoming wire
        // document. This keeps the exact whitespace, escaping and numeric spelling
        // intact through Room snapshot refreshes as well as direct model round-trips.
        return if (changed) incoming.asJsonObject.toString() else incomingRawJson
    }

    private fun mergeUnknownObjectFields(
        existing: com.google.gson.JsonObject,
        incoming: com.google.gson.JsonObject,
        modelType: Class<*>,
        projectedValueForMerge: Any,
    ): Boolean {
        var changed = false
        val knownFields = modelType.declaredFields.filterNot {
            java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                it.isSynthetic
        }.associateBy { it.name }

        existing.entrySet().forEach { (name, oldValue) ->
            val field = knownFields[name]
            if (field == null) {
                if (!incoming.has(name)) {
                    incoming.add(name, oldValue.deepCopy())
                    changed = true
                }
            } else if (field.type.name.startsWith("app.badcat.engine.")) {
                val oldNested = nestedObject(oldValue) ?: return@forEach
                field.isAccessible = true
                val nestedProjection = field.get(projectedValueForMerge) ?: return@forEach
                if (!incoming.has(name)) {
                    // The caller may deliberately retain a local nested value (for
                    // example Book.readConfig) even when the incoming wire snapshot
                    // omits that field. Keep its original nested wire data intact.
                    incoming.add(name, oldValue.deepCopy())
                    changed = true
                } else {
                    val newNested = nestedObject(incoming.get(name)) ?: return@forEach
                    val nestedChanged = mergeUnknownObjectFields(
                        oldNested.first, newNested.first, field.type, nestedProjection
                    )
                    if (nestedChanged) {
                        incoming.add(
                            name,
                            if (newNested.second) JsonPrimitive(newNested.first.toString())
                            else newNested.first,
                        )
                        changed = true
                    }
                }
            }
        }
        return changed
    }

    private fun nestedObject(value: com.google.gson.JsonElement): Pair<com.google.gson.JsonObject, Boolean>? {
        val parsed = if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            runCatching { JsonParser.parseString(value.asString) }.getOrNull()
        } else value
        return if (parsed?.isJsonObject == true) {
            parsed.asJsonObject.deepCopy() to
                (value.isJsonPrimitive && value.asJsonPrimitive.isString)
        } else null
    }

    fun encodeLossless(rawJson: String, projectedValue: Any): String {
        if (rawJson.isEmpty()) return encodeFreshModel(projectedValue)
        val root = JsonParser.parseString(rawJson)
        require(root.isJsonObject) { "Lossless model source must be a JSON object" }
        val snapshot = rawProjectionSnapshotOf(projectedValue)
            ?.let { runCatching { JsonParser.parseString(it) }.getOrNull() }
        val baseline = snapshot?.let { gson.fromJson(it, projectedValue.javaClass) }
            ?: gson.fromJson(root, projectedValue.javaClass)
            ?: return gson.toJson(projectedValue)
        // A no-op round-trip must preserve the caller's exact wire text, including
        // whitespace, escaping and number spelling. For Book, the decode-time
        // projection prevents dynamic constructor defaults from looking like edits.
        val baselineJson = snapshot ?: gson.toJsonTree(baseline)
        if (baselineJson == gson.toJsonTree(projectedValue)) return rawJson
        return mergeKnownChanges(root.asJsonObject.deepCopy(), baseline, projectedValue).toString()
    }

    /**
     * A newly constructed parent may have no own wire snapshot while one of its
     * nested rule/ReadConfig projections still carries a decoded upstream snapshot.
     * Serialize those nested projections losslessly instead of letting Gson omit
     * their transient rawJson and silently discard future nested fields.
     */
    private fun encodeFreshModel(projectedValue: Any): String {
        val root = gson.toJsonTree(projectedValue)
        if (!root.isJsonObject) return gson.toJson(projectedValue)
        projectedValue.javaClass.declaredFields
            .filterNot {
                java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                    java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                    it.isSynthetic
            }
            .filter { it.type.name.startsWith("app.badcat.engine.") }
            .forEach { field ->
                field.isAccessible = true
                val nested = field.get(projectedValue) ?: return@forEach
                val nestedRaw = rawJsonOfNestedProjection(nested) ?: return@forEach
                val nestedJson = encodeLossless(nestedRaw, nested)
                root.asJsonObject.add(field.name, JsonParser.parseString(nestedJson))
            }
        return gson.toJson(root)
    }

    private fun rawJsonOfNestedProjection(value: Any): String? {
        val rawField = value.javaClass.declaredFields.firstOrNull {
            it.name == "rawJson" && it.type == String::class.java &&
                !java.lang.reflect.Modifier.isStatic(it.modifiers)
        } ?: return null
        return runCatching {
            rawField.isAccessible = true
            rawField.get(value) as? String
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun rawProjectionSnapshotOf(value: Any): String? {
        val field = value.javaClass.declaredFields.firstOrNull {
            it.name == "rawProjectionJson" && it.type == String::class.java &&
                java.lang.reflect.Modifier.isTransient(it.modifiers) &&
                !java.lang.reflect.Modifier.isStatic(it.modifiers)
        } ?: return null
        return runCatching {
            field.isAccessible = true
            field.get(value) as? String
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun mergeKnownChanges(
        original: com.google.gson.JsonObject,
        baseline: Any,
        current: Any,
    ): com.google.gson.JsonObject {
        val currentJson = gson.toJsonTree(current).asJsonObject
        current.javaClass.declaredFields
            .filterNot {
                java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                    java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                    it.isSynthetic
            }
            .forEach { field ->
                field.isAccessible = true
                val before = field.get(baseline)
                val after = field.get(current)
                if (before != after) {
                    val existing = original.get(field.name)
                    val nestedWire = when {
                        existing?.isJsonObject == true ->
                            existing.asJsonObject.deepCopy() to false
                        existing?.isJsonPrimitive == true && existing.asJsonPrimitive.isString -> {
                            val parsed = runCatching { JsonParser.parseString(existing.asString) }.getOrNull()
                            if (parsed?.isJsonObject == true) parsed.asJsonObject.deepCopy() to true else null
                        }
                        else -> after?.let(::rawJsonOfNestedProjection)?.let { raw ->
                            val parsed = runCatching { JsonParser.parseString(raw) }.getOrNull()
                            if (parsed?.isJsonObject == true) parsed.asJsonObject.deepCopy() to false else null
                        }
                    }
                    if (after != null &&
                        after.javaClass.name.startsWith("app.badcat.engine.") &&
                        nestedWire != null
                    ) {
                        // If the parent snapshot explicitly nulls/removes a nested
                        // model but the caller deliberately retains its typed value
                        // (e.g. the old local ReadConfig), use that nested model's
                        // own raw JSON as the baseline so its future fields survive.
                        val nestedBaseline = before ?: gson.fromJson(nestedWire.first, after.javaClass)
                        val merged = mergeKnownChanges(nestedWire.first, nestedBaseline, after)
                        original.add(
                            field.name,
                            if (nestedWire.second) JsonPrimitive(merged.toString()) else merged
                        )
                    } else {
                        val updated = currentJson.get(field.name)
                        if (updated == null || updated.isJsonNull) original.remove(field.name)
                        else original.add(field.name, updated.deepCopy())
                    }
                }
            }
        return original
    }

    private fun objectRoot(rawJson: String, label: String): com.google.gson.JsonObject {
        val root = JsonParser.parseString(rawJson)
        require(root.isJsonObject) { "Legado $label must be a JSON object" }
        return root.asJsonObject
    }

    private fun <T : Any> decodeArrayOrSingle(rawJson: String, decoder: (String) -> T): List<T> {
        val root = JsonParser.parseString(rawJson)
        return when {
            root.isJsonArray -> {
                require(root.asJsonArray.all { it.isJsonObject }) {
                    "Expected JSON object entries in array"
                }
                val rawItems = rawArrayItems(rawJson)
                require(rawItems.size == root.asJsonArray.size()) {
                    "Unable to preserve original JSON array item boundaries"
                }
                rawItems.map(decoder)
            }
            root.isJsonObject -> listOf(decoder(rawJson))
            else -> throw IllegalArgumentException("Expected a JSON object or array")
        }
    }

    /**
     * Extracts each top-level array value without reserializing it. Gson's
     * JsonElement.toString() normalizes whitespace and numeric spelling; retaining
     * the original object slice lets each model keep its exact source text.
     * The JSON parser validates syntax before this bounded lexical scan runs.
     */
    private fun rawArrayItems(rawJson: String): List<String> {
        val items = ArrayList<String>()
        var index = rawJson.indexOf('[')
        require(index >= 0) { "Expected a JSON array" }
        index++
        while (index < rawJson.length) {
            while (index < rawJson.length && rawJson[index].isWhitespace()) index++
            if (index >= rawJson.length || rawJson[index] == ']') break
            val start = index
            when (rawJson[index]) {
                '{', '[' -> {
                    var depth = 0
                    var inString = false
                    var escaped = false
                    while (index < rawJson.length) {
                        val ch = rawJson[index]
                        if (inString) {
                            when {
                                escaped -> escaped = false
                                ch == '\\' -> escaped = true
                                ch == '"' -> inString = false
                            }
                        } else {
                            when (ch) {
                                '"' -> inString = true
                                '{', '[' -> depth++
                                '}', ']' -> {
                                    depth--
                                    if (depth == 0) {
                                        index++
                                        break
                                    }
                                }
                            }
                        }
                        index++
                    }
                }
                '"' -> {
                    index++
                    var escaped = false
                    while (index < rawJson.length) {
                        val ch = rawJson[index]
                        if (escaped) escaped = false
                        else if (ch == '\\') escaped = true
                        else if (ch == '"') {
                            index++
                            break
                        }
                        index++
                    }
                }
                else -> {
                    while (
                        index < rawJson.length &&
                        rawJson[index] != ',' &&
                        rawJson[index] != ']' &&
                        !rawJson[index].isWhitespace()
                    ) {
                        index++
                    }
                }
            }
            val end = index
            if (end > start) items += rawJson.substring(start, end)
            while (index < rawJson.length && rawJson[index].isWhitespace()) index++
            if (index < rawJson.length && rawJson[index] == ',') index++
            else break
        }
        return items
    }

    fun decodeBookSourceImport(
        rawJson: String,
        allowSourceUrls: Boolean = true,
    ): LegadoBookSourceImportDocument {
        LegadoBookSourceCodec.validateImportDocumentBounds(rawJson)
        val root = JsonParser.parseString(rawJson)
        if (root.isJsonArray) {
            require(root.asJsonArray.all { it.isJsonObject }) {
                "Expected BookSource object entries in array"
            }
            require(root.asJsonArray.size() <= LegadoBookSourceCodec.MAX_SOURCES) {
                "Book-source document exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
            }
            val rawItems = rawArrayItems(rawJson)
            require(rawItems.size == root.asJsonArray.size()) {
                "Unable to preserve original BookSource array item boundaries"
            }
            return LegadoBookSourceImportDocument.Sources(rawItems.map(::decodeBookSourceObject))
        }
        require(root.isJsonObject) { "Expected a BookSource object, array, or sourceUrls wrapper" }
        val value = root.asJsonObject
        require(value.entrySet().size <= LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) {
            "Book-source import wrapper exceeds the ${LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE} field limit"
        }
        if (value.has("sourceUrls")) {
            require(allowSourceUrls) { "Source URL wrappers are not allowed in this import context" }
            val urls = value.get("sourceUrls")
            require(urls != null && urls.isJsonArray) { "sourceUrls must be an array" }
            require(urls.asJsonArray.size() <= LegadoBookSourceCodec.MAX_SOURCES) {
                "Source URL wrapper exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} entry limit"
            }
            val items = urls.asJsonArray.map { item ->
                require(!item.isJsonNull) { "sourceUrls cannot contain null" }
                val url = gson.fromJson(item, String::class.java)
                require(!url.isNullOrBlank()) { "sourceUrls cannot contain blank entries" }
                url
            }
            return LegadoBookSourceImportDocument.SourceUrls(items)
        }
        return LegadoBookSourceImportDocument.Sources(listOf(decodeBookSourceObject(rawJson)))
    }

    private fun decodeBookSourceObject(rawJson: String): LegadoUpstreamBookSource {
        val value = objectRoot(rawJson, "BookSource")
        require(value.entrySet().size <= LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) {
            "BookSource entry exceeds the ${LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE} field limit"
        }
        val source = LegadoUpstreamBookSource.decode(rawJson)
        require(source.bookSourceUrl.isNotBlank()) { "BookSource URL is required" }
        return source
    }

    fun encodeBookSourcesLossless(sources: List<LegadoUpstreamBookSource>): String =
        sources.joinToString(prefix = "[", postfix = "]") { encodeLossless(it.rawJson, it) }
}

sealed interface LegadoBookSourceImportDocument {
    data class Sources(val items: List<LegadoUpstreamBookSource>) : LegadoBookSourceImportDocument
    data class SourceUrls(val items: List<String>) : LegadoBookSourceImportDocument
}
