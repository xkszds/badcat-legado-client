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
        val plain = Request.Builder().get(
            "https://example.test/search?existing=1",
            linkedMapOf("q value" to "a/b"),
        ).build()
        assertEquals("existing=1&q%20value=a%2Fb", plain.url.encodedQuery)

        val encoded = Request.Builder().get(
            "https://example.test/search",
            linkedMapOf("q%20value" to "a%2Fb"),
            encoded = true,
        ).build()
        assertEquals("q%20value=a%2Fb", encoded.url.encodedQuery)
    }

    @Test
    fun getEncodedQueryReplacesExistingQueryIncludingNull() {
        val request = Request.Builder()
            .get("https://example.test/search?old=1", "new=a%20b")
            .build()
        assertEquals("new=a%20b", request.url.encodedQuery)

        val withoutQuery = Request.Builder()
            .get("https://example.test/search?old=1", null)
            .build()
        assertEquals(null, withoutQuery.url.encodedQuery)
    }

    @Test
    fun headersUseAddHeaderAndFormHelpersPreserveEncodingContract() {
        val request = Request.Builder()
            .addHeaders(mapOf("X-Test" to "one"))
            .addHeaders(mapOf("X-Test" to "two"))
            .postForm(linkedMapOf("a b" to "x/y"))
            .build()
        assertEquals(listOf("one", "two"), request.headers.values("X-Test"))
        val body = request.body as FormBody
        assertEquals("a b", body.encodedName(0))
        assertEquals("x/y", body.value(0))

        val encoded = Request.Builder()
            .postForm(linkedMapOf("a%20b" to "x%2Fy"), encoded = true)
            .build().body as FormBody
        assertEquals("a%20b", encoded.encodedName(0))
        assertEquals("x%2Fy", encoded.encodedValue(0))
    }

    @Test
    fun rawFormAndJsonHelpersSetExpectedBodiesAndMediaTypes() {
        val form = Request.Builder().postForm("a=one%20two").build()
        assertEquals("application/x-www-form-urlencoded", form.body!!.contentType()!!.type + "/" + form.body!!.contentType()!!.subtype)
        assertEquals("a=one%20two", bodyText(form))

        val json = Request.Builder().postJson("{\"title\":\"book\"}").build()
        assertEquals("application/json", json.body!!.contentType()!!.let { "${it.type}/${it.subtype}" })
        assertEquals("UTF-8", json.body!!.contentType()!!.charset()!!.name())
        assertEquals("{\"title\":\"book\"}", bodyText(json))

        val unchanged = Request.Builder().postJson(null).build()
        assertEquals(null, unchanged.body)
    }

    @Test
    fun multipartFileValuesUseFileRequestBody() {
        val file = File.createTempFile("legado-upload-", ".txt")
        try {
            file.writeText("file-content")
            val request = Request.Builder().postMultipart(
                null,
                mapOf(
                    "upload" to mapOf(
                        "fileName" to file.name,
                        "file" to file,
                        "contentType" to "text/plain",
                    ),
                ),
            ).build()
            val body = request.body as MultipartBody
            val wire = Buffer().also { body.writeTo(it) }.readUtf8()
            assertTrue(wire.contains("filename=\"" + file.name + "\""))
            assertTrue(wire.contains("file-content"))
        } finally {
            file.delete()
        }
    }
    @Test
    fun multipartSupportsFieldsByteArraysStringsAndJsonFallback() {
        val request = Request.Builder().postMultipart(
            "multipart/form-data",
            linkedMapOf(
                "title" to "Novel",
                "binary" to mapOf(
                    "fileName" to "cover.bin",
                    "file" to byteArrayOf(1, 2, 3),
                    "contentType" to "application/octet-stream",
                ),
                "textFile" to mapOf(
                    "fileName" to "note.txt",
                    "file" to "hello",
                    "contentType" to "text/plain",
                ),
                "jsonFile" to mapOf(
                    "fileName" to "meta.json",
                    "file" to mapOf("count" to 2),
                    "contentType" to "application/json",
                ),
            ),
        ).build()

        val body = request.body as MultipartBody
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
