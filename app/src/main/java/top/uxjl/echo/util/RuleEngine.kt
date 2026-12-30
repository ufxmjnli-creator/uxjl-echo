package top.uxjl.echo.util

import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import java.time.Instant
import java.time.ZoneId
import java.util.regex.PatternSyntaxException

data class RuleEvaluation(
    val shouldCancelFromShade: Boolean = false,
    val shouldDropFromArchive: Boolean = false,
    val shouldAutoStar: Boolean = false,
    val shouldPriorityAlert: Boolean = false,
    val shouldPrivacyMask: Boolean = false,
    val matchedRuleName: String? = null
)

data class PatternValidationResult(
    val ok: Boolean,
    val errorMessage: String = ""
)

object RuleEngine {
    private const val MAX_COOLDOWN_KEYS = 250
    private const val REGEX_CACHE_SIZE = 128
    const val MAX_PATTERN_LENGTH = 512
    private const val MAX_EVAL_TEXT_LENGTH = 4_096

    private val cooldownLock = Any()
    private val lastAlertByThread = object : LinkedHashMap<String, Long>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean {
            return size > MAX_COOLDOWN_KEYS
        }
    }

    private val regexCacheLock = Any()
    private val regexCache = object : LinkedHashMap<String, Regex>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex>?): Boolean {
            return size > REGEX_CACHE_SIZE
        }
    }

    // Critical safety guardrail: never auto-dismiss OTPs, security alerts, or payment/delivery codes via wildcard rules
    private val safetyGuardRegex = Regex(
        """验证码|校验码|动态密码|动态码|一次性密码|登录码|安全码|确认码|短信口令|安全口令|取件码|取货码|提货码|开箱码|登录提醒|异地登录|安全警告|(?i)(verification code|security code|one-time password|security alert|2fa|login code|auth code|passcode|\botp\b)"""
    )

    private val timeRangeRegex = Regex("""^(\d{1,2}):(\d{2})\s*[-~]\s*(\d{1,2}):(\d{2})$""")
    // Reject nested quantifiers (including ((a+))+, ((a+)|b)+, (a+)+), quantified alternation (a|aa)+, & polynomial wildcard chains while allowing safe (?:...) without outer quantifier
    private val nestedQuantifierRegex = Regex(
        """\((?:\?[imsxduU:-]+:)?(?:[^()\[\]]|\[[^\]]*\])*(?:[+*]|\{\d+,\d*\})(?:[^()\[\]]|\[[^\]]*\])*\)\s*\)*\s*(?:[+*]|\{\d+(?:,\d*)?\})|\([^()]*\([^()]*(?:[+*]|\{\d+,\d*\})[^()]*\)[^()]*\)\s*(?:[+*]|\{\d+(?:,\d*)?\})|\([^()]*\([^()]*\)[^()]*(?:[+*]|\{\d+,\d*\})[^()]*\)\s*(?:[+*]|\{\d+(?:,\d*)?\})|\([^()]*(?:[+*]|\{\d+,\d*\})[^()]*\([^()]*\)[^()]*\)\s*(?:[+*]|\{\d+(?:,\d*)?\})|\([^()]*\|[^()]*\)\s*(?:[+*]|\{\d+(?:,\d*)?\})|(?:\\[wdsS]|\.)[+*](?:\\[wdsS]|\.){0,2}[+*](?:\\[wdsS]|\.)[+*]"""
    )
    private val backreferenceRegex = Regex("""\\[1-9]|\\k<""")
    private val largeQuantifierRegex = Regex("""\{(\d+)(?:,(\d*))?\}""")

    fun validatePattern(pattern: String, isRegex: Boolean, allowEmpty: Boolean = false): PatternValidationResult {
        val p = pattern.trim()
        if (p.isEmpty()) {
            return if (allowEmpty) PatternValidationResult(true) else PatternValidationResult(false, "请填写匹配内容")
        }
        if (p.length > MAX_PATTERN_LENGTH) {
            return PatternValidationResult(false, "匹配内容过长，请控制在 $MAX_PATTERN_LENGTH 个字符内")
        }
        if (!isRegex) return PatternValidationResult(true)

        if (nestedQuantifierRegex.containsMatchIn(p) || backreferenceRegex.containsMatchIn(p)) {
            return PatternValidationResult(false, "这个表达式可能拖慢匹配速度，请简化重复量词")
        }
        for (m in largeQuantifierRegex.findAll(p)) {
            val minN = m.groupValues[1].toIntOrNull() ?: 0
            val hasComma = m.value.contains(',')
            val maxM = if (hasComma && m.groupValues[2].isEmpty()) Int.MAX_VALUE else (m.groupValues[2].toIntOrNull() ?: minN)
            if (minN > 50 || maxM > 100) {
                return PatternValidationResult(false, "这个表达式可能拖慢匹配速度，请简化重复量词")
            }
        }
        return try {
            Regex(p)
            PatternValidationResult(true)
        } catch (_: PatternSyntaxException) {
            PatternValidationResult(false, "正则表达式格式有误，请检查括号或转义")
        } catch (_: Throwable) {
            PatternValidationResult(false, "正则表达式格式有误，请检查括号或转义")
        }
    }

    fun validateTimeRange(rangeStr: String): PatternValidationResult {
        val trimmed = rangeStr.trim()
        if (trimmed.isEmpty()) return PatternValidationResult(true)
        val match = timeRangeRegex.matchEntire(trimmed)
            ?: return PatternValidationResult(false, "时间段格式请写为 HH:mm-HH:mm，例如 22:00-08:00")
        val sh = match.groupValues[1].toIntOrNull() ?: -1
        val sm = match.groupValues[2].toIntOrNull() ?: -1
        val eh = match.groupValues[3].toIntOrNull() ?: -1
        val em = match.groupValues[4].toIntOrNull() ?: -1
        if (sh !in 0..23 || sm !in 0..59 || eh !in 0..23 || em !in 0..59) {
            return PatternValidationResult(false, "时间段超出 00:00-23:59 范围")
        }
        return PatternValidationResult(true)
    }

    private fun getCachedRegex(pattern: String): Regex? {
        synchronized(regexCacheLock) {
            regexCache[pattern]?.let { return it }
        }
        if (!validatePattern(pattern, isRegex = true, allowEmpty = false).ok) {
            return null
        }
        val compiled = try {
            Regex(pattern)
        } catch (_: Throwable) {
            return null
        }
        synchronized(regexCacheLock) {
            regexCache[pattern] = compiled
        }
        return compiled
    }

    fun evaluate(
        rules: List<FilterRuleEntity>,
        packageName: String,
        category: AppCategory,
        title: String,
        content: String,
        otpCode: String?,
        nowMs: Long,
        enableSafetyGuard: Boolean = true
    ): RuleEvaluation {
        val combined = "$title\n$content".take(MAX_EVAL_TEXT_LENGTH)
        val isProtectedCritical = enableSafetyGuard && (otpCode != null || safetyGuardRegex.containsMatchIn(combined))

        var autoStar = false
        var priorityAlert = false
        var matchedPositiveRuleName: String? = null

        for (rule in rules) {
            if (!rule.enabled) continue
            if (!matchesTimeRange(rule.activeTimeRange, nowMs)) continue
            if (!matchesScope(rule.packageFilter, packageName, category)) continue
            if (!matchesText(rule.pattern, rule.isRegex, combined)) continue

            when (rule.action) {
                RuleAction.STAR -> {
                    autoStar = true
                    if (matchedPositiveRuleName == null) matchedPositiveRuleName = rule.name
                }
                RuleAction.PRIORITY_ALERT -> {
                    autoStar = true
                    priorityAlert = true
                    matchedPositiveRuleName = rule.name
                }
                RuleAction.PRIVACY_MASK -> {
                    return RuleEvaluation(
                        shouldCancelFromShade = true,
                        shouldDropFromArchive = false,
                        shouldAutoStar = autoStar,
                        shouldPriorityAlert = priorityAlert,
                        shouldPrivacyMask = true,
                        matchedRuleName = rule.name
                    )
                }
                RuleAction.DISMISS_ARCHIVE -> {
                    if (isProtectedCritical && !isExactPackageRule(rule.packageFilter, packageName)) continue
                    return RuleEvaluation(
                        shouldCancelFromShade = true,
                        shouldDropFromArchive = false,
                        shouldAutoStar = autoStar,
                        shouldPriorityAlert = priorityAlert,
                        matchedRuleName = rule.name
                    )
                }
                RuleAction.DISMISS_DROP -> {
                    if (isProtectedCritical && !isExactPackageRule(rule.packageFilter, packageName)) continue
                    return RuleEvaluation(
                        shouldCancelFromShade = true,
                        shouldDropFromArchive = true,
                        shouldAutoStar = false,
                        matchedRuleName = rule.name
                    )
                }
                RuleAction.COOLDOWN -> {
                    val windowMs = rule.cooldownSec.coerceAtLeast(10) * 1000L
                    val threadKey = "$packageName::${title.trim()}"
                    val suppressed = synchronized(cooldownLock) {
                        val last = lastAlertByThread[threadKey]
                        if (last != null && nowMs >= last && (nowMs - last) < windowMs) {
                            true
                        } else {
                            lastAlertByThread[threadKey] = nowMs
                            false
                        }
                    }
                    if (suppressed && !isProtectedCritical) {
                        return RuleEvaluation(
                            shouldCancelFromShade = true,
                            shouldDropFromArchive = false,
                            shouldAutoStar = autoStar,
                            shouldPriorityAlert = priorityAlert,
                            matchedRuleName = rule.name
                        )
                    }
                }
            }
        }

        return RuleEvaluation(
            shouldAutoStar = autoStar,
            shouldPriorityAlert = priorityAlert,
            matchedRuleName = matchedPositiveRuleName
        )
    }

    internal fun matchesTimeRange(rangeStr: String, nowMs: Long): Boolean {
        val trimmed = rangeStr.trim()
        if (trimmed.isEmpty()) return true
        val match = timeRangeRegex.matchEntire(trimmed) ?: return false
        val sh = match.groupValues[1].toIntOrNull() ?: return false
        val sm = match.groupValues[2].toIntOrNull() ?: return false
        val eh = match.groupValues[3].toIntOrNull() ?: return false
        val em = match.groupValues[4].toIntOrNull() ?: return false
        if (sh !in 0..23 || sm !in 0..59 || eh !in 0..23 || em !in 0..59) return false

        val startMin = sh * 60 + sm
        val endMin = eh * 60 + em
        if (startMin == endMin) return true

        val zdt = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
        val nowMin = zdt.hour * 60 + zdt.minute
        return if (startMin < endMin) {
            nowMin in startMin until endMin
        } else {
            // Overnight window, e.g. 22:00-08:00
            nowMin >= startMin || nowMin < endMin
        }
    }

    private fun isExactPackageRule(filter: String, packageName: String): Boolean {
        return filter.trim().equals(packageName, ignoreCase = false)
    }

    private fun matchesScope(filter: String, packageName: String, category: AppCategory): Boolean {
        val f = filter.trim()
        if (f.isEmpty() || f == "*") return true
        if (f.startsWith("CAT:", ignoreCase = true)) {
            val targetCat = f.substring(4).trim().uppercase()
            return category.code == targetCat
        }
        return f.split(",").any { it.trim() == packageName }
    }

    private fun matchesText(pattern: String, isRegex: Boolean, text: String): Boolean {
        val p = pattern.trim()
        if (p.isEmpty()) return true
        return if (isRegex) {
            val cached = getCachedRegex(p)
            if (cached != null) {
                try {
                    cached.containsMatchIn(text)
                } catch (_: Throwable) {
                    false
                }
            } else {
                text.contains(p, ignoreCase = true)
            }
        } else {
            text.contains(p, ignoreCase = true)
        }
    }
}
