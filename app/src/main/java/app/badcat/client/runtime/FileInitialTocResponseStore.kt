package app.badcat.client.runtime

import android.content.Context
import app.badcat.engine.InitialTocResponseStore
import app.badcat.engine.SourceHttpResponse
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Short-lived, app-private handoff for the pinned BookList.infoHtml -> BookInfo.tocHtml path.
 * The Intent carries only an opaque UUID; oversized or expired bodies simply fall back to HTTP.
 */
internal class FileInitialTocResponseStore(context: Context) : InitialTocResponseStore {
    private val directory = File(context.cacheDir, "legado-initial-toc-response")

    override suspend fun store(response: SourceHttpResponse): String? = withContext(Dispatchers.IO) {
        val body = response.body.toByteArray(Charsets.UTF_8)
        val contentType = response.contentType.orEmpty().toByteArray(Charsets.UTF_8)
        if (response.finalUrl.length > MAX_URL_CHARS || body.isEmpty() ||
            body.size > MAX_BODY_BYTES || contentType.size > MAX_CONTENT_TYPE_BYTES
        ) {
            return@withContext null
        }
        runCatching {
            directory.mkdirs()
            prune()
            val token = UUID.randomUUID().toString()
            val target = File(directory, "$token.bin")
            val temporary = File(directory, "$token.tmp")
            val fileOutput = FileOutputStream(temporary)
            DataOutputStream(fileOutput).use { output ->
                val urlBytes = response.finalUrl.toByteArray(Charsets.UTF_8)
                if (urlBytes.isEmpty() || urlBytes.size > MAX_URL_BYTES) {
                    temporary.delete()
                    return@withContext null
                }
                output.writeLong(System.currentTimeMillis())
                output.writeInt(response.statusCode)
                output.writeInt(urlBytes.size)
                output.write(urlBytes)
                output.writeInt(contentType.size)
                output.write(contentType)
                output.writeInt(body.size)
                output.write(body)
                output.flush()
                fileOutput.fd.sync()
            }
            if (!temporary.renameTo(target)) {
                temporary.delete()
                return@withContext null
            }
            prune()
            token
        }.getOrNull()
    }

    override suspend fun consume(token: String, expectedUrl: String): SourceHttpResponse? =
        withContext(Dispatchers.IO) {
            if (!TOKEN_PATTERN.matches(token) || expectedUrl.length > MAX_URL_CHARS) {
                return@withContext null
            }
            val file = File(directory, "$token.bin")
            try {
                if (!file.isFile || System.currentTimeMillis() - file.lastModified() > TTL_MILLIS) {
                    return@withContext null
                }
                DataInputStream(FileInputStream(file)).use { input ->
                    val storedAt = input.readLong()
                    val statusCode = input.readInt()
                    val urlSize = input.readInt()
                    if (urlSize !in 1..MAX_URL_BYTES || urlSize > input.available()) {
                        return@withContext null
                    }
                    val urlBytes = ByteArray(urlSize)
                    input.readFully(urlBytes)
                    val finalUrl = urlBytes.toString(Charsets.UTF_8)
                    val contentTypeSize = input.readInt()
                    if (contentTypeSize !in 0..MAX_CONTENT_TYPE_BYTES ||
                        contentTypeSize > input.available()
                    ) return@withContext null
                    val contentTypeBytes = ByteArray(contentTypeSize)
                    input.readFully(contentTypeBytes)
                    val contentType = contentTypeBytes.toString(Charsets.UTF_8).takeIf { it.isNotBlank() }
                    val size = input.readInt()
                    if (System.currentTimeMillis() - storedAt > TTL_MILLIS ||
                        finalUrl != expectedUrl || size !in 1..MAX_BODY_BYTES ||
                        size != input.available()
                    ) return@withContext null
                    val bytes = ByteArray(size)
                    input.readFully(bytes)
                    SourceHttpResponse(
                        statusCode = statusCode,
                        finalUrl = finalUrl,
                        body = bytes.toString(Charsets.UTF_8),
                        contentType = contentType,
                    )
                }
            } catch (_: Exception) {
                null
            } finally {
                file.delete()
            }
        }

    private fun prune() {
        val files = directory.listFiles()?.filter { it.isFile } ?: return
        val cutoff = System.currentTimeMillis() - TTL_MILLIS
        files.filter { it.lastModified() < cutoff || it.extension == "tmp" }.forEach(File::delete)
        val retained = directory.listFiles()?.filter { it.isFile && it.extension == "bin" }
            ?.sortedByDescending(File::lastModified).orEmpty()
        retained.drop(MAX_ENTRIES).forEach(File::delete)
    }

    private companion object {
        const val MAX_BODY_BYTES = 512 * 1024
        const val MAX_URL_CHARS = 32 * 1024
        const val MAX_URL_BYTES = 64 * 1024
        const val MAX_CONTENT_TYPE_BYTES = 4 * 1024
        const val MAX_ENTRIES = 32
        const val TTL_MILLIS = 5 * 60 * 1000L
        val TOKEN_PATTERN = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    }
}
