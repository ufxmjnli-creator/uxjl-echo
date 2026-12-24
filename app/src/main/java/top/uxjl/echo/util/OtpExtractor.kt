package top.uxjl.echo.util

object OtpExtractor {
    private val explicitOtpKeywords = listOf(
        "验证码", "校验码", "动态密码", "动态码", "一次性密码", "登录码", "安全码", "确认码", "短信口令", "安全口令",
        "verification", "verify", "otp", "passcode", "security code", "auth code", "one-time password", "2fa", "login code"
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
        """(?:尾号|卡号|单号|订单号|流水号|热线|客服|电话|咨询|致电|400-|800-|95\d{3}|10\d{3})\s*[:：\-]?\s*\d{3,16}"""
    )

    private val codeRegex = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        val lower = combined.lowercase()
        val hasExplicitOtp = explicitOtpKeywords.any { lower.contains(it) }
        if (!hasExplicitOtp) return null

        // If this is a pickup-code notification without explicit verification/login context, do not misclassify as OTP
        if (PickupCodeExtractor.extract(title, content) != null && !lower.contains("验证") && !lower.contains("校验") && !lower.contains("动态密码") && !lower.contains("otp")) {
            return null
        }

        nearAfterKeywordRegex.find(combined)?.groupValues?.getOrNull(1)?.let { return it }
        nearBeforeKeywordRegex.find(combined)?.groupValues?.getOrNull(1)?.let { return it }

        val cleaned = noiseNumberRegex.replace(combined, " ")
        return codeRegex.findAll(cleaned)
            .map { it.groupValues[1] }
            .firstOrNull { candidate ->
                !(candidate.length == 4 && (candidate.startsWith("202") || candidate.startsWith("201")))
            }
    }
}
