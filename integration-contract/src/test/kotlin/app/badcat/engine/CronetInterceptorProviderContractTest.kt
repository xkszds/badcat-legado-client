package app.badcat.engine

import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.Interceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.util.concurrent.ExecutorService
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class CronetInterceptorProviderContractTest {
    @Test
    fun providerUsesTheSameDispatcherAndIsInsertedBeforeDecompression() {
        val jar = RecordingJar()
        val calls = AtomicInteger()
        val executor = AtomicReference<ExecutorService?>()
        val providedJar = AtomicReference<LegadoCookieStoreJar?>()
        val marker = Interceptor { chain -> chain.proceed(chain.request()) }
        val client = OkHttpSourceRequestClient(
            cookieJarProvider = { jar },
            cronetInterceptorProvider = { suppliedExecutor, suppliedJar ->
                calls.incrementAndGet()
                executor.set(suppliedExecutor)
                providedJar.set(suppliedJar)
                marker
            },
        )

        val actual = client.clientFor(SourceHttpRequest("source", "https://example.test/path"))
        assertEquals(1, calls.get())
        assertSame(jar, providedJar.get())
        assertSame(actual.dispatcher.executorService, executor.get())
        assertSame(marker, actual.interceptors[1])
    }

    @Test
    fun providerIsNotInstalledOnProxyScopedClients() {
        val calls = AtomicInteger()
        val client = OkHttpSourceRequestClient(
            cookieJarProvider = { RecordingJar() },
            cronetInterceptorProvider = { _, _ ->
                calls.incrementAndGet()
                Interceptor { chain -> chain.proceed(chain.request()) }
            },
        )
        val request = SourceHttpRequest(
            sourceId = "source",
            url = "https://example.test/path",
            proxy = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080),
        )

        client.clientFor(request)
        assertEquals(0, calls.get())
    }

    private class RecordingJar : LegadoCookieStoreJar {
        override fun loadCookieHeader(url: HttpUrl): String = ""
        override fun loadCookieHeaderForKey(key: String): String = ""
        override fun saveLegadoResponse(url: HttpUrl, cookies: List<Cookie>) = Unit
    }
}
