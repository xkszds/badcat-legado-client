package io.legado.app.help.http

import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/** Fixed-upstream unsafe TLS helper, kept scoped to the legacy JsExtensions HTTP helpers. */
object SSLHelper {
    val unsafeTrustManager: X509TrustManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    val unsafeSSLSocketFactory: SSLSocketFactory by lazy {
        SSLContext.getInstance("SSL").apply {
            init(null, arrayOf(unsafeTrustManager), SecureRandom())
        }.socketFactory
    }

    val unsafeHostnameVerifier: HostnameVerifier = HostnameVerifier { _, _ -> true }
}
