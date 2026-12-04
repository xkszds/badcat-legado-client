package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import app.badcat.engine.BookSource
import app.badcat.engine.LegadoLoginUiV2
import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

internal sealed interface SourceLoginRoute {
    data object LoginUiV2 : SourceLoginRoute
    data class LegacyWebView(val url: String) : SourceLoginRoute
    data class Unsupported(val message: String) : SourceLoginRoute
}

/** Mirrors pinned SourceLoginActivity: hasLoginForm() selects the native dialog. */
internal object SourceLoginRoutePolicy {
    fun hasLoginForm(loginUi: String?): Boolean {
        val value = loginUi?.trim().orEmpty()
        return value.isNotEmpty() && value.filterNot(Char::isWhitespace) != "[]"
    }

    fun resolve(source: BookSource): SourceLoginRoute {
        if (hasLoginForm(source.loginUi)) {
            return if (LegadoLoginUiV2.isV2(source.loginUi)) {
                if (source.loginUrl.isNullOrBlank()) SourceLoginRoute.Unsupported(
                    "此书源声明 Login UI v2，但缺少登录脚本",
                ) else SourceLoginRoute.LoginUiV2
            } else SourceLoginRoute.Unsupported("此书源使用旧版动态 RowUi 登录表单，尚未接入")
        }
        val raw = source.loginUrl?.trim().orEmpty()
        if (raw.isBlank()) return SourceLoginRoute.Unsupported("此书源未配置登录地址")
        if (raw.startsWith("<js>", true) || raw.startsWith("@js:", true) ||
            raw.startsWith("javascript:", true)
        ) return SourceLoginRoute.Unsupported("此书源登录地址是脚本而非网页登录 URL")
        val resolved = resolveHttpUrl(source.id, raw)
            ?: return SourceLoginRoute.Unsupported("旧版登录页面必须是无凭据的 HTTP(S) 地址")
        return SourceLoginRoute.LegacyWebView(resolved)
    }

    fun resolveHttpUrl(baseUrl: String, rawUrl: String): String? {
        val value = rawUrl.trim()
        if (value.isBlank() || value.length > 8 * 1024) return null
        val base = baseUrl.toHttpUrlOrNull()
        val target = if (base == null) value.toHttpUrlOrNull() else base.resolve(value)
        return target?.takeIf { isCredentialFreeHttpUrl(it.toString()) }?.toString()
    }

    fun isCredentialFreeHttpUrl(rawUrl: String): Boolean {
        val url = rawUrl.toHttpUrlOrNull() ?: return false
        return url.scheme in setOf("http", "https") &&
            url.host.isNotBlank() && url.username.isEmpty() && url.password.isEmpty()
    }

    fun sameOrigin(first: String, second: String): Boolean {
        val a = first.toHttpUrlOrNull() ?: return false
        val b = second.toHttpUrlOrNull() ?: return false
        return a.scheme == b.scheme && a.host == b.host && a.port == b.port
    }

    fun headersForNavigation(initialUrl: String, targetUrl: String, headers: Map<String, String>): Map<String, String> {
        if (sameOrigin(initialUrl, targetUrl)) return headers
        val safe = setOf("accept", "accept-language", "cache-control", "pragma")
        return headers.filterKeys { it.lowercase() in safe }
    }

    fun validateHeaders(headers: Map<String, String>): Map<String, String> {
        require(headers.size <= 100 && headers.entries.sumOf { it.key.length + it.value.length } <= 32 * 1024) {
            "书源登录请求头超出限制"
        }
        headers.forEach { (name, value) ->
            require(name.isNotBlank() && name.length <= 256 &&
                name.all { it.isLetterOrDigit() || it in "!#$%&'*+-.^`|~_" }) {
                "书源登录请求头名称无效"
            }
            require(value.length <= 8 * 1024 && value.none {
                it == '\r' || it == '\n' || it.code < 0x20 && it != '\t' || it.code == 0x7f
            }) { "书源登录请求头值无效" }
        }
        return headers
    }

    fun cookieSeed(cookie: Cookie): Pair<String, String>? {
        if (cookie.expiresAt <= System.currentTimeMillis() ||
            cookie.name.isBlank() || cookie.name.any { it == '\r' || it == '\n' || it == ';' || it == '=' || it == ',' } ||
            cookie.value.any { it == '\r' || it == '\n' || it == ';' } ||
            !cookie.path.startsWith("/") || cookie.path.any { it == '\r' || it == '\n' || it == ';' }
        ) return null
        val url = runCatching {
            HttpUrl.Builder().scheme(if (cookie.secure) "https" else "http")
                .host(cookie.domain).encodedPath(cookie.path).build().toString()
        }.getOrNull() ?: return null
        val header = buildList {
            add("${cookie.name}=${cookie.value}")
            add("Path=${cookie.path}")
            if (!cookie.hostOnly) add("Domain=${cookie.domain}")
            if (cookie.persistent) add("Expires=" + DateTimeFormatter.RFC_1123_DATE_TIME.format(
                Instant.ofEpochMilli(cookie.expiresAt).atZone(ZoneOffset.UTC),
            ))
            if (cookie.secure) add("Secure")
            if (cookie.httpOnly) add("HttpOnly")
        }.joinToString("; ")
        return url to header
    }
}

internal fun launchSourceLoginRoute(activity: Activity, source: BookSource) {
    when (val route = SourceLoginRoutePolicy.resolve(source)) {
        SourceLoginRoute.LoginUiV2 -> activity.startActivity(
            Intent(activity, SourceLoginUiV2Activity::class.java).putExtra(
                SourceLoginUiV2Activity.EXTRA_SOURCE_ID, source.id,
            ),
        )
        is SourceLoginRoute.LegacyWebView -> activity.startActivity(
            Intent(activity, SourceLegacyLoginActivity::class.java)
                .putExtra(SourceLegacyLoginActivity.EXTRA_SOURCE_ID, source.id)
                .putExtra(SourceLegacyLoginActivity.EXTRA_LOGIN_URL, route.url),
        )
        is SourceLoginRoute.Unsupported -> Toast.makeText(activity, route.message, Toast.LENGTH_LONG).show()
    }
}
