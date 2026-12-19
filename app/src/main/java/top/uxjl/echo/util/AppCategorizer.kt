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
 * 5-Layer Freshness-First App Categorizer with Channel-Suffix Normalization
 * & Local Chinese App-Name Semantic Fallback:
 *   Layer 0: Locally hot-updated override dictionary (`filesDir/dict/app_dict_override.tsv`)
 *   Layer 1: Bundled active curated TSV asset (`assets/app_dict_active.tsv`)
 *   Layer 2: Live Android installed APK metadata (`ApplicationInfo.category` — never stale)
 *   Layer 3: Bundled 18.8K long-tail gzipped asset (`assets/app_dict_legacy.tsv.gz`)
 *   Layer 4: Pure game-channel suffixes + OEM prefixes + high-precision Chinese `appName` semantics
 */
object AppCategorizer {
    private const val ACTIVE_ASSET = "app_dict_active.tsv"
    private const val LEGACY_ASSET = "app_dict_legacy.tsv.gz"

    @Volatile
    private var overrideDict: Map<String, AppCategory>? = null

    @Volatile
    private var activeDict: Map<String, AppCategory>? = null

    @Volatile
    private var legacyDict: Map<String, AppCategory>? = null

    // Multi-segment suffixes must appear before shorter suffixes
    private val channelSuffixes = listOf(
        ".nearme.gamecenter",
        ".aligames",
        ".bilibili",
        ".hihonor",
        ".huawei",
        ".xiaomi",
        ".heytap",
        ".lenovo",
        ".guopan",
        ".overseas",
        ".global",
        ".honor",
        ".m4399",
        ".qihoo",
        ".speed",
        ".oppo",
        ".vivo",
        ".ysdk",
        ".lite",
        ".mini",
        ".mi",
        ".uc",
        ".mz",
        ".gp",
        ".in"
    )

    // Unambiguous game-distribution channel suffixes
    private val pureGameChannelSuffixes = listOf(
        ".nearme.gamecenter",
        ".aligames",
        ".m4399",
        ".guopan",
        ".ysdk"
    )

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

    fun reloadOverrides(context: Context) {
        synchronized(this) {
            overrideDict = null
        }
        loadOverrideDict(context)
    }

    fun resolve(
        context: Context,
        packageName: String,
        appName: String = "",
        title: String = "",
        content: String = ""
    ): AppCategory {
        val basePkg = stripChannelSuffix(packageName)

        // Layer 0: Locally hot-updated dictionary (exact -> stripped channel base)
        val override = loadOverrideDict(context)
        override[packageName]?.let { return it }
        if (basePkg != null) override[basePkg]?.let { return it }

        // Layer 1: Bundled 2026 active curated dictionary (exact -> stripped channel base)
        val active = loadActiveDict(context)
        active[packageName]?.let { return it }
        if (basePkg != null) active[basePkg]?.let { return it }

        // Layer 2: Live installed APK category from Android OS (always up-to-date)
        resolveFromOsCategory(context, packageName)?.let { return it }

        // Layer 3: Bundled long-tail fallback dictionary (exact -> stripped channel base)
        val legacy = loadLegacyDict(context)
        legacy[packageName]?.let { return it }
        if (basePkg != null) legacy[basePkg]?.let { return it }

        // Layer 4: Pure game-channel suffixes, high-precision Chinese appName semantics, and OEM prefixes
        return resolveByHeuristics(context, packageName, appName, title, content)
    }

    private fun stripChannelSuffix(packageName: String): String? {
        val lower = packageName.lowercase()
        for (suffix in channelSuffixes) {
            if (lower.endsWith(suffix) && packageName.length > suffix.length + 3) {
                return packageName.substring(0, packageName.length - suffix.length)
            }
        }
        return null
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
        appName: String,
        title: String,
        content: String
    ): AppCategory {
        val lowerPkg = packageName.lowercase()
        val lowerName = appName.lowercase()
        val combinedText = "$title $content".lowercase()

        // Screenshot detection
        if (lowerPkg.contains("screenshot") || combinedText.contains("截屏") || combinedText.contains("截图") || combinedText.contains("screenshot")) {
            return AppCategory.SYSTEM
        }

        // Pure game-store channel suffixes
        if (pureGameChannelSuffixes.any { lowerPkg.endsWith(it) }) {
            return AppCategory.NEWS
        }

        // High-precision Chinese appName semantic classification (never expires, handles regional & niche CN apps)
        if (lowerName.isNotEmpty()) {
            if (containsAny(lowerName, "银行", "农信", "农商", "证券", "基金", "理财", "保险", "信用卡", "云闪付", "钱包", "支付", "医保", "社保", "公积金", "个税", "税务", "记账")) {
                return AppCategory.FINANCE
            }
            if (containsAny(lowerName, "外卖", "买菜", "生鲜", "商城", "购物", "快递", "驿站", "航空", "铁路", "打车", "出行", "酒店", "民宿", "营业厅", "加油", "充电", "停车", "公交", "地铁")) {
                return AppCategory.SHOPPING
            }
            if (containsAny(lowerName, "网盘", "云盘", "浏览器", "邮箱", "办公", "文档", "笔记", "翻译", "词典", "输入法", "扫描", "远程", "智能家居", "打印机", "挂号", "医院")) {
                return AppCategory.TOOLS
            }
            if (containsAny(lowerName, "视频", "影视", "音乐", "听书", "播客", "小说", "阅读", "漫画", "动漫", "直播", "新闻", "资讯", "加速器")) {
                return AppCategory.NEWS
            }
            if (containsAny(lowerName, "聊天", "交友", "社区", "论坛")) {
                return AppCategory.SOCIAL
            }
            if (containsAny(lowerName, "应用商店", "软件商店", "应用市场", "安全中心", "手机管家", "文件管理")) {
                return AppCategory.SYSTEM
            }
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

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        for (k in keywords) {
            if (text.contains(k)) return true
        }
        return false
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

    private fun loadOverrideDict(context: Context): Map<String, AppCategory> {
        overrideDict?.let { return it }
        return synchronized(this) {
            overrideDict ?: run {
                val map = HashMap<String, AppCategory>()
                val file = OnlineRuleUpdater.overrideDictFile(context)
                if (file.exists() && file.isFile) {
                    try {
                        file.bufferedReader(Charsets.UTF_8).useLines { lines ->
                            parseTsvLines(lines, map)
                        }
                    } catch (_: Throwable) {
                    }
                }
                map.also { overrideDict = it }
            }
        }
    }

    private fun loadActiveDict(context: Context): Map<String, AppCategory> {
        activeDict?.let { return it }
        return synchronized(this) {
            activeDict ?: run {
                val map = HashMap<String, AppCategory>(640)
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
