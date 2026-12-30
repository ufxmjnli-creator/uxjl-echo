package top.uxjl.echo.util

import java.math.BigDecimal
import java.math.RoundingMode

data class ExtractedBill(
    val amountCents: Long,
    val type: String // "EXPENSE" or "INCOME"
)

object BillExtractor {
    private val hardPromoExcludeRegex = Regex(
        """红包雨|最高领|免费领|签到领|抽奖|借款额度|授信额度|最高额度|预估额度|贷款额度|提额|免息分期|分期免息|申请借款|最高可借"""
    )

    private val softPromoExcludeRegex = Regex(
        """满\d+减|优惠券|代金券|立减金|抵扣"""
    )

    private val completedTxRegex = Regex(
        """付款成功|支付成功|已支付|收款成功|微信支付收款|支付宝到账|已到账|已入账|退款成功|已退款|退款已到账|转账支出|扣款成功|交易成功|账单扣费|实付"""
    )

    private val refundHintRegex = Regex("""退款成功|已退款|退款已到账|退款到账|消费退款""")

    private val incomeHintRegex = Regex(
        """收款|入账|转入|到账|收到转账|微信支付收款|支付宝到账|退款成功|已退款|退款已到账|消费退款|工资|收入"""
    )

    private val expenseHintRegex = Regex(
        """支出|消费|付款|扣款|支付成功|已支付|转出|刷卡|账单扣费|交易成功|代扣|微信支付凭证|付款成功|实付"""
    )

    // Priority 1: Explicit net paid/received/refunded amount (beats coupon/discount amounts earlier in the message)
    private val netAmountRegex = Regex(
        """(?:实付|实收|实扣|应付|实际支付|退款金额|付款金额)[：:\s]*(?:￥|¥|RMB|人民币)?\s*(?<!-)(\d{1,7}(?:,\d{3})*(?:\.\d{1,4})?)\s*(万元|万|元|块)?"""
    )

    // Priority 2: General currency-anchored amount (rejects negative sign and unitless numbers like 积分/次/年)
    private val amountRegex = Regex(
        """(?:￥|¥|RMB|人民币)\s*(?<!-)(\d{1,7}(?:,\d{3})*(?:\.\d{1,4})?)\s*(万元|万|元)?""" +
            """|(?:金额|支出|消费|付款|付款成功|扣款|收款|到账|入账|转入|转出|转账支出|退款已到账|退款成功)[为：:\s]*(?<!-)(\d{1,7}(?:,\d{3})*(?:\.\d{1,4})?)\s*(万元|万|元|块)""" +
            """|(?<![\d-])(\d{1,7}(?:,\d{3})*(?:\.\d{1,2})?)\s*(万元|元)"""
    )

    fun extract(title: String, content: String): ExtractedBill? {
        val combined = "$title $content"
        if (hardPromoExcludeRegex.containsMatchIn(combined)) return null
        if (softPromoExcludeRegex.containsMatchIn(combined) && !completedTxRegex.containsMatchIn(combined)) {
            return null
        }

        val isIncome = incomeHintRegex.containsMatchIn(combined)
        val isExpense = expenseHintRegex.containsMatchIn(combined)
        if (!isIncome && !isExpense) return null

        val netMatch = netAmountRegex.find(combined)
        val (rawNum, unit) = if (netMatch != null) {
            netMatch.groupValues[1] to netMatch.groupValues[2]
        } else {
            val match = amountRegex.find(combined) ?: return null
            when {
                match.groupValues[1].isNotEmpty() -> match.groupValues[1] to match.groupValues[2]
                match.groupValues[3].isNotEmpty() -> match.groupValues[3] to match.groupValues[4]
                else -> match.groupValues[5] to match.groupValues[6]
            }
        }
        val cleanNum = rawNum.replace(",", "")
        val decimal = cleanNum.toBigDecimalOrNull() ?: return null
        val multiplier = if (unit.contains("万")) BigDecimal(1_000_000) else BigDecimal(100)
        val cents = try {
            decimal.multiply(multiplier).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Throwable) {
            return null
        }
        if (cents <= 0L || cents > 1_000_000_000L) return null

        val isRefund = refundHintRegex.containsMatchIn(combined)
        val type = if (isRefund || (isIncome && !combined.contains("支出") && !combined.contains("扣款") && !combined.contains("消费"))) {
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
