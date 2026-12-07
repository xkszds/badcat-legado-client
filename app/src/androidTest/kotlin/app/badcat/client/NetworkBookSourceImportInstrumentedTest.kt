package app.badcat.client

import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSourceCodec
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.URL
import java.security.MessageDigest

/**
 * Live public aggregate import attempt through the same importer and catalog used by
 * SourceCatalogActivity. This test only downloads/parses/stores descriptors: it never
 * evaluates third-party JS or requests any book-site URL.
 */
@RunWith(AndroidJUnit4::class)
class NetworkBookSourceImportInstrumentedTest {
    private data class PublicBundle(val label: String, val url: String)

    @Test
    fun attemptsPublicAggregateBundlesThroughProductionNetworkImporter() = runBlocking {
        val bundles = listOf(
            PublicBundle(
                "XIU2-Yuedu",
                "https://cdn.jsdelivr.net/gh/XIU2/Yuedu@master/shuyuan",
            ),
            PublicBundle(
                "YCK-novel",
                "https://raw.githubusercontent.com/liufuyou/read/main/sources/yck-novel.json",
            ),
            PublicBundle(
                "Yiove-novel",
                "https://raw.githubusercontent.com/liufuyou/read/main/sources/yiove-novel.json",
            ),
            PublicBundle(
                "Shidahuilang-large",
                "https://raw.githubusercontent.com/shidahuilang/shuyuan-bak/main/good.json",
            ),
            PublicBundle(
                "cjj-aggregate",
                "https://raw.githubusercontent.com/cjj200011222/legado-booksource/master/all.json",
            ),
        )

        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val root = File(targetContext.cacheDir, "network-book-source-import").apply {
            deleteRecursively()
            check(mkdirs() || isDirectory) {
                "Unable to create isolated production-app cache directory for network import tests"
            }
        }
        val combinedContext = isolatedContext(targetContext, File(root, "combined"))
        val combinedCatalog = FileBookSourceCatalog(combinedContext)
        val importer = BookSourceNetworkImporter()
        val rows = JSONArray()
        var fetchSuccesses = 0
        var standaloneImports = 0
        var sequentialImports = 0

        try {
            bundles.forEachIndexed { index, bundle ->
                val row = JSONObject()
                    .put("label", bundle.label)
                    .put("host", runCatching { URL(bundle.url).host }.getOrDefault("invalid"))
                rows.put(row)

                when (val fetched = importer.fetch(bundle.url)) {
                    is EngineResult.Failure -> {
                        row.put("fetchStatus", "fail")
                            .put("failureCode", fetched.code.name)
                            .put("failure", sanitizeFailure(fetched.message))
                        return@forEachIndexed
                    }
                    is EngineResult.Success -> {
                        fetchSuccesses++
                        val json = fetched.value
                        val descriptorBytes = json.toByteArray(Charsets.UTF_8)
                        row.put("fetchStatus", "pass")
                            .put("responseBytes", descriptorBytes.size)
                            .put("sha256", sha256(descriptorBytes))
                        val shape = inspectDocument(json)
                        row.put("jsonShape", shape.optString("shape"))
                            .put("descriptorCount", shape.optInt("count"))
                            .put("duplicateIds", shape.optInt("duplicateIds"))

                        val standalone = FileBookSourceCatalog(
                            isolatedContext(targetContext, File(root, "standalone-$index")),
                        )
                        when (val imported = standalone.importJson(json)) {
                            is EngineResult.Success -> {
                                standaloneImports++
                                row.put("standaloneImport", "pass")
                                    .put("standaloneImportedCount", imported.value)
                            }
                            is EngineResult.Failure -> row.put("standaloneImport", "fail")
                                .put("standaloneFailureCode", imported.code.name)
                                .put("standaloneFailureType", imported.cause?.javaClass?.simpleName ?: "none")
                                .put("standaloneFailure", sanitizeFailure(imported.message))
                                .put("standaloneFailureDetail", safeFailureDetail(imported.message, imported.cause))
                        }

                        when (val imported = combinedCatalog.importJson(json)) {
                            is EngineResult.Success -> {
                                sequentialImports++
                                row.put("sequentialImport", "pass")
                                    .put("sequentialImportedCount", imported.value)
                                if (bundle.label == "YCK-novel" || bundle.label == "Yiove-novel") {
                                    val beforeCount = (combinedCatalog.all() as? EngineResult.Success)?.value?.size
                                    val repeated = combinedCatalog.importJson(json)
                                    val afterCount = (combinedCatalog.all() as? EngineResult.Success)?.value?.size
                                    row.put("repeatImport", if (repeated is EngineResult.Success) "pass" else "fail")
                                        .put("repeatCountStable", beforeCount != null && beforeCount == afterCount)
                                }
                            }
                            is EngineResult.Failure -> row.put("sequentialImport", "fail")
                                .put("sequentialFailureCode", imported.code.name)
                                .put("sequentialFailureType", imported.cause?.javaClass?.simpleName ?: "none")
                                .put("sequentialFailure", sanitizeFailure(imported.message))
                                .put("sequentialFailureDetail", safeFailureDetail(imported.message, imported.cause))
                        }
                        val combinedFile = File(combinedContext.filesDir, "legado-book-sources.json")
                        row.put("combinedCatalogBytes", combinedFile.takeIf(File::exists)?.length() ?: 0L)
                    }
                }
            }

            when (val all = combinedCatalog.all()) {
                is EngineResult.Success -> {
                    val combinedFile = File(combinedContext.filesDir, "legado-book-sources.json")
                    rows.put(
                        JSONObject()
                            .put("summary", true)
                            .put("persistedSourceCount", all.value.size)
                            .put("catalogBytes", combinedFile.takeIf(File::exists)?.length() ?: 0L),
                    )
                }
                is EngineResult.Failure -> rows.put(
                    JSONObject().put("summary", true).put("catalogReadFailure", sanitizeFailure(all.message)),
                )
            }

            val report = JSONObject()
                .put("task", "R3-NETWORK-BOOKSOURCE-IMPORT-20261206-001")
                .put("attemptedBundles", bundles.size)
                .put("fetchSuccesses", fetchSuccesses)
                .put("standaloneImportSuccesses", standaloneImports)
                .put("sequentialImportSuccesses", sequentialImports)
                .put("maxImportBytes", LegadoBookSourceCodec.MAX_IMPORT_BYTES)
                .put("maxSources", LegadoBookSourceCodec.MAX_SOURCES)
                .put("bundles", rows)
            val encoded = Base64.encodeToString(
                report.toString(2).toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP,
            )
            val chunks = encoded.chunked(2500)
            Log.i("BadcatBookSourceImport", "REPORT_PARTS=${chunks.size}")
            chunks.forEachIndexed { part, chunk ->
                Log.i("BadcatBookSourceImport", "REPORT_PART=$part/${chunks.size}:$chunk")
            }
            Log.i(
                "BadcatBookSourceImport",
                "SUMMARY attempted=${bundles.size} fetch=$fetchSuccesses standalone=$standaloneImports sequential=$sequentialImports",
            )

            assertTrue("No public aggregate URL could be fetched", fetchSuccesses > 0)
            assertTrue("No public aggregate descriptor bundle could be imported", standaloneImports > 0)
        } finally {
            root.deleteRecursively()
        }
    }

