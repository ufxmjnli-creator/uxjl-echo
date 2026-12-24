package top.uxjl.echo.util

data class ExtractedBill(
    val amountCents: Long,
    val type: String // "EXPENSE" or "INCOME"
)

object BillExtractor {
    private val promoExcludeRegex = Regex(
        """满\d+减|优惠券|代金券|红包雨|最高领|立减金|免费领|签到领|抵扣|抽奖|借款额度|授信额度|最高额度|预估额度|贷款额度|提额|免息分期|分期免息|申请借款|最高可借"""
    )

    private val incomeHintRegex = Regex(
        """收款|入账|转入|到账|收到转账|微信支付收款|支付宝到账|退款成功|已退款|工资|收入"""
    )

    private val expenseHintRegex = Regex(
        """支出|消费|付款|扣款|支付成功|已支付|转出|刷卡|账单扣费|交易成功|代扣|微信支付凭证|付款成功"""
    )

    private val amountRegex = Regex(
        """(?:￥|¥|RMB|人民币|金额[：:\s]*|支出[：:\s]*|消费[：:\s]*|付款[：:\s]*|扣款[：:\s]*|收款[：:\s]*|到账[：:\s]*|入账[：:\s]*|转入[：:\s]*|转出[：:\s]*)\s*(\d{1,7}(?:,\d{3})*(?:\.\d{1,2})?)\s*元?|(\d{1,7}(?:,\d{3})*\.\d{2})\s*元"""
    )

    fun extract(title: String, content: String): ExtractedBill? {
        val combined = "$title $content"
        if (promoExcludeRegex.containsMatchIn(combined)) return null

        val isIncome = incomeHintRegex.containsMatchIn(combined)
        val isExpense = expenseHintRegex.containsMatchIn(combined)
        if (!isIncome && !isExpense) return null

        val match = amountRegex.find(combined) ?: return null
        val rawNum = (match.groupValues[1].ifEmpty { match.groupValues[2] }).replace(",", "")
        val value = rawNum.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 10_000_000.0) return null

        val cents = Math.round(value * 100.0)
        if (cents <= 0L) return null

        // If both appear (e.g. "收款到账"), income takes precedence when explicit income keyword exists and not "扣款/支出"
        val type = if (isIncome && !combined.contains("支出") && !combined.contains("扣款") && !combined.contains("消费")) {
            "INCOME"
        } else {
            "EXPENSE"
        }
        return ExtractedBill(amountCents = cents, type = type)
    }

    fun formatYuan(cents: Long): String {
        val yuan = cents / 100
        val rem = kotlin.math.abs(cents % 100)
        return String.format("%d.%02d", yuan, rem)
    }
}
