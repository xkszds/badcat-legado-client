package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Typed projection of LegadoTeam/legado BookSource at
 * 330e606c4d57e08adc056ff8ab7a4132c784da9a.
 *
 * This is a data/serialization contract only. It deliberately does not claim
 * to implement BaseSource services, Room/Parcelable behavior, or rule execution.
 */
data class LegadoUpstreamBookSource(
    val bookSourceUrl: String,
    val bookSourceName: String,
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
) {
    companion object {
        private val gson = Gson()
        private val ruleFields = listOf(
            "ruleExplore", "ruleSearch", "ruleBookInfo", "ruleToc", "ruleContent", "ruleReview"
        )

        /**
         * Decode the exact upstream field names. Legacy exports may encode nested
         * rule objects as JSON strings; normalize those before typed decoding.
         */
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
            val decoded = gson.fromJson(normalized, LegadoUpstreamBookSource::class.java)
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
