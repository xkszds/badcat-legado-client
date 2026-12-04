package app.badcat.client

/**
 * Tracks only the top-level login document. A failed main-frame navigation must never
 * be mistaken for a successful completion of the user's login check.
 */
internal class SourceLoginPageLoadState {
    var isChecking: Boolean = false
        private set

    var failureMessage: String? = null
        private set

    fun beginCheck(): Boolean {
        if (isChecking) return false
        isChecking = true
        failureMessage = null
        return true
    }

    fun onNavigationStarted() {
        failureMessage = null
    }

    fun onLoadFailure(message: String) {
        failureMessage = message
        isChecking = false
    }

    fun shouldFinishCheck(): Boolean = isChecking && failureMessage == null

    /** A late document-title callback must not erase a more useful load-failure status. */
    fun canUpdatePageTitle(): Boolean = failureMessage == null

    fun completeCheck() {
        isChecking = false
    }

    fun reset() {
        isChecking = false
        failureMessage = null
    }
}
