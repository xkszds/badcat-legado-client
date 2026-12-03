package app.badcat.client.runtime

import com.google.gson.Gson

/**
 * Mirrors BackstageWebView's rule-mode alias injection boundary.
 *
 * The pinned host exposes randomized JavaScript interface names and injects
 * local aliases immediately before evaluating the rule script. This host uses
 * stable interface names, but keeps aliases lexical and request-scoped so they
 * do not leak into ordinary page navigation or collide across retries.
 */
internal object SourceWebViewScriptInjection {
    private val gson = Gson()

    fun wrap(script: String, ruleMode: Boolean, initialResultJson: String? = null): String {
        if (!ruleMode) return script
        val encodedScript = gson.toJson(script)
        return """
            (function () {
                const cache = window.cache;
                const source = window.source;
                const java = window.java;
                if (\${initialResultJson != null}) window.result = JSON.parse(\${gson.toJson(initialResultJson)});
                const callbacks = window.__badcatBridgeCallbacks || (window.__badcatBridgeCallbacks = Object.create(null));
                let sequence = window.__badcatBridgeSequence || 0;
                const call = (name, args) => new Promise((resolve, reject) => {
                    const id = "req_" + name + "_" + Date.now() + "_" + (++sequence);
                    window.__badcatBridgeSequence = sequence;
                    callbacks[id] = { resolve: resolve, reject: reject };
                    try {
                        java.request(name, JSON.stringify(args.map(value =>
                            value == null ? null : String(value)
                        )), id);
                    } catch (error) {
                        delete callbacks[id];
                        reject(error);
                    }
                });
                window.__badcatBridgeResult = (id, success, value) => {
                    const callback = callbacks[id];
                    if (!callback) return;
                    delete callbacks[id];
                    if (success) callback.resolve(value);
                    else callback.reject(new Error(String(value)));
                };
                window.run = (...args) => call("run", args);
                window.ajaxAwait = (...args) => call("ajaxAwait", args);
                window.connectAwait = (...args) => call("connectAwait", args);
                window.getStringAwait = (...args) => call("getStringAwait", args);
                window.getAwait = (...args) => call("getAwait", args);
                window.headAwait = (...args) => call("headAwait", args);
                window.postAwait = (...args) => call("postAwait", args);
                window.webViewAwait = (...args) => call("webViewAwait", args);
                window.webViewGetSourceAwait = (...args) => call("webViewGetSourceAwait", args);
                window.decryptStrAwait = (...args) => call("decryptStrAwait", args);
                window.encryptBase64Await = (...args) => call("encryptBase64Await", args);
                window.encryptHexAwait = (...args) => call("encryptHexAwait", args);
                window.createSignHexAwait = (...args) => call("createSignHexAwait", args);
                window.downloadFileAwait = (...args) => call("downloadFileAwait", args);
                window.readTxtFileAwait = (...args) => call("readTxtFileAwait", args);
                window.importScriptAwait = (...args) => call("importScriptAwait", args);
                try {
                    const result = eval($encodedScript);
                    const envelope = (state, value, error, undefinedValue) => ({
                        __badcatAnalyzeRuleResult: true,
                        state: state,
                        value: value === undefined ? null : value,
                        undefinedValue: !!undefinedValue,
                        error: error == null ? null : String(error)
                    });
                    if (result != null && typeof result.then === "function") {
                        window.__badcatAsyncResult = envelope("pending", null, null, false);
                        Promise.resolve(result).then(
                            value => {
                                try {
                                    window.__badcatAsyncResult = envelope("resolved", value, null, value === undefined);
                                } catch (error) {
                                    window.__badcatAsyncResult = envelope("rejected", null, error, false);
                                }
                            },
                            error => {
                                window.__badcatAsyncResult = envelope("rejected", null, error, false);
                            }
                        );
                        return window.__badcatAsyncResult;
                    }
                    return envelope("resolved", result, null, result === undefined);
                } catch (error) {
                    return {
                        __badcatAnalyzeRuleResult: true,
                        state: "rejected",
                        value: null,
                        undefinedValue: false,
                        error: String(error)
                    };
                }
            })()
        """.trimIndent()
    }
}
