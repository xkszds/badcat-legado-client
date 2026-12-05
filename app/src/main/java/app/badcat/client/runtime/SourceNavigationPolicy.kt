package app.badcat.client.runtime

import kotlin.coroutines.CoroutineContext

/**
 * Opt-in context marker for operations whose source-script UI navigation must
 * be suppressed. It follows the pinned Legado context-scoped policy rather
 * than globally blocking ordinary reader/search/login operations.
 */
internal object SuppressSourceNavigation : CoroutineContext.Element,
    CoroutineContext.Key<SuppressSourceNavigation> {
    override val key: CoroutineContext.Key<*> get() = this
}

internal fun shouldSuppressSourceNavigation(
    enabled: Boolean,
    context: CoroutineContext,
): Boolean = enabled && context[SuppressSourceNavigation] != null