    private fun isolatedContext(base: Context, directory: File): Context {
        check(directory.mkdirs() || directory.isDirectory) {
            "Unable to create isolated book-source catalog directory"
        }
        return object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = directory
        }
    }

    private fun inspectDocument(json: String): JSONObject {
        val root = JsonParser.parseString(json)
        if (root.isJsonArray) {
            val seen = HashSet<String>()
            var duplicates = 0
            root.asJsonArray.forEach { item ->
                if (item.isJsonObject) {
                    val id = item.asJsonObject.get("bookSourceUrl")
                        ?.takeUnless { it.isJsonNull }
                        ?.asString
                    if (!id.isNullOrBlank() && !seen.add(id)) duplicates++
                }
            }
            return JSONObject()
                .put("shape", "array")
                .put("count", root.asJsonArray.size())
                .put("duplicateIds", duplicates)
        }
        if (root.isJsonObject && root.asJsonObject.has("sourceUrls")) {
            val urls = root.asJsonObject.get("sourceUrls")
            return JSONObject()
                .put("shape", "sourceUrls")
                .put("count", if (urls != null && urls.isJsonArray) urls.asJsonArray.size() else -1)
                .put("duplicateIds", 0)
        }
        return JSONObject()
            .put("shape", if (root.isJsonObject) "object" else "unsupported")
            .put("count", if (root.isJsonObject) 1 else 0)
            .put("duplicateIds", 0)
    }

    private fun sanitizeFailure(message: String): String {
        val normalized = message.lowercase()
        return when {
            "duplicate" in normalized -> "duplicate_source_identity"
            "sourceurls" in normalized -> "unsupported_source_urls_manifest"
            "32 mib" in normalized || "size limit" in normalized -> "catalog_size_limit"
            "5000" in normalized || "source limit" in normalized -> "source_count_limit"
            "utf-8" in normalized || "json" in normalized || "rule" in normalized -> "descriptor_parse_or_validation"
            else -> "import_or_storage_failure"
        }
    }

    /**
     * Keep the concrete parser/catalog rejection reason in CI evidence while
     * stripping URLs and credential-bearing values from public-source diagnostics.
     */
    private fun safeFailureDetail(message: String, cause: Throwable?): String {
        val causes = generateSequence(cause) { it.cause }
            .take(4)
            .mapNotNull { it.message?.takeIf(String::isNotBlank) }
            .distinct()
            .toList()
        return (listOf(message) + causes)
            .distinct()
            .joinToString(" | ")
            .replace(Regex("""(?i)https?://[^\\s"'<>]+"""), "<url>")
            .replace(
                Regex("""(?i)(cookie|authorization|token|api[_-]?key|secret|password)(\\s*[:=]\\s*)[^\\s,;"']+"""),
                "$1$2<redacted>",
            )
            .replace(Regex("""(?i)(bookSourceUrl\\s*[:=]\\s*)[^\\s,;"']+"""), "$1<url>")
            .replace(Regex("""\\s+"""), " ")
            .take(320)
            .ifBlank { cause?.javaClass?.simpleName ?: "no_failure_detail" }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
