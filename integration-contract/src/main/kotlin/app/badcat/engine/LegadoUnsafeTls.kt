package app.badcat.engine

import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * Exact transport trust policy used by the pinned Legado HttpHelper.
 *
 * This deliberately accepts any server certificate and hostname. It is
 * compatibility behavior, not a recommended security configuration.
 */
internal object LegadoUnsafeTls {
    val trustManager: X509TrustManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    val socketFactory: SSLSocketFactory by lazy {
        SSLContext.getInstance("SSL").apply {
            init(null, arrayOf(trustManager), SecureRandom())
        }.socketFactory
    }

    val hostnameVerifier: HostnameVerifier = HostnameVerifier { _, _ -> true }
}
