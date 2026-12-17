package io.legado.app.help.http

import io.legado.app.utils.GSON
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * Pinned Legado Request.Builder construction helpers.
 *
 * These extensions only build OkHttp requests; execution remains owned by
 * SharedHttpHelperAdapter/SourceRequestClient. No OkHttpClient is created here.
 */
fun Request.Builder.addHeaders(headers: Map<String, String>) {
    headers.forEach { (name, value) -> addHeader(name, value) }
}

fun Request.Builder.get(
    url: String,
    queryMap: Map<String, String>,
    encoded: Boolean = false,
) {
    val httpBuilder = url.toHttpUrl().newBuilder()
    queryMap.forEach { (name, value) ->
        if (encoded) {
            httpBuilder.addEncodedQueryParameter(name, value)
        } else {
            httpBuilder.addQueryParameter(name, value)
        }
    }
    url(httpBuilder.build())
}

fun Request.Builder.get(url: String, encodedQuery: String?) {
    val httpBuilder = url.toHttpUrl().newBuilder()
    httpBuilder.encodedQuery(encodedQuery)
    url(httpBuilder.build())
}

private val formContentType = "application/x-www-form-urlencoded".toMediaType()

fun Request.Builder.postForm(encodedForm: String) {
    post(encodedForm.toRequestBody(formContentType))
}

@Suppress("unused")
fun Request.Builder.postForm(form: Map<String, String>, encoded: Boolean = false) {
    val formBody = FormBody.Builder()
    form.forEach { (name, value) ->
        if (encoded) {
            formBody.addEncoded(name, value)
        } else {
            formBody.add(name, value)
        }
    }
    post(formBody.build())
}

fun Request.Builder.postMultipart(type: String?, form: Map<String, Any>) {
    val multipartBody = MultipartBody.Builder()
    type?.let { multipartBody.setType(it.toMediaType()) }
    form.forEach { (name, value) ->
        when (value) {
            is Map<*, *> -> {
                val fileName = value["fileName"] as String
                val file = value["file"]
                val mediaType = (value["contentType"] as? String)?.toMediaType()
                val requestBody = when (file) {
                    is File -> file.asRequestBody(mediaType)
                    is ByteArray -> file.toRequestBody(mediaType)
                    is String -> file.toRequestBody(mediaType)
                    else -> GSON.toJson(file).toRequestBody(mediaType)
                }
                multipartBody.addFormDataPart(name, fileName, requestBody)
            }
            else -> multipartBody.addFormDataPart(name, value.toString())
        }
    }
    post(multipartBody.build())
}

fun Request.Builder.postJson(json: String?) {
    json?.let {
        post(it.toRequestBody("application/json; charset=UTF-8".toMediaType()))
    }
}
