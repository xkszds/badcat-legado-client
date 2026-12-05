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
                        value.isEmpty = function() { return this.length === 0; };
                        value.get = function(index) { return this[index]; };
                        value.toArray = function() { return this.slice(); };
                        value.first = function() { return this.length ? this[0] : null; };
                        value.last = function() { return this.length ? this[this.length - 1] : null; };
                        return value;
                    }
                    if (!value || typeof value !== "object") return value;
                    if (value.__badcatType === "date") return new Date(Number(value.epochMillis || 0));
                    if (value.__badcatType === "cssElement") return makeElement(value.html || "", value.baseUrl || "", value.parentHtml || "", value.ancestorHtml || [], value.nextHtml || "", value.prevHtml || "", value.siblingsHtml || [], value.nodeToken || "", value.selectionItems || [], value.selectionIndex, value.selectionParents || [], value.selectionAncestors || []);
                    if (value.__badcatType === "cssCollection") return makeCollection(value.items || [], value.baseUrl || "", value.nodeToken || "");
                    if (value.__badcatType === "xpathNode") return makeXPathNode(value);
                    const copy = {};
                    Object.keys(value).forEach(key => { copy[key] = hydrate(value[key]); });
                    return copy;
                };
                const makeElement = (html, baseUrl, parentHtml, ancestorHtml, nextHtml, prevHtml, siblingsHtml, nodeToken, selectionItems, selectionIndex, selectionParents, selectionAncestors) => {
                    const nativeCall = (method, ...args) => {
                        if (!nodeToken) throw new Error("Native AnalyzeRule CSS node handle is unavailable");
                        return hydrate(JSON.parse(nativeJava.cssNodeCallJson(
                            String(nodeToken), String(method), JSON.stringify(args)
                        )));
                    };
                    const template = document.createElement("template");
                    template.innerHTML = String(html || "");
                    const node = template.content.firstElementChild;
                    const select = selector => makeCollection(node ? Array.from(node.querySelectorAll(String(selector))).map(item => ({html:item.outerHTML,baseUrl:baseUrl})) : [], baseUrl);
                    const element = {
                        // A WebJS return crosses another IPC boundary; preserve the full detached CSS selection context.
                        toJSON: () => ({
                            __badcatType: "cssElement",
                            html: String(html || (node ? node.outerHTML : "")),
                            baseUrl: String(baseUrl || ""),
                            parentHtml: parentHtml || null,
                            ancestorHtml: ancestorHtml || [],
                            nextHtml: nextHtml || null,
                            prevHtml: prevHtml || null,
                            siblingsHtml: siblingsHtml || [],
                            selectionItems: selectionItems && selectionItems.length ? selectionItems : null,
                            selectionIndex: selectionItems && selectionItems.length ? selectionIndex : null,
                            selectionParents: selectionParents && selectionParents.length ? selectionParents : null,
                            selectionAncestors: selectionAncestors && selectionAncestors.length ? selectionAncestors : null,
                            nodeToken: nodeToken || null
                        }),
                        text: () => nodeToken ? nativeCall("text") : (node ? String(node.textContent || "").replace(/\s+/g, " ").trim() : ""),
                        html: () => nodeToken ? nativeCall("html") : (node ? node.innerHTML : ""),
                        outerHtml: () => nodeToken ? nativeCall("outerHtml") : (node ? node.outerHTML : String(html || "")),
                        attr: name => nodeToken ? nativeCall("attr", String(name)) : (node ? (node.getAttribute(String(name)) || "") : ""),
                        hasAttr: name => nodeToken ? nativeCall("hasAttr", String(name)) : !!(node && node.hasAttribute(String(name))),
                        val: () => nodeToken ? nativeCall("val") : (node && "value" in node ? String(node.value || "") : ""),
                        tagName: () => nodeToken ? nativeCall("tagName") : (node && node.tagName ? node.tagName.toLowerCase() : ""),
                        className: () => nodeToken ? nativeCall("className") : (node && node.className ? String(node.className) : ""),
                        id: () => nodeToken ? nativeCall("id") : (node && node.id ? String(node.id) : ""),
                        hasClass: name => nodeToken ? nativeCall("hasClass", String(name)) : !!(node && node.classList && node.classList.contains(String(name))),
                        is: selector => nodeToken ? nativeCall("is", String(selector)) : !!(node && node.matches(String(selector))),
                        has: selector => nodeToken ? nativeCall("has", String(selector)) : !!(node && node.querySelector(String(selector))),
                        eachText: () => nodeToken ? nativeCall("eachText") : (node ? [String(node.textContent || "").trim()] : []),
                        eachAttr: name => nodeToken ? nativeCall("eachAttr", String(name)) : (node ? [node.getAttribute(String(name)) || ""] : []),
                        not: selector => nodeToken ? nativeCall("not", String(selector)) : makeCollection(node && !node.matches(String(selector)) ? [node.outerHTML] : [], baseUrl),
                        absUrl: name => nodeToken ? nativeCall("absUrl", String(name)) : (() => { try { return node ? new URL(node.getAttribute(String(name)) || "", baseUrl || document.baseURI).href : ""; } catch (_) { return ""; } })(),
                        data: () => nodeToken ? nativeCall("data") : (node ? String(node.textContent || "") : ""),
                        ownText: () => nodeToken ? nativeCall("ownText") : (node ? Array.from(node.childNodes).filter(child => child.nodeType === 3).map(child => child.nodeValue || "").join("").trim() : ""),
                        size: () => nodeToken ? nativeCall("size") : (node ? 1 : 0),
                        getLength: () => nodeToken ? nativeCall("getLength") : (node ? 1 : 0),
                        get: i => nodeToken ? nativeCall("get", Number(i)) : (Number(i) === 0 ? element : null),
                        toArray: () => nodeToken ? nativeCall("toArray") : (node ? [element] : []),
                        first: () => nodeToken ? nativeCall("first") : (node ? element : null),
                        last: () => nodeToken ? nativeCall("last") : (node ? element : null),
                        select: selector => nodeToken ? nativeCall("select", String(selector)) : select(selector),
                        selectFirst: selector => nodeToken ? nativeCall("selectFirst", String(selector)) : select(selector).first(),
                        children: () => nodeToken ? nativeCall("children") : makeCollection(node && node.children ? Array.from(node.children).map(item => ({html:item.outerHTML,baseUrl:baseUrl})) : [], baseUrl, ""),
                        parent: () => nodeToken ? nativeCall("parent") : (node && node.parentElement ? makeElement(node.parentElement.outerHTML, baseUrl, "", [], "", "", [], "") : (parentHtml ? makeElement(parentHtml, baseUrl, "", [], "", "", [], "") : null)),
                        parents: () => nodeToken ? nativeCall("parents") : (() => { const out = []; let parent = node ? node.parentElement : null; while (parent) { out.push(makeElement(parent.outerHTML, baseUrl, "", [], "", "", [], "")); parent = parent.parentElement; } if (!out.length) return decorateArray((ancestorHtml || []).map(item => makeElement(item, baseUrl, "", [], "", "", [], ""))); return decorateArray(out); })(),
                        next: () => nodeToken ? nativeCall("next") : (nextHtml ? makeElement(nextHtml, baseUrl, "", [], "", "", [], "") : null),
                        prev: () => nodeToken ? nativeCall("prev") : (prevHtml ? makeElement(prevHtml, baseUrl, "", [], "", "", [], "") : null),
                        siblings: () => nodeToken ? nativeCall("siblings") : decorateArray((siblingsHtml || []).map(item => makeElement(item, baseUrl, "", [], "", "", [], ""))),
                        toString: () => nodeToken ? nativeCall("toString") : (node ? node.outerHTML : String(html || ""))
                    };
                    return element;
                };
                const makeCollection = (items, baseUrl, nodeToken) => {
                    const nativeCall = (method, ...args) => {
                        if (!nodeToken) throw new Error("Native AnalyzeRule CSS collection handle is unavailable");
                        return hydrate(JSON.parse(nativeJava.cssNodeCallJson(
                            String(nodeToken), String(method), JSON.stringify(args)
                        )));
                    };
                    const htmlOf = item => typeof item === "string" ? item : (item && typeof item.outerHtml === "function" ? item.outerHtml() : (item.html || ""));
                    const htmls = items.map(htmlOf);
                    const list = items.map((item, index) => makeElement(
                        htmls[index], baseUrl,
                        item.parentHtml || "", item.ancestorHtml || [],
                        item.nextHtml || htmls[index + 1] || "",
                        item.prevHtml || htmls[index - 1] || "",
                        item.siblingsHtml || htmls.filter((_, i) => i !== index),
                        item.nodeToken || "",
                        item.selectionItems || [], item.selectionIndex,
                        item.selectionParents || [], item.selectionAncestors || []
                    ));
                    // JSON.stringify() otherwise drops the collection's native handle and typed elements.
                    list.toJSON = function() {
                        return {
                            __badcatType: "cssCollection",
                            baseUrl: String(baseUrl || ""),
                            nodeToken: nodeToken || null,
                            items: this.map(item => item.toJSON())
                        };
                    };
                    list.size = function() { return nodeToken ? nativeCall("size") : this.length; };
                    list.isEmpty = function() { return nodeToken ? nativeCall("isEmpty") : this.length === 0; };
                    list.get = function(index) { return nodeToken ? nativeCall("get", Number(index)) : this[index]; };
                    list.toArray = function() { return nodeToken ? nativeCall("toArray") : this.slice(); };
                    list.first = function() { return nodeToken ? nativeCall("first") : (this.length ? this[0] : null); };
                    list.last = function() { return nodeToken ? nativeCall("last") : (this.length ? this[this.length - 1] : null); };
                    list.text = () => nodeToken ? nativeCall("text") : list.map(item => item.text()).filter(Boolean).join(" ");
                    list.html = () => nodeToken ? nativeCall("html") : list.map(item => item.html()).join("");
                    list.outerHtml = () => nodeToken ? nativeCall("outerHtml") : list.map(item => item.outerHtml()).join("");
                    list.ownText = () => nodeToken ? nativeCall("ownText") : list.map(item => item.ownText()).filter(Boolean).join(" ");
                    list.data = () => nodeToken ? nativeCall("data") : (list.length ? list[0].data() : "");
                    list.val = () => nodeToken ? nativeCall("val") : (list.length ? list[0].val() : "");
                    list.tagName = () => nodeToken ? nativeCall("tagName") : (list.length ? list[0].tagName() : "");
                    list.className = () => nodeToken ? nativeCall("className") : (list.length ? list[0].className() : "");
                    list.id = () => nodeToken ? nativeCall("id") : (list.length ? list[0].id() : "");
                    list.hasClass = name => nodeToken ? nativeCall("hasClass", String(name)) : (list.length ? list[0].hasClass(name) : false);
                    list.is = selector => nodeToken ? nativeCall("is", String(selector)) : list.some(item => item.is(selector));
                    list.has = selector => nodeToken ? nativeCall("has", String(selector)) : list.some(item => item.has(selector));
                    list.eachText = () => nodeToken ? nativeCall("eachText") : list.map(item => item.text());
                    list.eachAttr = name => nodeToken ? nativeCall("eachAttr", String(name)) : list.map(item => item.attr(name));
                    list.not = selector => nodeToken ? nativeCall("not", String(selector)) : makeCollection(list.filter(item => !item.is(selector)).map(item => item.outerHtml()), baseUrl);
                    list.eq = index => nodeToken ? nativeCall("eq", Number(index)) : makeCollection(list[Number(index)] ? [list[Number(index)].outerHtml()] : [], baseUrl);
                    list.absUrl = name => nodeToken ? nativeCall("absUrl", String(name)) : (list.length ? list[0].absUrl(name) : "");
                    list.children = () => nodeToken ? nativeCall("children") : makeCollection(list.flatMap(item => item.children().toArray()), baseUrl, "");
                    list.parent = () => nodeToken ? nativeCall("parent") : (list.length ? list[0].parent() : null);
                    list.parents = () => nodeToken ? nativeCall("parents") : (list.length ? list[0].parents() : decorateArray([]));
                    list.attr = name => nodeToken ? nativeCall("attr", String(name)) : (list.length ? list[0].attr(name) : "");
                    list.select = selector => nodeToken ? nativeCall("select", String(selector)) : makeCollection(list.flatMap(item => item.select(selector).toArray()), baseUrl, "");
                    list.selectFirst = selector => nodeToken ? nativeCall("selectFirst", String(selector)) : list.select(selector).first();
                    list.toString = () => nodeToken ? nativeCall("toString") : list.map(item => item.toString()).join("");
                    return list;
                };
                const makeXPathNode = value => ({
                    // Preserve node kind, scalar precision and the serializable native-node snapshot.
                    toJSON: () => ({
                        __badcatType: "xpathNode",
                        nodeToken: value.nodeToken || null,
                        isElement: value.isElement === true,
                        isText: value.isText === true,
                        isString: value.isString === true,
                        isNumber: value.isNumber === true,
                        numberValue: value.numberValue == null ? null : value.numberValue,
                        numberKind: value.numberKind || null,
                        numberExact: value.numberExact || null,
                        isBoolean: value.isBoolean === true,
                        booleanValue: value.booleanValue == null ? null : value.booleanValue,
                        isDate: value.isDate === true,
                        dateMillis: value.dateMillis == null ? null : value.dateMillis,
                        text: String(value.text || ""),
                        nodeHtml: value.nodeHtml || null,
                        html: String(value.html || "")
                    }),
                    isElement: () => value.isElement === true,
                    isText: () => value.isText === true,
                    isString: () => value.isString === true,
                    isNumber: () => value.isNumber === true,
                    asDouble: () => value.numberValue == null ? null : Number(value.numberValue),
                    asLong: () => value.numberExact == null
                        ? (value.numberValue == null ? null : Math.trunc(Number(value.numberValue)))
                        : Number(value.numberExact),
                    isBoolean: () => value.isBoolean === true,
                    asBoolean: () => value.booleanValue == null ? null : !!value.booleanValue,
                    isDate: () => value.isDate === true,
                    asDate: () => value.dateMillis == null ? null : new Date(Number(value.dateMillis)),
                    asString: () => String(value.text || ""),
                    text: () => String(value.text || ""),
                    html: () => String(value.html || ""),
                    asElement: () => value.isElement ? makeElement(value.html || "", document.baseURI) : null,
                    value: () => value.isElement ? makeElement(value.html || "", document.baseURI) : (value.isNumber ? Number(value.numberExact == null ? value.numberValue : value.numberExact) : value.isBoolean ? !!value.booleanValue : value.isDate ? new Date(Number(value.dateMillis)) : String(value.text || "")),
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
                const makeStrResponse = item => {
                    const entries = Object.entries(item.headers || {});
                    const headerFacade = {
                        get: name => {
                            const entry = entries.find(([key]) => key.toLowerCase() === String(name).toLowerCase());
                            return entry && entry[1].length ? entry[1][0] : null;
                        },
                        values: name => {
                            const entry = entries.find(([key]) => key.toLowerCase() === String(name).toLowerCase());
                            return entry ? entry[1].slice() : [];
                        },
                        names: () => entries.map(([name]) => name),
                        size: () => entries.reduce((count, entry) => count + entry[1].length, 0),
                        name: index => {
                            let cursor = 0;
                            for (const [name, values] of entries) {
                                for (let i = 0; i < values.length; i++) {
                                    if (cursor++ === index) return name;
                                }
                            }
                            return null;
                        },
                        value: index => {
                            let cursor = 0;
                            for (const [, values] of entries) {
                                for (const value of values) {
                                    if (cursor++ === index) return value;
                                }
                            }
                            return null;
                        },
                        toMultimap: () => {
                            const result = {};
                            for (const [name, values] of entries) result[name] = values.slice();
                            return result;
                        },
                        toString: () => entries.map(([name, values]) => values.map(value => name + ": " + value).join("\n")).join("\n")
                    };
                    const bodyFacade = item.body == null ? null : { string: () => item.body, toString: () => item.body };
                    const makeUrlFacade = value => {
                        const urlParts = new URL(value);
                        return {
                            toString: () => value,
                            host: () => urlParts.host,
                            scheme: () => urlParts.protocol.replace(/:$/, ""),
                            port: () => urlParts.port ? Number(urlParts.port) : (urlParts.protocol === "https:" ? 443 : 80),
                            encodedPath: () => urlParts.pathname,
                            encodedQuery: () => urlParts.search ? urlParts.search.substring(1) : null,
                            encodedFragment: () => urlParts.hash ? urlParts.hash.substring(1) : null,
                            isHttps: () => urlParts.protocol === "https:"
                        };
                    };
                    const makeHeadersFacade = headers => {
                        const pairs = Object.entries(headers || {});
                        return {
                            get: name => {
                                const entry = pairs.find(([key]) => key.toLowerCase() === String(name).toLowerCase());
                                return entry && entry[1].length ? entry[1][0] : null;
                            },
                            values: name => {
                                const entry = pairs.find(([key]) => key.toLowerCase() === String(name).toLowerCase());
                                return entry ? entry[1].slice() : [];
                            },
                            names: () => pairs.map(([name]) => name),
                            size: () => pairs.reduce((count, entry) => count + entry[1].length, 0),
                            name: index => {
                                let cursor = 0;
                                for (const [name, values] of pairs) {
                                    for (let i = 0; i < values.length; i++) if (cursor++ === index) return name;
                                }
                                return null;
                            },
                            value: index => {
                                let cursor = 0;
                                for (const [, values] of pairs) for (const value of values) if (cursor++ === index) return value;
                                return null;
                            },
                            toMultimap: () => Object.fromEntries(pairs.map(([name, values]) => [name, values.slice()])),
                            toString: () => pairs.map(([name, values]) => values.map(value => name + ": " + value).join("\\n")).join("\\n")
                        };
                    };
                    const makeRawResponse = (metadata, fallback, includeBody) => {
                        const data = metadata || {};
                        const responseUrl = data.requestUrl || fallback.url;
                        const requestUrl = data.requestUrl || fallback.url;
                        const requestMethod = data.requestMethod || fallback.requestMethod || "GET";
                        const requestHeaders = data.requestHeaders || fallback.requestHeaders || {};
                        const requestBodyLength = data.requestBodyLength == null ? fallback.requestBodyLength : data.requestBodyLength;
                        const requestBodyContentType = data.requestBodyContentType || fallback.requestBodyContentType || null;
                        const responseHeaders = data.headers || fallback.headers || {};
                        const code = data.code == null ? fallback.code : data.code;
                        const message = data.message == null ? fallback.message : data.message;
                        const protocol = data.protocol || fallback.protocol || "HTTP_1_1";
                        const requestHeaderFacade = makeHeadersFacade(requestHeaders);
                        const responseHeaderFacade = makeHeadersFacade(responseHeaders);
                        const requestUrlFacade = makeUrlFacade(requestUrl);
                        const requestBodyFacade = requestBodyLength == null ? null : {
                            contentLength: () => Number(requestBodyLength),
                            contentType: () => requestBodyContentType,
                            isDuplex: () => false,
                            isOneShot: () => false,
                            toString: () => "RequestBody{contentLength=" + requestBodyLength + "}"
                        };
                        const requestFacade = {
                            url: () => requestUrlFacade,
                            method: () => requestMethod,
                            headers: () => requestHeaderFacade,
                            body: () => requestBodyFacade,
                            isHttps: () => requestUrlFacade.isHttps(),
                            toString: () => "Request{method=" + requestMethod + ", url=" + requestUrl + "}"
                        };
                        const bodyText = includeBody ? fallback.body : null;
                        const bodyLength = data.bodyContentLength == null ? (includeBody && bodyText != null ? new TextEncoder().encode(bodyText).length : null) : data.bodyContentLength;
                        const bodyType = data.bodyContentType || (includeBody ? fallback.contentType : null);
                        const responseBodyFacade = bodyLength == null && bodyType == null && bodyText == null ? null : {
                            string: () => bodyText,
                            contentLength: () => bodyLength == null ? -1 : Number(bodyLength),
                            contentType: () => bodyType,
                            toString: () => bodyText == null ? "ResponseBody" : bodyText
                        };
                        const raw = function() { return raw; };
                        raw.code = () => code;
                        raw.message = () => message;
                        raw.protocol = () => protocol;
                        raw.headers = () => responseHeaderFacade;
                        raw.request = () => requestFacade;
                        raw.body = () => responseBodyFacade;
                        raw.isSuccessful = () => code >= 200 && code < 300;
                        raw.isRedirect = () => code >= 300 && code < 400;
                        raw.networkResponse = () => data.networkResponse ? makeRawResponse(data.networkResponse, {}, false) : null;
                        raw.cacheResponse = () => data.cacheResponse ? makeRawResponse(data.cacheResponse, {}, false) : null;
                        raw.priorResponse = () => data.priorResponse ? makeRawResponse(data.priorResponse, {}, false) : null;
                        raw.sentRequestAtMillis = () => Number(data.sentRequestAtMillis || 0);
                        raw.receivedResponseAtMillis = () => Number(data.receivedResponseAtMillis || 0);
                        raw.toString = () => "Response{protocol=" + protocol + ", code=" + code +
                            ", message=" + message + ", url=" + responseUrl + "}";
                        return raw;
                    };
                    const raw = makeRawResponse(item.rawResponse, item, true);
                    const bodyValue = () => item.body;
                    bodyValue.toString = () => item.body == null ? "" : item.body;
                    bodyValue.valueOf = () => item.body;
                    const urlValue = () => item.url;
                    urlValue.toString = () => item.url;
                    urlValue.valueOf = () => item.url;
                    const callTimeValue = () => item.callTime;
                    callTimeValue.valueOf = () => item.callTime;
                    return {
                        body: bodyValue,
                        code: () => item.code,
                        message: () => item.message,
                        headers: () => headerFacade,
                        url: urlValue,
                        isSuccessful: () => !!item.successful,
                        callTime: callTimeValue,
                        raw: raw,
                        errorBody: () => item.errorBody == null ? null : { string: () => item.errorBody },
                        toString: () => raw.toString()
                    };
                };
                const java = new Proxy(nativeJava, {
                    get: function(target, key) {
                        if (key === "startBrowserAwait") return (...args) => {
                            if (args.length < 2 || args.length > 4) throw new Error("startBrowserAwait expects 2 to 4 arguments");
                            const url = String(args[0]);
                            const title = String(args[1]);
                            const refetch = args.length < 3 ? true : !!args[2];
                            const html = args.length < 4 || args[3] == null ? null : String(args[3]);
                            return makeStrResponse(JSON.parse(target.startBrowserAwaitJson(url, title, refetch, html)));
                        };
                        if (key === "ajaxAll") return (urlList, skipRateLimit) => {
                            const urls = Array.isArray(urlList) ? urlList : Array.from(urlList || []);
                            return JSON.parse(target.ajaxAllJson(JSON.stringify(urls.map(String)), !!skipRateLimit)).map(makeStrResponse);
                        };
                        if (key === "ajaxTestAll") return (urlList, timeout, skipRateLimit) => {
                            const urls = Array.isArray(urlList) ? urlList : Array.from(urlList || []);
                            return JSON.parse(target.ajaxTestAllJson(JSON.stringify(urls.map(String)), Number(timeout), !!skipRateLimit)).map(makeStrResponse);
                        };
                        if (key === "getElement") return rule => {
                            const previous = typeof window.result === "undefined" ? null : window.result;
                            const previousJson = JSON.stringify(previous) || "null";
                            return hydrate(JSON.parse(target.getElementWithPreviousResultJson(
                                String(rule), previousJson
                            )));
                        };
                        if (key === "getString") return (rule, ...args) => {
                            const previous = typeof window.result === "undefined" ? null : window.result;
                            const previousJson = JSON.stringify(previous) || "null";
                            if (args.length === 0) return target.getStringWithPreviousResultJson(String(rule), null, false, previousJson);
                            if (args.length === 1 && typeof args[0] === "boolean") return target.getStringWithPreviousResultAndUnescapeJson(String(rule), args[0], previousJson);
                            if (args.length === 1) return target.getStringWithPreviousResultJson(String(rule), String(args[0]), false, previousJson);
                            return target.getStringWithPreviousResultJson(String(rule), args[0] == null ? null : String(args[0]), !!args[1], previousJson);
                        };
                        if (key === "getStringList") return (rule, ...args) => {
                            const previous = typeof window.result === "undefined" ? null : window.result;
                            const previousJson = JSON.stringify(previous) || "null";
                            if (args.length === 0) return target.getStringListWithPreviousResultJson(String(rule), null, false, previousJson);
                            if (args.length === 1) return target.getStringListWithPreviousResultJson(String(rule), String(args[0]), false, previousJson);
                            return target.getStringListWithPreviousResultJson(String(rule), args[0] == null ? null : String(args[0]), !!args[1], previousJson);
                        };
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
                            value == null ? null : (typeof value === "object" ? JSON.stringify(value) : String(value))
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
                window.webViewGetOverrideUrlAwait = (...args) => call("webViewGetOverrideUrlAwait", args);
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
