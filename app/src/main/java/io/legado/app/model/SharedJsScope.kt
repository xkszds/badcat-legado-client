package io.legado.app.model

import app.badcat.client.runtime.RhinoSharedJsScopeRegistry
import io.legado.app.help.source.SourceNavigationBoundBaseSource
import com.script.ScriptBindings
import kotlin.coroutines.CoroutineContext

/**
 * Fixed-package facade for the pinned Legado SharedJsScope singleton.
 *
 * The active source runtime installs its process-wide manager before evaluating
 * source scripts. Keeping this public package entry point lets the real
 * BaseSource.getShareScope() extension use the same scopes and invalidation path.
 */
object SharedJsScope {
    fun getCryptoScope(owner: Any, coroutineContext: CoroutineContext?): ScriptBindings? {
        val identityOwner = (owner as? SourceNavigationBoundBaseSource)?.originalSource ?: owner
        return RhinoSharedJsScopeRegistry.getCryptoScope(identityOwner, coroutineContext)
    }

    fun installCryptoJs(scope: ScriptBindings, coroutineContext: CoroutineContext?) =
        RhinoSharedJsScopeRegistry.installCryptoJs(scope, coroutineContext)

    fun getScope(jsLib: String?, coroutineContext: CoroutineContext?): ScriptBindings? =
        RhinoSharedJsScopeRegistry.getScope(jsLib, coroutineContext)

    fun remove(jsLib: String?) = RhinoSharedJsScopeRegistry.remove(jsLib)
}
