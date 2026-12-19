package top.uxjl.echo.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.uxjl.echo.data.FilterRuleEntity
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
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
 * Zero telemetry, zero POST/upload, bounded size and timeout.
 */
object OnlineRuleUpdater {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_RULES_BYTES = 512 * 1024
    private const val MAX_DICT_BYTES = 2 * 1024 * 1024
    private const val OVERRIDE_DIR = "dict"
    private const val OVERRIDE_FILE = "app_dict_override.tsv"

    fun overrideDictFile(context: Context): File {
        val dir = File(context.filesDir, OVERRIDE_DIR)
        return File(dir, OVERRIDE_FILE)
    }

    suspend fun fetchRules(urlStr: String): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = urlStr.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext SyncResult(false, "仅允许 HTTPS 安全地址")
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
        } catch (t: Throwable) {
            SyncResult(false, "拉取失败：${t.message ?: "网络异常"}")
        }
    }

    suspend fun fetchAppDict(context: Context, urlStr: String): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = urlStr.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext SyncResult(false, "仅允许 HTTPS 安全地址")
        }
        try {
            val rawBytes = httpGetBytes(cleanUrl, MAX_DICT_BYTES)
            val isGzip = rawBytes.size >= 2 &&
                rawBytes[0] == 0x1f.toByte() &&
                rawBytes[1] == 0x8b.toByte()

            val tsvText = if (isGzip) {
                GZIPInputStream(rawBytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                rawBytes.toString(Charsets.UTF_8)
            }

            val validLines = mutableListOf<String>()
            for (rawLine in tsvText.lineSequence()) {
                val line = rawLine.trim()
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
            val tmp = File(target.parentFile, "$OVERRIDE_FILE.tmp")
            tmp.writeText(validLines.joinToString("\n"), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(validLines.joinToString("\n"), Charsets.UTF_8)
                tmp.delete()
            }

            AppCategorizer.reloadOverrides(context)
            SyncResult(true, "已热更新 ${validLines.size} 条应用分类", dictEntries = validLines.size)
        } catch (t: Throwable) {
            SyncResult(false, "字典拉取失败：${t.message ?: "网络异常"}")
        }
    }

    private fun httpGetBytes(urlStr: String, maxBytes: Int): ByteArray {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Echo-Android/1.5")
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val out = ByteArrayOutputStream()
            BufferedInputStream(conn.inputStream).use { input ->
                val buf = ByteArray(8192)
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
}
