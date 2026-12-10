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

    fun decodeBook(rawJson: String): LegadoBook =
        gson.fromJson(rawJson, LegadoBook::class.java).copy(rawJson = rawJson)

    fun decodeBookChapter(rawJson: String): LegadoBookChapter =
        gson.fromJson(rawJson, LegadoBookChapter::class.java).copy(rawJson = rawJson)

    fun decodeSearchBook(rawJson: String): LegadoSearchBook =
        gson.fromJson(rawJson, LegadoSearchBook::class.java).copy(rawJson = rawJson)

    fun decodeReadConfig(rawJson: String): LegadoReadConfig =
        gson.fromJson(rawJson, LegadoReadConfig::class.java)

    fun encodeLossless(rawJson: String, projectedValue: Any): String =
        rawJson.takeIf { it.isNotEmpty() } ?: gson.toJson(projectedValue)
}
