package app.badcat.client

/** Tracks which source owns the process-global legacy-login CookieManager session. */
internal class SourceLoginCookieSessionOwner {
    var sourceId: String? = null
        private set

    fun activate(sourceId: String) {
        require(sourceId.isNotBlank()) { "Cookie session source ID must not be blank" }
        this.sourceId = sourceId
    }

    fun deactivate(): String? = sourceId.also { sourceId = null }
}
