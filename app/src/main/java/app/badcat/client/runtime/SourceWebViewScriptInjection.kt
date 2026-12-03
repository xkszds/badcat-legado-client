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

                const nativeJava = window.java;
                const hydrate = value => {
                    if (Array.isArray(value)) {
                        value = value.map(hydrate);
                        value.size = function() { return this.length; };
                        value.get = function(index) { return this[index]; };
                        value.toArray = function() { return this.slice(); };
                        value.first = function() { return this.length ? this[0] : null; };
                        value.last = function() { return this.length ? this[this.length - 1] : null; };
                        return value;
                    }
                    if (!value || typeof value !== "object") return value;
                    if (value.__badcatType === "date") return new Date(Number(value.epochMillis || 0));
                    if (value.__badcatType === "cssElement") return makeElement(value.html || "", value.baseUrl || "", value.parentHtml || "", value.ancestorHtml || [], value.nextHtml || "", value.prevHtml || "", value.siblingsHtml || []);
                    if (value.__badcatType === "cssCollection") return makeCollection(value.items || [], value.baseUrl || "");
                    if (value.__badcatType === "xpathNode") return makeXPathNode(value);
                    const copy = {};
                    Object.keys(value).forEach(key => { copy[key] = hydrate(value[key]); });
                    return copy;
                };
                const makeElement = (html, baseUrl, parentHtml, ancestorHtml, nextHtml, prevHtml, siblingsHtml) => {
                    const template = document.createElement("template");
                    template.innerHTML = String(html || "");
                    const node = template.content.firstElementChild;
                    const select = selector => makeCollection(node ? Array.from(node.querySelectorAll(String(selector))).map(item => ({html:item.outerHTML,baseUrl:baseUrl})) : [], baseUrl);
                    const element = {
                        text: () => node ? String(node.textContent || "").replace(/\s+/g, " ").trim() : "",
                        html: () => node ? node.innerHTML : "",
                        outerHtml: () => node ? node.outerHTML : String(html || ""),
                        attr: name => node ? (node.getAttribute(String(name)) || "") : "",
                        hasAttr: name => !!(node && node.hasAttribute(String(name))),
                        val: () => node && "value" in node ? String(node.value || "") : "",
                        tagName: () => node && node.tagName ? node.tagName.toLowerCase() : "",
                        className: () => node && node.className ? String(node.className) : "",
                        id: () => node && node.id ? String(node.id) : "",
                        hasClass: name => !!(node && node.classList && node.classList.contains(String(name))),
                        absUrl: name => { try { return node ? new URL(node.getAttribute(String(name)) || "", baseUrl || document.baseURI).href : ""; } catch (_) { return ""; } },
                        data: () => node ? String(node.textContent || "") : "",
                        ownText: () => node ? Array.from(node.childNodes).filter(child => child.nodeType === 3).map(child => child.nodeValue || "").join("").trim() : "",
                        size: () => node ? 1 : 0,
                        getLength: () => node ? 1 : 0,
                        get: i => Number(i) === 0 ? element : null,
                        toArray: () => node ? [element] : [],
                        first: () => node ? element : null,
                        last: () => node ? element : null,
                        select: select,
                        selectFirst: selector => select(selector).first(),
                        children: () => makeCollection(node && node.children ? Array.from(node.children).map(item => ({html:item.outerHTML,baseUrl:baseUrl})) : [], baseUrl),
                        parent: () => node && node.parentElement ? makeElement(node.parentElement.outerHTML, baseUrl) : (parentHtml ? makeElement(parentHtml, baseUrl) : null),
                        parents: () => { const out = []; let parent = node ? node.parentElement : null; while (parent) { out.push(makeElement(parent.outerHTML, baseUrl)); parent = parent.parentElement; } if (!out.length) return decorateArray((ancestorHtml || []).map(item => makeElement(item, baseUrl))); return decorateArray(out); },
                        next: () => nextHtml ? makeElement(nextHtml, baseUrl) : null,
                        prev: () => prevHtml ? makeElement(prevHtml, baseUrl) : null,
                        siblings: () => decorateArray((siblingsHtml || []).map(item => makeElement(item, baseUrl))),
                        toString: () => node ? node.outerHTML : String(html || "")
                    };
                    return element;
                };
                const makeCollection = (items, baseUrl) => {
                    const htmlOf = item => typeof item === "string" ? item : (item && typeof item.outerHtml === "function" ? item.outerHtml() : (item.html || ""));
                    const htmls = items.map(htmlOf);
                    const list = items.map((item, index) => makeElement(
                        htmls[index], baseUrl,
                        item.parentHtml || "", item.ancestorHtml || [],
                        item.nextHtml || htmls[index + 1] || "",
                        item.prevHtml || htmls[index - 1] || "",
                        item.siblingsHtml || htmls.filter((_, i) => i !== index)
                    ));
                    list.size = function() { return this.length; };
                    list.get = function(index) { return this[index]; };
                    list.toArray = function() { return this.slice(); };
                    list.first = function() { return this.length ? this[0] : null; };
                    list.last = function() { return this.length ? this[this.length - 1] : null; };
                    list.text = () => list.map(item => item.text()).filter(Boolean).join(" ");
                    list.html = () => list.map(item => item.html()).join("");
                    list.outerHtml = () => list.map(item => item.outerHtml()).join("");
                    list.ownText = () => list.map(item => item.ownText()).filter(Boolean).join(" ");
                    list.data = () => list.length ? list[0].data() : "";
                    list.val = () => list.length ? list[0].val() : "";
                    list.tagName = () => list.length ? list[0].tagName() : "";
                    list.className = () => list.length ? list[0].className() : "";
                    list.id = () => list.length ? list[0].id() : "";
                    list.hasClass = name => list.length ? list[0].hasClass(name) : false;
                    list.absUrl = name => list.length ? list[0].absUrl(name) : "";
                    list.children = () => makeCollection(list.flatMap(item => item.children().toArray()), baseUrl);
                    list.parent = () => list.length ? list[0].parent() : null;
                    list.parents = () => list.length ? list[0].parents() : decorateArray([]);
                    list.attr = name => list.length ? list[0].attr(name) : "";
                    list.select = selector => makeCollection(list.flatMap(item => item.select(selector).toArray()), baseUrl);
                    list.toString = () => list.map(item => item.toString()).join("");
                    return list;
                };
                const makeXPathNode = value => ({
                    isElement: () => value.isElement === true,
                    isText: () => value.isText === true,
                    isString: () => value.isString === true,
                    isNumber: () => value.isNumber === true,
                    asDouble: () => value.numberValue == null ? null : Number(value.numberValue),
                    asLong: () => value.numberValue == null ? null : Math.trunc(Number(value.numberValue)),
                    isBoolean: () => value.isBoolean === true,
                    asBoolean: () => value.booleanValue == null ? null : !!value.booleanValue,
                    isDate: () => value.isDate === true,
                    asDate: () => value.dateMillis == null ? null : new Date(Number(value.dateMillis)),
                    asString: () => String(value.text || ""),
                    text: () => String(value.text || ""),
                    html: () => String(value.html || ""),
                    asElement: () => value.isElement ? makeElement(value.html || "", document.baseURI) : null,
                    value: () => value.isElement ? makeElement(value.html || "", document.baseURI) : (value.isNumber ? Number(value.numberValue) : value.isBoolean ? !!value.booleanValue : value.isDate ? new Date(Number(value.dateMillis)) : String(value.text || "")),
                    sel: xpath => hydrate(JSON.parse(nativeJava.xpathNodeSelectJson(
                        String(value.nodeToken || ""), String(xpath), false
                    ))),
                    selOne: xpath => hydrate(JSON.parse(nativeJava.xpathNodeSelectJson(
                        String(value.nodeToken || ""), String(xpath), true
                    ))),
                    toString: () => String(value.text || "")
                });
                const selectXPath = (html, expression) => {
                    const template = document.createElement("template");
                    template.innerHTML = String(html || "");
                    const root = template.content.firstElementChild;
                    if (!root || !document.evaluate) return decorateArray([]);
                    const doc = document.implementation.createHTMLDocument("");
                    doc.body.appendChild(doc.importNode(root, true));
                    const result = doc.evaluate(String(expression), doc, null, XPathResult.ANY_TYPE, null);
                    if (result.resultType === XPathResult.NUMBER_TYPE) return decorateArray([makeXPathNode({isNumber:true,numberValue:result.numberValue,text:String(result.numberValue)})]);
                    if (result.resultType === XPathResult.STRING_TYPE) return decorateArray([makeXPathNode({isString:true,text:result.stringValue})]);
                    if (result.resultType === XPathResult.BOOLEAN_TYPE) return decorateArray([makeXPathNode({isBoolean:true,booleanValue:result.booleanValue,text:String(result.booleanValue)})]);
                    const out = [];
                    let item;
                    while ((item = result.iterateNext()) && out.length < 1000) {
                        if (item.nodeType === 1) out.push(makeXPathNode({isElement:true,text:item.textContent || "",html:item.outerHTML || ""}));
                        else if (item.nodeType === 3) out.push(makeXPathNode({isText:true,text:item.nodeValue || ""}));
                    }
                    return decorateArray(out);
                };
                const java = new Proxy(nativeJava, {
                    get: function(target, key) {
                        if (key === "getElement") return rule => hydrate(JSON.parse(target.getElementJson(String(rule))));
                        if (key === "getElements") return rule => hydrate(JSON.parse(target.getElementsJson(String(rule))));
                        const value = target[key];
                        return typeof value === "function" ? value.bind(target) : value;
                    }
                });

                if (${initialResultJson != null}) window.result = JSON.parse(${gson.toJson(initialResultJson)});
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
