package top.uxjl.echo.util

object OtpExtractor {
    private val contextKeywords = listOf(
        "验证码", "校验码", "动态码", "确认码", "安全码", "取件码", "登录码",
        "verification", "verify", "otp", "passcode", "security code", "auth code", "code"
    )

    private val codeRegex = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        val lower = combined.lowercase()
        if (contextKeywords.none { lower.contains(it) }) return null
        return codeRegex.find(combined)?.groupValues?.getOrNull(1)
    }
}
