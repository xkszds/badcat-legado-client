package app.badcat.engine

import okhttp3.ConnectionSpec
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Dedicated transport for pinned SharedJsScope remote jsLib requests.
 *
 * Unlike AnalyzeUrl, SharedJsScope creates a plain request without the cookie
 * marker. This adapter therefore deliberately uses NO_COOKIES and never reads
 * or persists the source CookieStore. The HTTP/TLS/decode behavior otherwise
 * follows the pinned global HttpHelper client.
 */
class LegadoSharedJsLibHttpFetcher(
    private val userAgentProvider: () -> String? = { null },
    private val responseCharsetDetector: ((ByteArray) -> String?)? = null,
    private val addressCacheProvider: () -> Map<String, List<InetAddress>> = { emptyMap() },
    private val additionalInterceptors: () -> List<Interceptor> = { emptyList() },
) {
    private val client: OkHttpClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        OkHttpClient.Builder()
            // Pinned HttpHelper installs its exception normalizer before all other
            // application interceptors; preserve its Throwable -> IOException contract.
            .addInterceptor(LegadoHttpExceptionInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .sslSocketFactory(LegadoUnsafeTls.socketFactory, LegadoUnsafeTls.trustManager)
            .hostnameVerifier(LegadoUnsafeTls.hostnameVerifier)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT))
            .followRedirects(true)
            .followSslRedirects(true)
            .cookieJar(CookieJar.NO_COOKIES)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> =
                    addressCacheProvider()[hostname] ?: Dns.SYSTEM.lookup(hostname)
            })
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                if (original.header("User-Agent") == null) {
                    userAgentProvider()?.let { builder.addHeader("User-Agent", it) }
                } else if (original.header("User-Agent") == "null") {
                    builder.removeHeader("User-Agent")
                }
                builder.addHeader("Keep-Alive", "300")
                builder.addHeader("Connection", "Keep-Alive")
                builder.addHeader("Cache-Control", "no-cache")
                chain.proceed(builder.build())
            }
            .apply { additionalInterceptors().forEach { addInterceptor(it) } }
            .addInterceptor(LegadoDecompressInterceptor)
            .build()
    }

    /** Returns response text regardless of HTTP status, as newCallStrResponse() does. */
    fun fetch(url: String): String {
        val request = Request.Builder().url(url).build()
        return client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException("Missing jsLib response body for $url")
            val bytes = body.bytes()
            LegadoResponseTextDecoder.decode(
                bytes = bytes,
                contentTypeCharset = body.contentType()?.charset()?.name(),
                charsetDetector = responseCharsetDetector,
            )
        }
    }

    companion object {
        /** Shared default instance for non-Android hosts and direct runtime construction. */
        val default: (String) -> String by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            val fetcher = LegadoSharedJsLibHttpFetcher()
            fetcher::fetch
        }
    }
}

/** Pinned HttpHelper OkHttpExceptionInterceptor behavior. */
internal object LegadoHttpExceptionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        try {
            return chain.proceed(chain.request())
        } catch (failure: IOException) {
            throw failure
        } catch (failure: Throwable) {
            throw IOException(failure)
        }
    }
}
