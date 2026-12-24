package top.uxjl.echo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtractorsTest {

    // --- OtpExtractor ---
    @Test
    fun otpExtractsChineseAndEnglishCodes() {
        assertEquals("482910", OtpExtractor.extract("安全中心", "您的验证码是 482910，请勿泄露"))
        assertEquals("7319", OtpExtractor.extract("Security", "Your verification code: 7319"))
        assertEquals("90817263", OtpExtractor.extract("Auth", "One-time OTP 90817263 expires in 5 min"))
    }

    @Test
    fun otpReturnsNullWithoutContextKeyword() {
        assertNull(OtpExtractor.extract("系统通知", "本次版本更新包大小 123456 字节"))
    }

    @Test
    fun otpHandlesDynamicPasswordAndIgnoresPickupCodesAndCardTails() {
        assertEquals("441597", OtpExtractor.extract("重庆移动", "【重庆移动】安全提醒：动态密码 441597，订单号202612242090 正在验证身份。"))
        assertEquals("890346", OtpExtractor.extract("联想官网", "您尾号4811账户的登录验证码为 890346，5分钟内有效"))
        assertNull(OtpExtractor.extract("近邻宝·高新区软件园", "【近邻宝·高新区软件园】快递已存入智能柜，取件码：E33-5983，请于24小时内取件。"))
    }

    // --- PickupCodeExtractor ---
    @Test
    fun pickupExtractsShelfAndLockerCodes() {
        assertEquals("12-3-4508", PickupCodeExtractor.extract("菜鸟驿站", "您的包裹已到站，取件码：12-3-4508"))
        assertEquals("A1-2-304", PickupCodeExtractor.extract("兔喜生活", "凭码 a1-2-304 领取快件"))
        assertEquals("847291", PickupCodeExtractor.extract("丰巢", "取件码 847291，请及时取出"))
        assertEquals("18-2-3045", PickupCodeExtractor.extract("菜鸟驿站", "包裹已到 18-2-3045 请尽快取走"))
    }

    @Test
    fun pickupIgnoresDatesAndUnrelatedText() {
        assertNull(PickupCodeExtractor.extract("菜鸟驿站", "快件已到 2026-12-23 请查收"))
        assertNull(PickupCodeExtractor.extract("天气提醒", "今天气温 12-18 度"))
    }

    // --- BillExtractor ---
    @Test
    fun billExtractsIncomeAndExpense() {
        val expense = BillExtractor.extract("微信支付", "付款成功，支出 ¥38.50")
        assertEquals(ExtractedBill(amountCents = 3850L, type = "EXPENSE"), expense)

        val income = BillExtractor.extract("支付宝", "收款到账 1,200.00 元")
        assertEquals(ExtractedBill(amountCents = 120000L, type = "INCOME"), income)

        val refund = BillExtractor.extract("淘宝", "已退款 RMB 99.9")
        assertEquals(ExtractedBill(amountCents = 9990L, type = "INCOME"), refund)
    }

    @Test
    fun billExcludesPromotionsAndZeroAmounts() {
        assertNull(BillExtractor.extract("京东", "满100减20 优惠券已到账"))
        assertNull(BillExtractor.extract("银行", "最高领 50 元立减金"))
        assertNull(BillExtractor.extract("支付", "消费 ¥0.00"))
        assertNull(BillExtractor.extract("哈尔滨工业大学", "【哈尔滨工业大学】恭喜获得最高200000元借款额度，分期免息30天，点击查看预估额度，回R退订。"))
    }

    @Test
    fun billExtractsCreditCardExpenseWithAvailableCreditText() {
        val card = BillExtractor.extract("福建海峡银行", "【福建海峡银行】您尾号4811的信用卡消费支出￥496.76元，交易成功，可用额度充足。")
        assertEquals(ExtractedBill(amountCents = 49676L, type = "EXPENSE"), card)
    }

    @Test
    fun formatYuanFormatsCentsCorrectly() {
        assertEquals("0.00", BillExtractor.formatYuan(0L))
        assertEquals("12.05", BillExtractor.formatYuan(1205L))
        assertEquals("1200.50", BillExtractor.formatYuan(120050L))
    }
}
