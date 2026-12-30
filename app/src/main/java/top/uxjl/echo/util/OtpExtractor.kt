package top.uxjl.echo.util

object OtpExtractor {
    private val explicitOtpKeywordRegex = Regex(
        """验证码|校验码|动态密码|动态码|动态口令|一次性密码|登录码|安全码|确认码|短信口令|安全口令|驗證碼|校驗碼|動態密碼|動態碼|一次性密碼|認證碼|確認碼|登入碼|安全碼|\b(?:verification(?:\s+code)?|verify|otp|passcode|security\s+code|auth\s+code|one-time\s+password|2fa|login\s+code)\b""",
        RegexOption.IGNORE_CASE
    )

    private val nearAfterKeywordRegex = Regex(
        """(?:验证码|校验码|动态密码|动态码|动态口令|一次性密码|登录码|安全码|确认码|短信口令|安全口令|驗證碼|校驗碼|動態密碼|動態碼|一次性密碼|認證碼|確認碼|登入碼|安全碼|\bverification\s*code\b|\bsecurity\s*code\b|\bauth\s*code\b|\blogin\s*code\b|\bpasscode\b|\botp\b|(?<!post|zip |bar|area |error |promo |coupon |invite |status |http )\bcode\b)[^0-9\r\n]{0,12}(?<!\d)(\d{4,8})(?!\d)""",
        RegexOption.IGNORE_CASE
    )

    private val nearBeforeKeywordRegex = Regex(
        """(?<!\d)(\d{4,8})(?!\d)[^0-9\r\n]{0,12}(?:为您的验证码|是您的验证码|为验证码|為您的驗證碼|是您的驗證碼|is your verification code|is your otp|is your code)""",
        RegexOption.IGNORE_CASE
    )

    // Stage 1: Unambiguous non-OTP tokens (long order/waybill IDs up to 32 digits, phones, landlines, currency, dates, known carrier hotlines)
    private val unambiguousNoiseRegex = Regex(
        """(?:(?:尾号|卡号|单号|订单号|订单编号|参考号|流水号|热线|客服|电话|咨询|致电|拨打|详询|联系|来源|由|\border\s*#?|\bref\s*#?)\s*(?:为|是)?\s*[:：\-]?\s*\d{3,32}(?:-\d{3,8})*|\bcard\s+ending\s+in\s+\d{4}\b|(?<!\d)1[3-9]\d[- ]?\d{4}[- ]?\d{4}(?!\d)|(?<!\d)(?:\+?1[- ]?)?\(\d{3}\)[- ]?\d{3}[- ]?\d{4}(?!\d)|(?<!\d)(?:1-)?(?:400|800)(?:[- ]\d{3,4}){1,2}(?!\d)|(?<!\d)0\d{2,3}-\d{4,8}(?:-\d{4})?(?!\d)|(?<!\d)(?:10000|10010|10086|955\d{2})(?!\d)|(?:￥|¥|\$|RMB|CNY|USD|EUR|GBP|HKD)\s*\d+(?:,\d{3})*(?:\.\d{1,2})?|(?<!\d)\d+(?:\.\d{1,2})?\s*元|(?<!\d)\d+\.\d{2}(?!\d))""",
        RegexOption.IGNORE_CASE
    )

    private val yearDateRegex = Regex("""(?<!\d)(?:201\d|202\d|203\d)(?:(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\d|3[01])|\s*(?:年\d{1,2}月\d{1,2}日?|年|[-/.]\d{1,2}(?:[-/.]\d{1,2})?))(?!\d)""")

    // Stage 2 (fallback only): bare hotline/shortcode numbers & standalone years
    private val fallbackNoiseRegex = Regex("""(?<!\d)(?:95\d{3}|10\d{3,6}|201\d|202\d|203\d)(?!\d)""")

    private val codeRegex = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        if (!explicitOtpKeywordRegex.containsMatchIn(combined)) return null

        val pickupCode = PickupCodeExtractor.extract(title, content)
        val stage1 = yearDateRegex.replace(unambiguousNoiseRegex.replace(combined, " "), " ")

        nearAfterKeywordRegex.find(stage1)?.groupValues?.getOrNull(1)?.let { candidate ->
            if (pickupCode == null || !candidate.equals(pickupCode, ignoreCase = true)) {
                return candidate
            }
        }
        nearBeforeKeywordRegex.find(stage1)?.groupValues?.getOrNull(1)?.let { candidate ->
            if (pickupCode == null || !candidate.equals(pickupCode, ignoreCase = true)) {
                return candidate
            }
        }

        val stage2 = fallbackNoiseRegex.replace(stage1, " ")
        return codeRegex.findAll(stage2)
            .map { it.groupValues[1] }
            .firstOrNull { candidate ->
                pickupCode == null || !candidate.equals(pickupCode, ignoreCase = true)
            }
    }
}
