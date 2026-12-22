package top.uxjl.echo.util

import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import java.util.Calendar

data class RuleEvaluation(
    val shouldCancelFromShade: Boolean = false,
    val shouldDropFromArchive: Boolean = false,
    val shouldAutoStar: Boolean = false,
    val shouldPriorityAlert: Boolean = false,
    val shouldPrivacyMask: Boolean = false,
    val matchedRuleName: String? = null
)

object RuleEngine {
    private const val MAX_COOLDOWN_KEYS = 250
    private val cooldownLock = Any()
    private val lastAlertByThread = object : LinkedHashMap<String, Long>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean {
            return size > MAX_COOLDOWN_KEYS
        }
    }

    // Critical safety guardrail: never auto-dismiss OTPs, security alerts, or payment/delivery codes via wildcard rules
    private val safetyGuardRegex = Regex(
        """验证码|校验码|动态密码|取件码|登录提醒|异地登录|安全警告|(?i)(verification code|one-time password|security alert|2fa|login code)"""
    )

    private val timeRangeRegex = Regex("""^(\d{1,2}):(\d{2})\s*[-~]\s*(\d{1,2}):(\d{2})$""")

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
        val combined = "$title\n$content"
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
                        if (last != null && (nowMs - last) < windowMs) {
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
        val match = timeRangeRegex.matchEntire(trimmed) ?: return true
        val sh = match.groupValues[1].toIntOrNull() ?: return true
        val sm = match.groupValues[2].toIntOrNull() ?: return true
        val eh = match.groupValues[3].toIntOrNull() ?: return true
        val em = match.groupValues[4].toIntOrNull() ?: return true
        if (sh !in 0..23 || sm !in 0..59 || eh !in 0..23 || em !in 0..59) return true

        val startMin = sh * 60 + sm
        val endMin = eh * 60 + em
        if (startMin == endMin) return true

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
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
            try {
                Regex(p).containsMatchIn(text)
            } catch (_: Throwable) {
                text.contains(p, ignoreCase = true)
            }
        } else {
            text.contains(p, ignoreCase = true)
        }
    }
}
