package io.legado.app.lib.cronet

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.Keep
import io.legado.app.help.config.AppConfig
import app.badcat.engine.LegadoCookieStoreJar
import app.badcat.engine.LegadoCookieStoreKeyTag
import app.badcat.engine.LegadoCronetRequestPolicyTag
import app.badcat.engine.mergeLegadoCookieHeaders
import io.legado.app.utils.printOnDebug
import okhttp3.Call
import java.util.concurrent.ExecutorService
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

@Keep
@Suppress("unused")
class CronetInterceptor(
    private val executorService: ExecutorService,
    private val cookieJar: LegadoCookieStoreJar,
) : Interceptor {

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        if (chain.call().isCanceled()) {
            throw IOException("Canceled")
        }
        val original: Request = chain.request()
        val policy = original.tag(LegadoCronetRequestPolicyTag::class.java)
        if (policy?.useCronet == false) return chain.proceed(original)
        if (!AppConfig.isCronet) return chain.proceed(original)
        // Cronet is the selected transport. Do not silently switch to OkHttp.
        if (getCronetEngineOrNull() == null) {
            throw cronetUnavailableException("Cronet engine is unavailable")
        }
        val cronetException: Throwable
        try {
            val builder: Request.Builder = original.newBuilder()
            //移除Keep-Alive,手动设置会导致400 BadRequest
            builder.removeHeader("Keep-Alive")
            builder.removeHeader("Accept-Encoding")

            // https://github.com/gedoor/legado/issues/5025#issuecomment-2851156500
            if (!original.isHttps &&
                original.header("User-Agent")?.startsWith("Mozilla", true) == true
            ) {
                val referer = original.header("Referer")
                if (referer != null && referer.startsWith("https:", true)) {
                    builder.header("Referer", "http" + referer.substring(5))
                }
            }

            var newReq = builder.build()

            val sourceCookie = newReq.tag(LegadoCookieStoreKeyTag::class.java)
                ?.key
                ?.let(cookieJar::loadCookieHeaderForKey)
            val explicitAndSource = mergeLegadoCookieHeaders(sourceCookie, newReq.header("Cookie"))
            val mergedCookie = mergeLegadoCookieHeaders(explicitAndSource, cookieJar.loadCookieHeader(newReq.url))
            if (!mergedCookie.isNullOrBlank()) {
                newReq = newReq.newBuilder().header("Cookie", mergedCookie).build()
            }
            val activePolicy = newReq.tag(LegadoCronetRequestPolicyTag::class.java)
            return proceedWithCronet(newReq, chain.call(), chain.readTimeoutMillis(), activePolicy?.followRedirects ?: true)
                ?: throw cronetUnavailableException("Cronet request could not be built")
        } catch (e: Throwable) {
            if (e is java.util.concurrent.CancellationException) throw e
            cronetException = e
            if (!e.message.toString().contains("ERR_CERT_", true)
                && !e.message.toString().contains("ERR_SSL_", true)
            ) {
                e.printOnDebug()
            }
            throw CronetUnavailableException("Cronet request failed", cronetException)
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    @Throws(IOException::class)
    private fun proceedWithCronet(request: Request, call: Call, readTimeoutMillis: Int, followRedirects: Boolean): Response? {
        val callBack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            NewCallBack(request, call, readTimeoutMillis, cookieJar, executorService, followRedirects, followRedirects)
        } else {
            OldCallback(request, call, readTimeoutMillis, cookieJar, executorService, followRedirects, followRedirects)
        }
        buildRequest(request, callBack, executorService)?.let {
            return callBack.waitForDone(it)
        }
        return null
    }


}
