package top.uxjl.echo.util

import kotlinx.coroutines.CancellationException

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.uxjl.echo.data.FilterRuleEntity
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.zip.GZIPInputStream

data class SyncResult(
    val ok: Boolean,
    val message: String,
    val rules: List<FilterRuleEntity> = emptyList(),
    val dictEntries: Int = 0
)

/**
 * Strictly one-way HTTPS GET fetcher for rules.json and app_dict.tsv(.gz).
 * Zero telemetry, zero POST/upload, SSRF-checked, bounded wire & decompressed size.
 */
object OnlineRuleUpdater {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_RULES_BYTES = 512 * 1024
    private const val MAX_DICT_BYTES = 2 * 1024 * 1024
    private const val MAX_DICT_DECOMPRESSED_BYTES = 8 * 1024 * 1024
    private const val MAX_REDIRECTS = 3
    private const val OVERRIDE_DIR = "dict"
    private const val OVERRIDE_FILE = "app_dict_override.tsv"

    fun overrideDictFile(context: Context): File {
        val dir = File(context.filesDir, OVERRIDE_DIR)
        return File(dir, OVERRIDE_FILE)
    }

    suspend fun fetchRules(urlStr: String): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = urlStr.trim()
        val check = NetworkSecurityGuard.validateHttpsPublicUrl(cleanUrl)
        if (!check.ok) {
            return@withContext SyncResult(false, check.errorMessage)
        }
        try {
            val bytes = httpGetBytes(cleanUrl, MAX_RULES_BYTES)
            val text = bytes.toString(Charsets.UTF_8)
            val parsed = PresetRules.importFromJson(text)
            if (parsed.isEmpty()) {
                SyncResult(false, "远端 JSON 中未找到有效规则")
            } else {
                SyncResult(true, "已拉取 ${parsed.size} 条规则", rules = parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            SyncResult(false, "拉取失败：${t.message ?: "网络异常"}")
        }
    }

    suspend fun fetchAppDict(context: Context, urlStr: String): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = urlStr.trim()
        val check = NetworkSecurityGuard.validateHttpsPublicUrl(cleanUrl)
        if (!check.ok) {
            return@withContext SyncResult(false, check.errorMessage)
        }
        try {
            val rawBytes = httpGetBytes(cleanUrl, MAX_DICT_BYTES)
            val isGzip = rawBytes.size >= 2 &&
                rawBytes[0] == 0x1f.toByte() &&
                rawBytes[1] == 0x8b.toByte()

            val tsvText = if (isGzip) {
                gunzipBounded(rawBytes, MAX_DICT_DECOMPRESSED_BYTES).toString(Charsets.UTF_8)
            } else {
                rawBytes.toString(Charsets.UTF_8)
            }

            val validLines = mutableListOf<String>()
            for (rawLine in tsvText.lineSequence()) {
                val line = rawLine.removePrefix("\uFEFF").trim()
                if (line.isEmpty() || line.startsWith("#")) continue
                val tabIdx = line.indexOf('\t')
                if (tabIdx <= 0 || tabIdx >= line.length - 1) continue
                val pkg = line.substring(0, tabIdx).trim()
                val cat = AppCategory.fromCode(line.substring(tabIdx + 1).trim())
                if (pkg.contains('.') && cat != AppCategory.OTHER) {
                    validLines.add("$pkg\t${cat.code}")
                }
            }

            if (validLines.isEmpty()) {
                return@withContext SyncResult(false, "未解析到有效的应用分类条目")
            }

            val target = overrideDictFile(context)
            target.parentFile?.mkdirs()
            val tmp = File.createTempFile("echo_cat_override_", ".tmp", target.parentFile)
            try {
                tmp.writeText(validLines.joinToString("\n"), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(validLines.joinToString("\n"), Charsets.UTF_8)
                }
            } finally {
                if (tmp.exists()) tmp.delete()
            }

            AppCategorizer.reloadOverrides(context)
            SyncResult(true, "已热更新 ${validLines.size} 条应用分类", dictEntries = validLines.size)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            SyncResult(false, "字典拉取失败：${t.message ?: "网络异常"}")
        }
    }

    private fun gunzipBounded(compressed: ByteArray, maxDecompressedBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPInputStream(compressed.inputStream()).use { gzip ->
            val buf = ByteArray(8_192)
            var total = 0
            while (true) {
                val n = gzip.read(buf)
                if (n == -1) break
                total += n
                if (total > maxDecompressedBytes) {
                    throw IllegalStateException("解压后文件超过大小上限")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toByteArray()
    }

    private fun httpGetBytes(initialUrl: String, maxBytes: Int): ByteArray {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            val check = NetworkSecurityGuard.validateHttpsPublicUrl(currentUrl)
            if (!check.ok) {
                throw IllegalStateException(check.errorMessage)
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Echo-Android/26.12")
                setRequestProperty("Accept", "application/json, text/plain, */*")
            }
            try {
                val code = conn.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    if (hop >= MAX_REDIRECTS) {
                        throw IllegalStateException("重定向次数过多")
                    }
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) {
                        throw IllegalStateException("重定向地址无效")
                    }
                    currentUrl = URI(currentUrl).resolve(location).toString()
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code")
                }
                val out = ByteArrayOutputStream()
                BufferedInputStream(conn.inputStream).use { input ->
                    val buf = ByteArray(8_192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) {
                            throw IllegalStateException("文件超过安全大小上限")
                        }
                        out.write(buf, 0, read)
                    }
                }
                return out.toByteArray()
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("重定向次数过多")
    }
}
