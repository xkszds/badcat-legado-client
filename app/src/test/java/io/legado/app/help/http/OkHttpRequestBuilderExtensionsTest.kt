package io.legado.app.help.http

import java.io.File
import okhttp3.FormBody
import okhttp3.MultipartBody
import okhttp3.Request
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OkHttpRequestBuilderExtensionsTest {
    @Test
    fun getQueryMapPreservesExistingQueryAndSupportsEncodedValues() {
        val plainBuilder = Request.Builder()
        plainBuilder.get("https://example.test/search?existing=1", linkedMapOf("q value" to "a/b"))
        assertEquals("existing=1&q%20value=a%2Fb", plainBuilder.build().url.encodedQuery)
        val encodedBuilder = Request.Builder()
        encodedBuilder.get("https://example.test/search", linkedMapOf("q%20value" to "a%2Fb"), encoded = true)
        assertEquals("q%20value=a%2Fb", encodedBuilder.build().url.encodedQuery)
    }

    @Test
    fun getEncodedQueryReplacesExistingQueryIncludingNull() {
        val requestBuilder = Request.Builder()
        requestBuilder.get("https://example.test/search?old=1", "new=a%20b")
        assertEquals("new=a%20b", requestBuilder.build().url.encodedQuery)
        val withoutQueryBuilder = Request.Builder()
        withoutQueryBuilder.get("https://example.test/search?old=1", null)
        assertEquals(null, withoutQueryBuilder.build().url.encodedQuery)
    }

    @Test
    fun headersUseAddHeaderAndFormHelpersPreserveEncodingContract() {
        val builder = Request.Builder().url("https://example.test/")
        builder.addHeaders(mapOf("X-Test" to "one"))
        builder.addHeaders(mapOf("X-Test" to "two"))
        builder.postForm(linkedMapOf("a b" to "x/y"))
        val request = builder.build()
        assertEquals(listOf("one", "two"), request.headers.values("X-Test"))
        val body = request.body as FormBody
        assertEquals("a b", body.name(0))
        assertEquals("x/y", body.value(0))
        val encodedBuilder = Request.Builder().url("https://example.test/")
        encodedBuilder.postForm(linkedMapOf("a%20b" to "x%2Fy"), encoded = true)
        val encoded = encodedBuilder.build().body as FormBody
        assertEquals("a%20b", encoded.encodedName(0))
        assertEquals("x%2Fy", encoded.encodedValue(0))
    }

    @Test
    fun rawFormAndJsonHelpersSetExpectedBodiesAndMediaTypes() {
        val formBuilder = Request.Builder().url("https://example.test/")
        formBuilder.postForm("a=one%20two")
        val form = formBuilder.build()
        assertEquals("application/x-www-form-urlencoded", form.body!!.contentType()!!.let { "${it.type}/${it.subtype}" })
        assertEquals("a=one%20two", bodyText(form))
        val jsonBuilder = Request.Builder().url("https://example.test/")
        jsonBuilder.postJson("{\"title\":\"book\"}")
        val json = jsonBuilder.build()
        assertEquals("application/json", json.body!!.contentType()!!.let { "${it.type}/${it.subtype}" })
        assertEquals("UTF-8", json.body!!.contentType()!!.charset()!!.name())
        assertEquals("{\"title\":\"book\"}", bodyText(json))
        val unchangedBuilder = Request.Builder().url("https://example.test/")
        unchangedBuilder.postJson(null)
        assertEquals(null, unchangedBuilder.build().body)
    }

    @Test
    fun multipartFileValuesUseFileRequestBody() {
        val file = File.createTempFile("legado-upload-", ".txt")
        try {
            file.writeText("file-content")
            val builder = Request.Builder().url("https://example.test/")
            builder.postMultipart(null, mapOf("upload" to mapOf("fileName" to file.name, "file" to file, "contentType" to "text/plain")))
            val body = builder.build().body as MultipartBody
            val wire = Buffer().also { body.writeTo(it) }.readUtf8()
            assertTrue(wire.contains("filename=\"" + file.name + "\""))
            assertTrue(wire.contains("file-content"))
        } finally { file.delete() }
    }

    @Test
    fun multipartSupportsFieldsByteArraysStringsAndJsonFallback() {
        val builder = Request.Builder().url("https://example.test/")
        builder.postMultipart(
            "multipart/form-data",
            linkedMapOf(
                "title" to "Novel",
                "binary" to mapOf("fileName" to "cover.bin", "file" to byteArrayOf(1, 2, 3), "contentType" to "application/octet-stream"),
                "textFile" to mapOf("fileName" to "note.txt", "file" to "hello", "contentType" to "text/plain"),
                "jsonFile" to mapOf("fileName" to "meta.json", "file" to mapOf("count" to 2), "contentType" to "application/json"),
            ),
        )
        val body = builder.build().body as MultipartBody
        assertEquals("multipart", body.contentType().type)
        assertEquals("form-data", body.contentType().subtype)
        assertEquals(4, body.size)
        val wire = Buffer().also { body.writeTo(it) }.readUtf8()
        assertTrue(wire.contains("name=\"title\""))
        assertTrue(wire.contains("name=\"binary\"; filename=\"cover.bin\""))
        assertTrue(wire.contains("name=\"textFile\"; filename=\"note.txt\""))
        assertTrue(wire.contains("name=\"jsonFile\"; filename=\"meta.json\""))
        assertTrue(wire.contains("\"count\""))
        assertTrue(wire.contains("2"))
        assertFalse(wire.contains("application/x-www-form-urlencoded"))
    }

    private fun bodyText(request: okhttp3.Request): String =
        Buffer().also { request.body!!.writeTo(it) }.readUtf8()
}
