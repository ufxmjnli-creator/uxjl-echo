package top.uxjl.echo.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

enum class AppCategory(val code: String, val label: String) {
    SOCIAL("SOCIAL", "社交"),
    FINANCE("FINANCE", "金融"),
    SHOPPING("SHOPPING", "购物出行"),
    SYSTEM("SYSTEM", "系统截屏"),
    TOOLS("TOOLS", "效率工具"),
    NEWS("NEWS", "资讯影音"),
    OTHER("OTHER", "其他");

    companion object {
        fun fromCode(code: String?): AppCategory {
            return entries.firstOrNull { it.code == code } ?: OTHER
        }
    }
}

/**
 * 4-Layer Freshness-First App Categorizer:
 *   Layer 1: Active curated TSV asset (`assets/app_dict_active.tsv`)
 *   Layer 2: Live Android installed APK metadata (`ApplicationInfo.category` — never stale)
 *   Layer 3: Optional long-tail gzipped asset (`assets/app_dict_legacy.tsv.gz`)
 *   Layer 4: OEM prefix & keyword heuristics (resilient to ROM package renames)
 */
object AppCategorizer {
    private const val ACTIVE_ASSET = "app_dict_active.tsv"
    private const val LEGACY_ASSET = "app_dict_legacy.tsv.gz"

    @Volatile
    private var activeDict: Map<String, AppCategory>? = null

    @Volatile
    private var legacyDict: Map<String, AppCategory>? = null

    private val oemSystemPrefixes = listOf(
        "com.android.",
        "com.miui.",
        "com.xiaomi.",
        "com.oplus.",
        "com.coloros.",
        "com.heytap.",
        "com.vivo.",
        "com.bbk.",
        "com.hihonor.",
        "com.huawei.",
        "com.samsung.android."
    )

    fun resolve(context: Context, packageName: String, title: String = "", content: String = ""): AppCategory {
        // Layer 1: 2026 active curated dictionary
        loadActiveDict(context)[packageName]?.let { return it }

        // Layer 2: Live installed APK category from Android OS (always up-to-date)
        resolveFromOsCategory(context, packageName)?.let { return it }

        // Layer 3: Optional long-tail fallback dictionary (if bundled via sync_app_dict.py)
        loadLegacyDict(context)[packageName]?.let { return it }

        // Layer 4: Resilient prefix & keyword heuristics
        return resolveByHeuristics(context, packageName, title, content)
    }

    private fun resolveFromOsCategory(context: Context, packageName: String): AppCategory? {
        return try {
            val info = getAppInfo(context, packageName) ?: return null
            when (info.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                ApplicationInfo.CATEGORY_GAME -> AppCategory.NEWS
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.TOOLS
                ApplicationInfo.CATEGORY_MAPS -> AppCategory.SHOPPING
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun resolveByHeuristics(
        context: Context,
        packageName: String,
        title: String,
        content: String
    ): AppCategory {
        val lowerPkg = packageName.lowercase()
        val combinedText = "$title $content".lowercase()
        if (lowerPkg.contains("screenshot") || combinedText.contains("截屏") || combinedText.contains("截图") || combinedText.contains("screenshot")) {
            return AppCategory.SYSTEM
        }
        if (lowerPkg.contains("bank") || lowerPkg.contains("pay") || lowerPkg.contains("wallet")) {
            return AppCategory.FINANCE
        }
        if (oemSystemPrefixes.any { lowerPkg.startsWith(it) }) {
            return AppCategory.SYSTEM
        }
        val info = getAppInfo(context, packageName)
        if (info != null && (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
            return AppCategory.SYSTEM
        }
        return AppCategory.OTHER
    }

    private fun getAppInfo(context: Context, packageName: String): ApplicationInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadActiveDict(context: Context): Map<String, AppCategory> {
        activeDict?.let { return it }
        return synchronized(this) {
            activeDict ?: run {
                val map = HashMap<String, AppCategory>(160)
                try {
                    context.assets.open(ACTIVE_ASSET).use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                            parseTsvLines(lines, map)
                        }
                    }
                } catch (_: Throwable) {
                }
                map.also { activeDict = it }
            }
        }
    }

    private fun loadLegacyDict(context: Context): Map<String, AppCategory> {
        legacyDict?.let { return it }
        return synchronized(this) {
            legacyDict ?: run {
                val map = HashMap<String, AppCategory>()
                try {
                    context.assets.open(LEGACY_ASSET).use { raw ->
                        GZIPInputStream(raw).use { gz ->
                            BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).useLines { lines ->
                                parseTsvLines(lines, map)
                            }
                        }
                    }
                } catch (_: Throwable) {
                    // Optional asset not bundled; silently skip Layer 3
                }
                map.also { legacyDict = it }
            }
        }
    }

    private fun parseTsvLines(lines: Sequence<String>, out: MutableMap<String, AppCategory>) {
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val tabIdx = line.indexOf('\t')
            if (tabIdx <= 0 || tabIdx >= line.length - 1) continue
            val pkg = line.substring(0, tabIdx).trim()
            val cat = AppCategory.fromCode(line.substring(tabIdx + 1).trim())
            if (pkg.isNotEmpty() && cat != AppCategory.OTHER) {
                out[pkg] = cat
            }
        }
    }
}
