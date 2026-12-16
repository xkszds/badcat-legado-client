package io.legado.app.help.source

import kotlin.coroutines.CoroutineContext

/**
 * Marks source execution contexts where opening source-controlled UI/navigation is restricted.
 * This is intentionally an opt-in context element, matching the pinned upstream policy.
 */
internal object SuppressSourceNavigation : CoroutineContext.Element,
    CoroutineContext.Key<SuppressSourceNavigation> {
    override val key: CoroutineContext.Key<*> get() = this
}

internal fun shouldSuppressSourceNavigation(
    enabled: Boolean,
    context: CoroutineContext,
): Boolean = enabled && context[SuppressSourceNavigation] != null
