package top.uxjl.echo.util

object OtpExtractor {
    private val explicitOtpKeywords = listOf(
        "验证码", "校验码", "动态密码", "动态码", "一次性密码", "登录码", "安全码", "确认码", "短信口令", "安全口令",
        "verification", "verify", "otp", "passcode", "security code", "auth code", "one-time password", "2fa", "login code"
    )

    private val strongOtpOverrideKeywords = listOf(
        "验证", "校验", "动态密码", "动态码", "一次性密码", "登录码", "安全码", "确认码",
        "verification", "verify", "otp", "passcode", "security code", "auth code", "2fa", "login code"
    )

    private val nearAfterKeywordRegex = Regex(
        """(?:验证码|校验码|动态密码|动态码|一次性密码|登录码|安全码|确认码|短信口令|安全口令|verification\s*code|security\s*code|auth\s*code|login\s*code|passcode|otp|code)[^0-9\n]{0,12}(?<!\d)(\d{4,8})(?!\d)""",
        RegexOption.IGNORE_CASE
    )

    private val nearBeforeKeywordRegex = Regex(
        """(?<!\d)(\d{4,8})(?!\d)[^0-9\n]{0,12}(?:为您的验证码|是您的验证码|为验证码|is your verification code|is your otp|is your code)""",
        RegexOption.IGNORE_CASE
    )

    private val noiseNumberRegex = Regex(
        """(?:(?:尾号|卡号|单号|订单号|流水号|热线|客服|电话|咨询|致电|详询|联系|来源|order\s*#?)\s*[:：\-]?\s*\d{3,16}(?:-\d{3,8})*|(?<!\d)1[3-9]\d-?\d{4}-?\d{4}(?!\d)|(?<!\d)(?:400|800)-?\d{3,8}(?!\d)|(?<!\d)(?:95\d{3}|10\d{3,6})(?!\d)|(?<!\d)\d+(?:\.\d{1,2})?\s*元)""",
        RegexOption.IGNORE_CASE
    )

    private val yearDateRegex = Regex("""(?<!\d)(?:201\d|202\d)\s*(?:年\d{1,2}月\d{1,2}日?|年|[-/.]\d{1,2}(?:[-/.]\d{1,2})?)""")

    private val codeRegex = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        val lower = combined.lowercase()
        val hasExplicitOtp = explicitOtpKeywords.any { lower.contains(it) }
        if (!hasExplicitOtp) return null

        // If this is a pickup-code notification without explicit verification/login context, do not misclassify as OTP
        if (PickupCodeExtractor.extract(title, content) != null &&
            strongOtpOverrideKeywords.none { lower.contains(it) }
        ) {
            return null
        }

        val withoutNoise = noiseNumberRegex.replace(combined, " ")
        val cleaned = yearDateRegex.replace(withoutNoise, " ")

        nearAfterKeywordRegex.find(cleaned)?.groupValues?.getOrNull(1)?.let { return it }
        nearBeforeKeywordRegex.find(cleaned)?.groupValues?.getOrNull(1)?.let { return it }

        return codeRegex.findAll(cleaned)
            .map { it.groupValues[1] }
            .firstOrNull()
    }
}
