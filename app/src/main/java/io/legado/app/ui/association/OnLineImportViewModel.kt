package io.legado.app.ui.association

import android.app.Application
import androidx.core.net.toUri
import androidx.lifecycle.MutableLiveData
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.config.ReadBookConfigDefaults
import io.legado.app.help.http.SharedHttpHelperAdapter
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import app.badcat.client.BadcatRuntimeBootstrap
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceOwnedHttpResponse
import java.io.IOException
import io.legado.app.help.http.decompressed
import io.legado.app.help.http.text
import io.legado.app.utils.FileUtils
import io.legado.app.utils.externalCache
import okhttp3.MediaType.Companion.toMediaType
import splitties.init.appCtx

internal fun buildOnlineImportRequest(url: String): SourceHttpRequest {
    val withoutUserAgent = url.endsWith("#requestWithoutUA")
    val requestUrl = if (withoutUserAgent) url.substringBeforeLast("#requestWithoutUA") else url
    require(requestUrl.isNotBlank()) { "Import URL is empty" }
    return SourceHttpRequest(
        sourceId = "legado-online-import",
        url = requestUrl,
        headers = if (withoutUserAgent) mapOf(AppConst.UA_NAME to "null") else emptyMap(),
        useCookieJar = true,
    )
}

internal suspend fun fetchOnlineImportText(url: String): String {
    val owner = SharedHttpHelperAdapter(AnalyzeUrlHttpRuntime.requestClient())
        .newCallResponseHandle(buildOnlineImportRequest(url))
    owner.use {
        if (!it.response.isSuccessful) {
            throw IOException("HTTP ${it.response.code} ${it.response.message}")
        }
        return it.body?.decompressed()?.text()
            ?: throw IOException("HTTP response body is empty")
    }
}

class OnLineImportViewModel(app: Application) : BaseAssociationViewModel(app) {

    val readConfigLive = MutableLiveData<ByteArray?>()
    var intentHandled = false

    init {
        // Import shares the process-owned BookSource/Rhino host and its source-scoped state.
        BadcatRuntimeBootstrap.engine(getApplication())
    }

    private suspend fun response(url: String): SourceOwnedHttpResponse {
        val owner = SharedHttpHelperAdapter(AnalyzeUrlHttpRuntime.requestClient())
            .newCallResponseHandle(buildOnlineImportRequest(url))
        if (!owner.response.isSuccessful) {
            val failure = IOException("HTTP ${owner.response.code} ${owner.response.message}")
            owner.close()
            throw failure
        }
        return owner
    }

    fun getText(url: String, success: (text: String) -> Unit) {
        execute {
            fetchOnlineImportText(url)
        }.onSuccess {
            success.invoke(it)
        }.onError {
            errorLive.postValue(
                it.localizedMessage ?: context.getString(R.string.unknown_error)
            )
        }
    }

    fun getReadConfig(url: String) {
        execute {
            response(url).use { owner ->
                owner.body?.bytes() ?: throw IOException("HTTP response body is empty")
            }
        }.onSuccess {
            readConfigLive.value = it
        }.onError {
            errorLive.postValue(
                it.localizedMessage ?: context.getString(R.string.unknown_error)
            )
        }
    }

    fun importReadConfig() {
        val bytes = readConfigLive.value ?: return
        readConfigLive.value = null
        execute {
            val config = ReadBookConfig.import(bytes)
            applyImportedReadConfig(
                configs = ReadBookConfig.configList,
                imported = config,
                defaultConfigs = { ReadBookConfigDefaults.readConfigs },
                save = ReadBookConfig::saveNow,
                transactionLock = ReadBookConfig,
            )
        }.onSuccess {
            successLive.value = "readConfig" to context.getString(R.string.read_config_import_success)
        }.onError {
            errorLive.value =
                it.localizedMessage ?: context.getString(R.string.unknown_error)
        }
    }

    fun cancelReadConfigImport() {
        readConfigLive.value = null
    }

    fun determineType(url: String) {
        execute {
            response(url).use { owner ->
                val body = owner.body ?: throw IOException("HTTP response body is empty")
                when (body.contentType()) {
                    "application/zip".toMediaType(),
                    "application/octet-stream".toMediaType() -> body.bytes()
                    else -> {
                        val file = FileUtils.createFileIfNotExist(
                            appCtx.externalCache,
                            "download",
                            "scheme_import_cache.json"
                        )
                        file.outputStream().use { output ->
                            body.byteStream().use { input -> input.copyTo(output) }
                        }
                        importJson(file.toUri())
                        null
                    }
                }
            }
        }.onSuccess {
            if (it != null) {
                readConfigLive.value = it
            }
        }.onError {
            errorLive.postValue(
                it.localizedMessage ?: context.getString(R.string.unknown_error)
            )
        }
    }

}
