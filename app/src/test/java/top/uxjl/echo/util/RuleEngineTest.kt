package top.uxjl.echo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction
import java.util.Calendar

class RuleEngineTest {

    private fun timeOfDayMs(hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun wildcardDismissDoesNotSwallowOtpOrSecurityAlert() {
        val rule = FilterRuleEntity(
            name = "屏蔽营销",
            packageFilter = "*",
            pattern = ".*",
            isRegex = true,
            action = RuleAction.DISMISS_ARCHIVE
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.bank",
            category = AppCategory.FINANCE,
            title = "银行安全提醒",
            content = "您的登录验证码为 482910，5 分钟内有效",
            otpCode = "482910",
            nowMs = timeOfDayMs(14, 0)
        )
        assertFalse(result.shouldCancelFromShade)
        assertFalse(result.shouldDropFromArchive)
    }

    @Test
    fun wildcardDismissProtectsPickupCodeKeywordWithoutOtp() {
        val rule = FilterRuleEntity(
            name = "屏蔽推广",
            packageFilter = "CAT:SHOPPING",
            pattern = "",
            action = RuleAction.DISMISS_DROP
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.express",
            category = AppCategory.SHOPPING,
            title = "菜鸟驿站",
            content = "您的包裹取件码 12-3-4508 已到站",
            otpCode = null,
            nowMs = timeOfDayMs(18, 30)
        )
        assertFalse(result.shouldCancelFromShade)
        assertFalse(result.shouldDropFromArchive)
    }

    @Test
    fun exactPackageRuleCanOverrideSafetyGuard() {
        val rule = FilterRuleEntity(
            name = "指定应用静默",
            packageFilter = "com.example.noisy",
            pattern = "验证码",
            isRegex = false,
            action = RuleAction.DISMISS_ARCHIVE
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.noisy",
            category = AppCategory.OTHER,
            title = "登录验证码",
            content = "验证码 123456",
            otpCode = "123456",
            nowMs = timeOfDayMs(10, 0)
        )
        assertTrue(result.shouldCancelFromShade)
        assertFalse(result.shouldDropFromArchive)
        assertEquals("指定应用静默", result.matchedRuleName)
    }

    @Test
    fun starAndPriorityAlertAccumulateBeforeDismiss() {
        val starRule = FilterRuleEntity(
            name = "账单标星",
            packageFilter = "CAT:FINANCE",
            pattern = "消费",
            isRegex = false,
            action = RuleAction.STAR
        )
        val alertRule = FilterRuleEntity(
            name = "大额告警",
            packageFilter = "*",
            pattern = "消费",
            isRegex = false,
            action = RuleAction.PRIORITY_ALERT
        )
        val result = RuleEngine.evaluate(
            rules = listOf(starRule, alertRule),
            packageName = "com.example.bank",
            category = AppCategory.FINANCE,
            title = "动账提醒",
            content = "您尾号 1234 的卡片消费 520.00 元",
            otpCode = null,
            nowMs = timeOfDayMs(12, 15)
        )
        assertTrue(result.shouldAutoStar)
        assertTrue(result.shouldPriorityAlert)
        assertFalse(result.shouldCancelFromShade)
        assertEquals("大额告警", result.matchedRuleName)
    }

    @Test
    fun disabledRuleIsSkipped() {
        val rule = FilterRuleEntity(
            name = "停用规则",
            enabled = false,
            packageFilter = "*",
            pattern = "优惠券",
            isRegex = false,
            action = RuleAction.DISMISS_DROP
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.shop",
            category = AppCategory.SHOPPING,
            title = "双旦大促",
            content = "领 100 元优惠券",
            otpCode = null,
            nowMs = timeOfDayMs(9, 0)
        )
        assertFalse(result.shouldCancelFromShade)
        assertNull(result.matchedRuleName)
    }

    @Test
    fun invalidRegexFallsBackToSubstringMatch() {
        val rule = FilterRuleEntity(
            name = "坏正则容错",
            packageFilter = "*",
            pattern = "[unclosed",
            isRegex = true,
            action = RuleAction.DISMISS_ARCHIVE
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.app",
            category = AppCategory.OTHER,
            title = "测试",
            content = "包含 [unclosed 字样",
            otpCode = null,
            nowMs = timeOfDayMs(11, 0)
        )
        assertTrue(result.shouldCancelFromShade)
    }

    @Test
    fun matchesDaytimeAndOvernightTimeRanges() {
        assertTrue(RuleEngine.matchesTimeRange("09:00-18:00", timeOfDayMs(9, 0)))
        assertTrue(RuleEngine.matchesTimeRange("09:00-18:00", timeOfDayMs(17, 59)))
        assertFalse(RuleEngine.matchesTimeRange("09:00-18:00", timeOfDayMs(18, 0)))
        assertFalse(RuleEngine.matchesTimeRange("09:00-18:00", timeOfDayMs(8, 59)))

        // Overnight window 22:00-08:00
        assertTrue(RuleEngine.matchesTimeRange("22:00-08:00", timeOfDayMs(23, 30)))
        assertTrue(RuleEngine.matchesTimeRange("22:00-08:00", timeOfDayMs(7, 59)))
        assertFalse(RuleEngine.matchesTimeRange("22:00-08:00", timeOfDayMs(8, 0)))
        assertFalse(RuleEngine.matchesTimeRange("22:00-08:00", timeOfDayMs(14, 0)))

        // Blank or equal start/end means always active
        assertTrue(RuleEngine.matchesTimeRange("", timeOfDayMs(3, 0)))
        assertTrue(RuleEngine.matchesTimeRange("08:00-08:00", timeOfDayMs(12, 0)))
    }

    @Test
    fun cooldownSuppressesRepeatWithinWindowAndAllowsAfter() {
        val rule = FilterRuleEntity(
            name = "群聊冷却",
            packageFilter = "com.example.chat",
            pattern = "",
            action = RuleAction.COOLDOWN,
            cooldownSec = 60
        )
        val t0 = timeOfDayMs(20, 0)
        val first = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.chat",
            category = AppCategory.SOCIAL,
            title = "测试群聊_cooldown_unique",
            content = "消息 1",
            otpCode = null,
            nowMs = t0
        )
        val second = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.chat",
            category = AppCategory.SOCIAL,
            title = "测试群聊_cooldown_unique",
            content = "消息 2",
            otpCode = null,
            nowMs = t0 + 30_000L
        )
        val third = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.chat",
            category = AppCategory.SOCIAL,
            title = "测试群聊_cooldown_unique",
            content = "消息 3",
            otpCode = null,
            nowMs = t0 + 61_000L
        )
        assertFalse(first.shouldCancelFromShade)
        assertTrue(second.shouldCancelFromShade)
        assertFalse(third.shouldCancelFromShade)
    }

    @Test
    fun privacyMaskCancelsShadeWithoutDroppingArchive() {
        val rule = FilterRuleEntity(
            name = "隐私脱敏",
            packageFilter = "com.example.a, com.example.b",
            pattern = "",
            action = RuleAction.PRIVACY_MASK
        )
        val result = RuleEngine.evaluate(
            rules = listOf(rule),
            packageName = "com.example.b",
            category = AppCategory.SOCIAL,
            title = "私信",
            content = "敏感正文",
            otpCode = null,
            nowMs = timeOfDayMs(15, 0)
        )
        assertTrue(result.shouldPrivacyMask)
        assertTrue(result.shouldCancelFromShade)
        assertFalse(result.shouldDropFromArchive)
    }

    @Test
    fun presetPromoRuleCatchesLoanQuotaAndReplyRUnsubscribe() {
        val result = RuleEngine.evaluate(
            rules = PresetRules.defaults(),
            packageName = "com.android.mms",
            category = AppCategory.OTHER,
            title = "江苏移动",
            content = "【江苏移动】恭喜获得最高200000元借款额度，分期免息30天，点击查看预估额度，回R退订。",
            otpCode = null,
            nowMs = timeOfDayMs(22, 56)
        )
        assertTrue(result.shouldCancelFromShade)
        assertFalse(result.shouldDropFromArchive)
        assertEquals("屏蔽营销与促销", result.matchedRuleName)

        val luckin = RuleEngine.evaluate(
            rules = PresetRules.defaults(),
            packageName = "com.android.mms",
            category = AppCategory.OTHER,
            title = "🎉【瑞幸咖啡】",
            content = "🔥限时福利来啦🎁会员积分即将到期，打开 瑞幸咖啡 核对详情，回复TD退订。",
            otpCode = null,
            nowMs = timeOfDayMs(20, 58)
        )
        assertTrue(luckin.shouldCancelFromShade)
        assertEquals("屏蔽营销与促销", luckin.matchedRuleName)
    }
}
