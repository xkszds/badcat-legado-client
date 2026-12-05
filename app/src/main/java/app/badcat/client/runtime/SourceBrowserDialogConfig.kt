package app.badcat.client.runtime

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Typed, nullable projection of the pinned BottomWebViewDialog.Config contract.
 *
 * Null means "leave the upstream/default behavior unchanged"; unknown JSON keys
 * are ignored like Gson's upstream data-class decoding. This parser validates
 * host-sensitive values before they can influence a Badcat-owned browser window.
 */
data class SourceBrowserDialogConfig(
    val state: Int? = null,
    val peekHeight: Int? = null,
    val isHideable: Boolean? = null,
    val skipCollapsed: Boolean? = null,
    val setHalfExpandedRatio: Float? = null,
    val setExpandedOffset: Int? = null,
    val setFitToContents: Boolean? = null,
    val isDraggable: Boolean? = null,
    val isDraggableOnNestedScroll: Boolean? = null,
    val significantVelocityThreshold: Int? = null,
    val hideFriction: Float? = null,
    val maxWidth: Int? = null,
    val maxHeight: Int? = null,
    val isGestureInsetBottomIgnored: Boolean? = null,
    val expandedCornersRadius: Float? = null,
    val setUpdateImportantForAccessibilityOnSiblings: Boolean? = null,
    val backgroundDimAmount: Float? = null,
    val shouldDimBackground: Boolean? = null,
    val webViewInitialScale: Int? = null,
    val webViewCacheMode: Int? = null,
    val dismissOnTouchOutside: Boolean? = null,
    val hardwareAccelerated: Boolean? = null,
    val isNestedScrollingEnabled: Boolean? = null,
    val widthPercentage: Float? = null,
    val heightPercentage: Float? = null,
    val responsiveBreakpoint: Int? = null,
    val dialogHeight: Int? = null,
    val expandedHeight: Int? = null,
    val expandedHeightPercentage: Float? = null,
    val longClickSaveImg: Boolean? = null,
    val scrollNoDraggable: Boolean? = null,
) {
    companion object {
        private const val MAX_DIMENSION_PX = 16_384
        private const val MAX_VELOCITY = 20_000
        private const val MAX_CORNER_RADIUS_PX = 512f

        fun parse(json: String?): SourceBrowserDialogConfig? {
            if (json == null) return null
            require(json.length <= 64 * 1024) { "Browser config exceeds 64 KiB" }
            val root = JsonParser.parseString(json)
            require(root.isJsonObject) { "Browser config must be a JSON object" }
            val obj = root.asJsonObject
            val config = SourceBrowserDialogConfig(
                state = obj.int("state"),
                peekHeight = obj.int("peekHeight"),
                isHideable = obj.bool("isHideable"),
                skipCollapsed = obj.bool("skipCollapsed"),
                setHalfExpandedRatio = obj.float("setHalfExpandedRatio"),
                setExpandedOffset = obj.int("setExpandedOffset"),
                setFitToContents = obj.bool("setFitToContents"),
                isDraggable = obj.bool("isDraggable"),
                isDraggableOnNestedScroll = obj.bool("isDraggableOnNestedScroll"),
                significantVelocityThreshold = obj.int("significantVelocityThreshold"),
                hideFriction = obj.float("hideFriction"),
                maxWidth = obj.int("maxWidth"),
                maxHeight = obj.int("maxHeight"),
                isGestureInsetBottomIgnored = obj.bool("isGestureInsetBottomIgnored"),
                expandedCornersRadius = obj.float("expandedCornersRadius"),
                setUpdateImportantForAccessibilityOnSiblings = obj.bool("setUpdateImportantForAccessibilityOnSiblings"),
                backgroundDimAmount = obj.float("backgroundDimAmount"),
                shouldDimBackground = obj.bool("shouldDimBackground"),
                webViewInitialScale = obj.int("webViewInitialScale"),
                webViewCacheMode = obj.int("webViewCacheMode"),
                dismissOnTouchOutside = obj.bool("dismissOnTouchOutside"),
                hardwareAccelerated = obj.bool("hardwareAccelerated"),
                isNestedScrollingEnabled = obj.bool("isNestedScrollingEnabled"),
                widthPercentage = obj.float("widthPercentage"),
                heightPercentage = obj.float("heightPercentage"),
                responsiveBreakpoint = obj.int("responsiveBreakpoint"),
                dialogHeight = obj.int("dialogHeight"),
                expandedHeight = obj.int("expandedHeight"),
                expandedHeightPercentage = obj.float("expandedHeightPercentage"),
                longClickSaveImg = obj.bool("longClickSaveImg"),
                scrollNoDraggable = obj.bool("scrollNoDraggable"),
            )
            config.validate()
            return config
        }

        private fun JsonObject.int(name: String): Int? = primitive(name) {
            require(it.isNumber) { "Browser config '$name' must be an integer" }
            val number = it.asDouble
            require(number.isFinite() && number % 1.0 == 0.0 &&
                number >= Int.MIN_VALUE.toDouble() && number <= Int.MAX_VALUE.toDouble()) {
                "Browser config '$name' must be an integer"
            }
            number.toInt()
        }

        private fun JsonObject.float(name: String): Float? = primitive(name) {
            require(it.isNumber) { "Browser config '$name' must be numeric" }
            val number = it.asDouble
            require(number.isFinite() && number >= -Float.MAX_VALUE && number <= Float.MAX_VALUE) {
                "Browser config '$name' must be finite"
            }
            number.toFloat()
        }

        private fun JsonObject.bool(name: String): Boolean? = primitive(name) {
            require(it.isBoolean) { "Browser config '$name' must be boolean" }
            it.asBoolean
        }

        private inline fun <T> JsonObject.primitive(name: String, read: (com.google.gson.JsonPrimitive) -> T): T? {
            if (!has(name) || get(name).isJsonNull) return null
            val value: JsonElement = get(name)
            require(value.isJsonPrimitive) { "Browser config '$name' must be a primitive" }
            return read(value.asJsonPrimitive)
        }
    }


    /** Merge a partial upConfig payload using the upstream nullable-field semantics. */
    fun mergedWith(update: SourceBrowserDialogConfig): SourceBrowserDialogConfig = copy(
        state = update.state ?: state,
        peekHeight = update.peekHeight ?: peekHeight,
        isHideable = update.isHideable ?: isHideable,
        skipCollapsed = update.skipCollapsed ?: skipCollapsed,
        setHalfExpandedRatio = update.setHalfExpandedRatio ?: setHalfExpandedRatio,
        setExpandedOffset = update.setExpandedOffset ?: setExpandedOffset,
        setFitToContents = update.setFitToContents ?: setFitToContents,
        isDraggable = update.isDraggable ?: isDraggable,
        isDraggableOnNestedScroll = update.isDraggableOnNestedScroll ?: isDraggableOnNestedScroll,
        significantVelocityThreshold = update.significantVelocityThreshold ?: significantVelocityThreshold,
        hideFriction = update.hideFriction ?: hideFriction,
        maxWidth = update.maxWidth ?: maxWidth,
        maxHeight = update.maxHeight ?: maxHeight,
        isGestureInsetBottomIgnored = update.isGestureInsetBottomIgnored ?: isGestureInsetBottomIgnored,
        expandedCornersRadius = update.expandedCornersRadius ?: expandedCornersRadius,
        setUpdateImportantForAccessibilityOnSiblings = update.setUpdateImportantForAccessibilityOnSiblings ?: setUpdateImportantForAccessibilityOnSiblings,
        backgroundDimAmount = update.backgroundDimAmount ?: backgroundDimAmount,
        shouldDimBackground = update.shouldDimBackground ?: shouldDimBackground,
        webViewInitialScale = update.webViewInitialScale ?: webViewInitialScale,
        webViewCacheMode = update.webViewCacheMode ?: webViewCacheMode,
        dismissOnTouchOutside = update.dismissOnTouchOutside ?: dismissOnTouchOutside,
        hardwareAccelerated = update.hardwareAccelerated ?: hardwareAccelerated,
        isNestedScrollingEnabled = update.isNestedScrollingEnabled ?: isNestedScrollingEnabled,
        widthPercentage = update.widthPercentage ?: widthPercentage,
        heightPercentage = update.heightPercentage ?: heightPercentage,
        responsiveBreakpoint = update.responsiveBreakpoint ?: responsiveBreakpoint,
        dialogHeight = update.dialogHeight ?: dialogHeight,
        expandedHeight = update.expandedHeight ?: expandedHeight,
        expandedHeightPercentage = update.expandedHeightPercentage ?: expandedHeightPercentage,
        longClickSaveImg = update.longClickSaveImg ?: longClickSaveImg,
        scrollNoDraggable = update.scrollNoDraggable ?: scrollNoDraggable,
    )

    private fun validate() {
        require(state == null || state in 3..6) { "Browser config state must be 3, 4, 5 or 6" }
        // BottomSheetBehavior accepts PEEK_HEIGHT_AUTO (-1); preserve the upstream sentinel.
        require(peekHeight == null || peekHeight == -1 || peekHeight in 0..MAX_DIMENSION_PX) {
            "Browser config peekHeight is out of range"
        }
        // Material requires a strict interior ratio; do not narrow the pinned 0..1 contract.
        require(setHalfExpandedRatio == null || setHalfExpandedRatio > 0f && setHalfExpandedRatio < 1f) {
            "Browser config setHalfExpandedRatio must be greater than 0 and less than 1"
        }
        require(setExpandedOffset == null || setExpandedOffset in 0..MAX_DIMENSION_PX) {
            "Browser config setExpandedOffset is out of range"
        }
        require(significantVelocityThreshold == null || significantVelocityThreshold in 0..MAX_VELOCITY) {
            "Browser config significantVelocityThreshold is out of range"
        }
        require(hideFriction == null || hideFriction in 0f..1f) { "Browser config hideFriction must be between 0 and 1" }
        // Upstream forwards -1 as the unconstrained max-width/max-height sentinel.
        require(maxWidth == null || maxWidth == -1 || maxWidth in 1..MAX_DIMENSION_PX) {
            "Browser config maxWidth is out of range"
        }
        require(maxHeight == null || maxHeight == -1 || maxHeight in 1..MAX_DIMENSION_PX) {
            "Browser config maxHeight is out of range"
        }
        require(expandedCornersRadius == null || expandedCornersRadius in 0f..MAX_CORNER_RADIUS_PX) {
            "Browser config expandedCornersRadius is out of range"
        }
        require(backgroundDimAmount == null || backgroundDimAmount in 0f..1f) {
            "Browser config backgroundDimAmount must be between 0 and 1"
        }
        require(webViewInitialScale == null || webViewInitialScale in 0..1000) {
            "Browser config webViewInitialScale is out of range"
        }
        require(webViewCacheMode == null || webViewCacheMode in setOf(-1, 1, 2, 3)) {
            "Browser config webViewCacheMode is unsupported"
        }
        // Pinned code accepts the full [0, 1] interval; zero means no percentage override.
        require(widthPercentage == null || widthPercentage in 0f..1f) {
            "Browser config widthPercentage must be between 0 and 1"
        }
        require(heightPercentage == null || heightPercentage in 0f..1f) {
            "Browser config heightPercentage must be between 0 and 1"
        }
        require(responsiveBreakpoint == null || responsiveBreakpoint in 0..MAX_DIMENSION_PX) {
            "Browser config responsiveBreakpoint is out of range"
        }
        require(dialogHeight == null || dialogHeight in 1..MAX_DIMENSION_PX || dialogHeight == -1 || dialogHeight == -2) {
            "Browser config dialogHeight is out of range"
        }
        require(expandedHeight == null || expandedHeight in 1..MAX_DIMENSION_PX) {
            "Browser config expandedHeight is out of range"
        }
        require(expandedHeightPercentage == null || expandedHeightPercentage in 0f..1f) {
            "Browser config expandedHeightPercentage must be between 0 and 1"
        }
    }
}
