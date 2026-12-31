package top.uxjl.echo.util

import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.NotificationEntity
import kotlin.random.Random

data class StressEnterprise(
    val name: String,
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val sector: Sector
) {
    enum class Sector {
        BANK_FINANCE,
        LOGISTICS,
        TELECOM_GOV,
        ECOMMERCE_LIFE,
        INTERNET_CLOUD,
        RETAIL_AUTO_MED
    }
}

data class StressTestReport(
    val requestedCount: Int,
    val insertedCount: Int,
    val uniqueCompaniesUsed: Int,
    val totalCompanyPoolSize: Int,
    val generateAndParseMs: Long,
    val dbInsertMs: Long,
    val otpHits: Int,
    val pickupHits: Int,
    val billHits: Int,
    val filteredHits: Int,
    val totalInDb: Int
)

object LocalStressTestGenerator {

    const val STRESS_TEST_SOURCE = "本地压测"

    private const val SMS_PKG = "com.android.mms"
    private const val SMS_APP = "信息"

    val enterprisePool: List<StressEnterprise> by lazy { buildEnterprisePool() }

    fun generateBatch(
        count: Int,
        enabledRules: List<FilterRuleEntity>,
        nowMs: Long = System.currentTimeMillis(),
        seed: Long = nowMs
    ): Pair<List<NotificationEntity>, BatchStats> {
        val safeCount = count.coerceIn(1, 50_000)
        val pool = enterprisePool
        val rng = Random(seed)
        val out = ArrayList<NotificationEntity>(safeCount)
        val usedCompanies = HashSet<String>(minOf(safeCount, pool.size))

        var otpHits = 0
        var pickupHits = 0
        var billHits = 0
        var filteredHits = 0

        val spanMs = 72L * 3600_000L
        for (i in 0 until safeCount) {
            val company = pool[(i + rng.nextInt(pool.size)) % pool.size]
            usedCompanies.add(company.name)

            val ts = nowMs - (i.toLong() * (spanMs / safeCount.coerceAtLeast(1))) - rng.nextInt(0, 900)
            val roll = rng.nextInt(100)
            val (pkg, appName, title, content, category) = buildSample(company, roll, i, rng)

            val otp = OtpExtractor.extract(title, content)
            val pickup = PickupCodeExtractor.extract(title, content)
            val bill = BillExtractor.extract(title, content)
            val eval = RuleEngine.evaluate(
                rules = enabledRules,
                packageName = pkg,
                category = category,
                title = title,
                content = content,
                otpCode = otp,
                nowMs = ts,
                enableSafetyGuard = true
            )

            val wasFiltered = eval.shouldCancelFromShade || eval.shouldDropFromArchive
            if (otp != null) otpHits++
            if (pickup != null) pickupHits++
            if (bill != null) billHits++
            if (wasFiltered) filteredHits++

            out.add(
                NotificationEntity(
                    packageName = pkg,
                    appName = appName,
                    title = title,
                    content = content,
                    otpCode = otp,
                    timestamp = ts,
                    isStarred = eval.shouldAutoStar,
                    isClipboard = false,
                    sourceDevice = STRESS_TEST_SOURCE,
                    category = category.code,
                    imagePath = null,
                    wasFiltered = wasFiltered,
                    matchedRuleName = eval.matchedRuleName,
                    pickupCode = pickup,
                    isPickedUp = false,
                    billAmountCents = bill?.amountCents,
                    billType = bill?.type,
                    isCloneApp = false
                )
            )
        }

        return out to BatchStats(
            uniqueCompaniesUsed = usedCompanies.size,
            otpHits = otpHits,
            pickupHits = pickupHits,
            billHits = billHits,
            filteredHits = filteredHits
        )
    }

    data class BatchStats(
        val uniqueCompaniesUsed: Int,
        val otpHits: Int,
        val pickupHits: Int,
        val billHits: Int,
        val filteredHits: Int
    )

    private data class RawSample(
        val pkg: String,
        val appName: String,
        val title: String,
        val content: String,
        val category: AppCategory
    )

    private fun buildSample(
        company: StressEnterprise,
        roll: Int,
        index: Int,
        rng: Random
    ): RawSample {
        val code6 = (100000 + rng.nextInt(900000)).toString()
        val code4 = (1000 + rng.nextInt(9000)).toString()
        val tail4 = (1000 + rng.nextInt(9000)).toString()
        val yuan = rng.nextInt(5, 3800)
        val cents = rng.nextInt(0, 100).toString().padStart(2, '0')
        val amountStr = "$yuan.$cents"

        // 4% extreme boundary samples (long text, emoji, RTL mix, empty title)
        if (roll >= 96) {
            return when (index % 4) {
                0 -> RawSample(
                    pkg = company.packageName,
                    appName = company.appName,
                    title = "【${company.name}】超长公告压测 #$index",
                    content = "【${company.name}】系统服务升级与安全合规说明：" +
                        "本次更新涵盖账单对账、订单编号 ORD20261224${index}9988、多终端同步及夜间免打扰策略。"
                            .repeat(8) + " 如有疑问请联系客服 95500。",
                    category = company.category
                )
                1 -> RawSample(
                    pkg = company.packageName,
                    appName = company.appName,
                    title = "🎉【${company.name}】活动提醒 🚀✨",
                    content = "🔥限时福利来啦🎁 会员积分即将到期，打开 ${company.name} 核对详情，回复TD退订。",
                    category = company.category
                )
                2 -> RawSample(
                    pkg = SMS_PKG,
                    appName = SMS_APP,
                    title = company.name,
                    content = "【${company.name}】跨区登录确认 \u202Bاختبار إشعار\u202C 验证码 $code6，5分钟内有效。",
                    category = AppCategory.SYSTEM
                )
                else -> RawSample(
                    pkg = company.packageName,
                    appName = company.appName,
                    title = "",
                    content = "【${company.name}】无标题纯正文边界样本 #$index，订单尾号 $tail4 已签收。",
                    category = company.category
                )
            }
        }

        // 18% spam / promotional / loan ads (tests RuleEngine filtering & BillExtractor promo exclusion)
        if (roll in 78..95) {
            val promoTemplates = listOf(
                "【${company.name}】年终大促全场满300减50，最高领888元红包雨，点击立刻抢购，拒收回TD。",
                "【${company.name}】您有一张50元代金券待领取，今晚24点失效，限时折扣低至3折，退订回T。",
                "【${company.name}】恭喜获得最高200000元借款额度，分期免息30天，点击查看预估额度，回R退订。",
                "【${company.name}】会员签到领立减金，抽奖赢新款手机，戳链接立即参与广告推广，退订回复N。"
            )
            val text = promoTemplates[rng.nextInt(promoTemplates.size)]
            val viaSms = rng.nextBoolean()
            return RawSample(
                pkg = if (viaSms) SMS_PKG else company.packageName,
                appName = if (viaSms) SMS_APP else company.appName,
                title = company.name,
                content = text,
                category = company.category
            )
        }

        return when (company.sector) {
            StressEnterprise.Sector.LOGISTICS -> {
                if (roll < 70) {
                    val shelf = "${rng.nextInt(1, 25)}-${rng.nextInt(1, 9)}-${1000 + rng.nextInt(8999)}"
                    val lockerCode = "${('A'..'H').random()}${rng.nextInt(10, 99)}-${1000 + rng.nextInt(8999)}"
                    val templates = listOf(
                        "【${company.name}】您的包裹已到达驿站，凭取件码 $shelf 领取，如有疑问联系 1380013$tail4。",
                        "【${company.name}】快递已存入智能柜，取件码：$lockerCode，请于24小时内取走。",
                        "【${company.name}】快件已放货架，取件码 $code6（运单尾号$tail4），请及时自提。"
                    )
                    val viaSms = rng.nextBoolean()
                    RawSample(
                        pkg = if (viaSms) SMS_PKG else company.packageName,
                        appName = if (viaSms) SMS_APP else company.appName,
                        title = company.name,
                        content = templates[rng.nextInt(templates.size)],
                        category = AppCategory.SHOPPING
                    )
                } else {
                    RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = "${company.name} 物流提醒",
                        content = "您的包裹（单号 SF1608${index}$tail4）正在派送中，快递员预计今日送达。",
                        category = AppCategory.SHOPPING
                    )
                }
            }

            StressEnterprise.Sector.BANK_FINANCE -> {
                if (roll < 55) {
                    val isIncome = rng.nextInt(100) < 30
                    val text = if (isIncome) {
                        "【${company.name}】您尾号${tail4}的储蓄卡收入人民币${amountStr}元，入账成功，当前余额${yuan + 2500}.00元。"
                    } else {
                        "【${company.name}】您尾号${tail4}的信用卡消费支出￥${amountStr}元，交易成功，可用额度充足。"
                    }
                    val viaSms = rng.nextBoolean()
                    RawSample(
                        pkg = if (viaSms) SMS_PKG else company.packageName,
                        appName = if (viaSms) SMS_APP else company.appName,
                        title = company.name,
                        content = text,
                        category = AppCategory.FINANCE
                    )
                } else {
                    RawSample(
                        pkg = SMS_PKG,
                        appName = SMS_APP,
                        title = company.name,
                        content = "【${company.name}】动态验证码 $code6，用于尾号${tail4}账户登录验证，请勿向他人泄露。",
                        category = AppCategory.FINANCE
                    )
                }
            }

            StressEnterprise.Sector.TELECOM_GOV,
            StressEnterprise.Sector.INTERNET_CLOUD -> {
                if (roll < 62) {
                    val templates = listOf(
                        "【${company.name}】您的验证码是$code6，有效期5分钟。如非本人操作请忽略（客服热线400-800-$tail4）。",
                        "【${company.name}】登录校验码：$code4，您正在新设备登录账号，切勿转发他人。",
                        "【${company.name}】安全提醒：动态密码 $code6，订单号20261224$tail4 正在验证身份。"
                    )
                    RawSample(
                        pkg = SMS_PKG,
                        appName = SMS_APP,
                        title = company.name,
                        content = templates[rng.nextInt(templates.size)],
                        category = company.category
                    )
                } else {
                    RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = "${company.name} 服务通知",
                        content = "【${company.name}】您提交的工单 #${10000 + index} 状态已更新，请打开应用查看详情。",
                        category = company.category
                    )
                }
            }

            StressEnterprise.Sector.ECOMMERCE_LIFE -> {
                when {
                    roll < 30 -> RawSample(
                        pkg = SMS_PKG,
                        appName = SMS_APP,
                        title = company.name,
                        content = "【${company.name}】验证码 $code6，用于绑定手机号或确认收货，10分钟内有效。",
                        category = AppCategory.SHOPPING
                    )
                    roll < 60 -> RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = "${company.name} 支付凭证",
                        content = "【${company.name}】付款成功：本次消费人民币${amountStr}元，商户订单尾号$tail4。",
                        category = AppCategory.FINANCE
                    )
                    else -> RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = company.name,
                        content = "【${company.name}】您的预约订单已确认，出示核销码 $code4 即可办理。",
                        category = AppCategory.SHOPPING
                    )
                }
            }

            StressEnterprise.Sector.RETAIL_AUTO_MED -> {
                when {
                    roll < 42 -> RawSample(
                        pkg = SMS_PKG,
                        appName = SMS_APP,
                        title = company.name,
                        content = "【${company.name}】您的登录验证码为 $code6，5分钟内有效，请勿告知他人。",
                        category = company.category
                    )
                    roll < 70 -> RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = "${company.name} 消费提醒",
                        content = "【${company.name}】已支付￥${amountStr}元，本次账单已归档，感谢惠顾。",
                        category = AppCategory.FINANCE
                    )
                    else -> RawSample(
                        pkg = company.packageName,
                        appName = company.appName,
                        title = company.name,
                        content = "【${company.name}】预约提醒：您今日的排队号为 A${100 + (index % 800)}，请留意叫号进度。",
                        category = company.category
                    )
                }
            }
        }
    }

    private fun buildEnterprisePool(): List<StressEnterprise> {
        val list = ArrayList<StressEnterprise>(1050)
        val seen = HashSet<String>(1100)

        fun add(
            name: String,
            pkg: String,
            appName: String,
            category: AppCategory,
            sector: StressEnterprise.Sector
        ) {
            if (seen.add(name)) {
                list.add(StressEnterprise(name, pkg, appName, category, sector))
            }
        }

        // 1. Banks, payment & financial institutions (~160+)
        val majorBanks = listOf(
            "中国工商银行" to "com.icbc",
            "中国建设银行" to "com.chinamworld.main",
            "中国农业银行" to "com.android.bankabc",
            "中国银行" to "com.chinamworld.bocmbci",
            "交通银行" to "com.bankcomm.Bankcomm",
            "中国邮政储蓄银行" to "com.yitong.mbank.psbc",
            "招商银行" to "cmb.pb",
            "掌上生活" to "com.cmbchina.ccd.pluto.cmbActivity",
            "中信银行" to "com.ecitic.bank.mobile",
            "光大银行" to "com.cebbank.mobile.cemb",
            "华夏银行" to "com.hxb.mobile.client",
            "民生银行" to "cn.com.cmbc.newmbank",
            "广发银行" to "com.cgbchina.xpt",
            "平安银行" to "com.pingan.paces.ccms",
            "浦发银行" to "cn.com.spdb.mobilebank.per",
            "兴业银行" to "com.cib.cibmb",
            "浙商银行" to "com.czbank.mobilebank",
            "渤海银行" to "com.cbhb.mobilebank",
            "恒丰银行" to "com.egbank.mobile",
            "微众银行" to "com.webank.wemoney",
            "网商银行" to "com.mybank.android.phone",
            "百信银行" to "com.aibank.app",
            "新网银行" to "com.xwbank.mobile",
            "支付宝" to "com.eg.android.AlipayGphone",
            "微信支付" to "com.tencent.mm",
            "云闪付" to "com.unionpay",
            "京东金融" to "com.jd.jrapp",
            "度小满金融" to "com.duxiaoman.wallet",
            "拉卡拉" to "com.lakala.android",
            "翼支付" to "com.chinatelecom.bestpayclient",
            "数字人民币" to "cn.gov.pbc.dcep",
            "中信证券" to "com.citics.zxzq",
            "华泰证券涨乐财富通" to "com.lphtsccft",
            "国泰君安君弘" to "com.gtja.android.phone.jh",
            "招商证券" to "com.cmschina.stock",
            "东方财富" to "com.eastmoney.android.berlin",
            "同花顺" to "com.hexin.plat.android",
            "雪球" to "com.xueqiu.android",
            "富途牛牛" to "cn.futu.trader",
            "中国平安" to "com.pingan.lifeinsurance",
            "中国人寿" to "com.chinalife.ebusiness",
            "中国太保" to "com.cpic.sxb",
            "中国人保" to "com.picc.app",
            "泰康人寿" to "com.taikang.tailife",
            "众安保险" to "com.zhongan.insurance",
            "蚂蚁保" to "com.eg.android.AlipayGphone",
            "易方达基金" to "com.efunds.efundapp",
            "华夏基金" to "com.chinaamc.fund",
            "广发基金" to "com.gffunds.app",
            "天弘基金" to "com.thfund.app"
        )
        majorBanks.forEach { (name, pkg) ->
            add(name, pkg, name, AppCategory.FINANCE, StressEnterprise.Sector.BANK_FINANCE)
        }

        val cityBankCities = listOf(
            "北京", "上海", "天津", "重庆", "广州", "深圳", "杭州", "宁波", "南京", "苏州",
            "江苏", "青岛", "齐鲁", "日照", "威海", "烟台", "济宁", "临商", "成都", "长沙",
            "武汉", "西安", "郑州", "中原", "徽商", "盛京", "吉林", "哈尔滨", "大连", "河北",
            "唐山", "邯郸", "晋商", "内蒙古", "宁夏", "甘肃", "兰州", "青海", "新疆", "昆仑",
            "贵阳", "贵州", "富滇", "广西北部湾", "桂林", "柳州", "厦门", "海峡", "福建海峡", "江西",
            "九江", "赣州", "上饶", "汉口", "湖北", "东莞", "珠海华润", "广东南粤", "广东华兴", "温州"
        )
        cityBankCities.forEach { city ->
            val bankName = if (city.endsWith("商") || city.endsWith("润") || city.endsWith("粤") || city.endsWith("兴") || city.endsWith("滇") || city.endsWith("峡")) {
                "${city}银行"
            } else {
                "${city}银行"
            }
            add(bankName, SMS_PKG, SMS_APP, AppCategory.FINANCE, StressEnterprise.Sector.BANK_FINANCE)
        }
        val ruralBankRegions = listOf(
            "北京", "上海", "重庆", "广州", "深圳", "青岛", "浙江", "江苏", "广东", "四川",
            "湖南", "湖北", "山东", "河南", "河北", "安徽", "福建", "江西", "陕西", "山西",
            "辽宁", "吉林", "黑龙江", "云南", "贵州", "广西", "海南", "甘肃", "宁夏", "新疆",
            "苏州", "无锡", "常熟", "张家港", "江阴", "昆山", "吴江", "萧山", "余杭", "鄞州",
            "慈溪", "义乌", "温州", "佛山", "顺德", "南海", "东莞", "中山", "珠海", "惠州"
        )
        ruralBankRegions.forEach { r ->
            add("${r}农商银行", SMS_PKG, SMS_APP, AppCategory.FINANCE, StressEnterprise.Sector.BANK_FINANCE)
        }

        // 2. Logistics, couriers & community pickup stations (~160+)
        val couriers = listOf(
            "顺丰速运" to "com.sf.activity",
            "京东物流" to "com.jd.wl.app",
            "菜鸟" to "com.cainiao.wireless",
            "菜鸟驿站" to "com.cainiao.wireless",
            "丰巢" to "com.fcbox.hivebox",
            "中通快递" to "com.zto.app",
            "圆通速递" to "com.yto.app",
            "申通快递" to "com.sto.app",
            "韵达快递" to "com.yunda.app",
            "极兔速递" to "com.jtexpress.app",
            "中国邮政EMS" to "com.ems.app",
            "德邦快递" to "com.deppon.app",
            "跨越速运" to "com.kyexpress.app",
            "安能物流" to "com.ane56.app",
            "百世快运" to "com.bestinc.app",
            "壹米滴答" to "com.yimidida.app",
            "丹鸟物流" to "com.danniao.app",
            "达达快送" to "com.imdada.app",
            "闪送" to "com.ishansong.app",
            "顺丰同城" to "com.sf.intra",
            "UU跑腿" to "com.uupaotui.app",
            "货拉拉" to "com.lalamove.huolala.client",
            "满帮运满满" to "com.ymm.app",
            "兔喜生活" to "com.zto.tuxi",
            "妈妈驿站" to "com.yto.mama",
            "蜜罐驿站" to "com.yunda.miguan",
            "近邻宝" to "com.jinlinbao.app",
            "速递易" to "com.sposter.app",
            "小兵驿站" to "com.xiaobing.station",
            "熊猫快收" to "com.xiongmao.kuaishou",
            "蓝店" to "com.landian.app",
            "格格小区" to "com.gege.box"
        )
        couriers.forEach { (name, pkg) ->
            add(name, pkg, name, AppCategory.SHOPPING, StressEnterprise.Sector.LOGISTICS)
        }
        val stationBrands = listOf("菜鸟驿站", "丰巢快递柜", "兔喜生活", "妈妈驿站", "近邻宝")
        val districts = listOf(
            "中关村西区", "望京西园", "张江高科", "徐家汇南", "科技园北区", "南山海岸城",
            "未来科技城", "滨江星光大道", "市南香港中路", "崂山海尔路", "高新区软件园", "天府三街",
            "光谷步行街", "河西奥体", "珠江新城", "五一广场", "曲江新区", "郑东新区",
            "工业园区湖东", "江北嘴", "前海自贸区", "大学城南门", "金鸡湖畔", "奥体中心东",
            "金融城", "滨海新区"
        )
        for (brand in stationBrands) {
            for (d in districts) {
                add("$brand·$d", SMS_PKG, SMS_APP, AppCategory.SHOPPING, StressEnterprise.Sector.LOGISTICS)
            }
        }

        // 3. Telecoms, utilities & public services (~150+)
        val provinces = listOf(
            "北京", "上海", "天津", "重庆", "广东", "江苏", "浙江", "山东", "河南", "四川",
            "湖北", "湖南", "河北", "福建", "安徽", "辽宁", "陕西", "江西", "广西", "云南",
            "山西", "黑龙江", "吉林", "贵州", "甘肃", "内蒙古", "新疆", "海南", "宁夏", "青海", "西藏"
        )
        for (p in provinces) {
            add("${p}移动", "com.greenpoint.android.mc10086.activity", "中国移动", AppCategory.SYSTEM, StressEnterprise.Sector.TELECOM_GOV)
            add("${p}联通", "com.sinovatech.unicom.ui", "中国联通", AppCategory.SYSTEM, StressEnterprise.Sector.TELECOM_GOV)
            add("${p}电信", "com.ct.client", "中国电信", AppCategory.SYSTEM, StressEnterprise.Sector.TELECOM_GOV)
            add("${p}广电", SMS_PKG, SMS_APP, AppCategory.SYSTEM, StressEnterprise.Sector.TELECOM_GOV)
        }
        val publicServices = listOf(
            "中国移动10086", "中国联通10010", "中国电信10000", "国家电网95598", "南方电网95598",
            "网上国网", "铁路12306", "交管12123", "个人所得税", "国家政务服务平台",
            "国家医保服务平台", "电子社保卡", "全国住房公积金", "移民局12367", "中国领事",
            "掌上12333", "随申办", "粤省事", "浙里办", "爱山东", "苏服办", "天府通办",
            "鄂汇办", "湘易办", "豫事办", "皖事通", "闽政通", "赣服通", "冀时办", "辽事通",
            "北京通", "津心办", "渝快办", "秦务员", "蒙速办", "青松办", "海易办", "北京燃气",
            "上海燃气", "深圳燃气", "青岛能源热电", "青岛水务", "杭州水务", "成都水务", "广州自来水",
            "国家反诈中心", "学信网", "中国人事考试网", "教育部考试院", "中国证券登记结算"
        )
        publicServices.forEach { name ->
            add(name, SMS_PKG, SMS_APP, AppCategory.SYSTEM, StressEnterprise.Sector.TELECOM_GOV)
        }

        // 4. E-commerce, local life, travel & airlines (~120+)
        val commerceAndTravel = listOf(
            "淘宝" to "com.taobao.taobao",
            "天猫" to "com.tmall.wireless",
            "京东" to "com.jingdong.app.mall",
            "拼多多" to "com.xunmeng.pinduoduo",
            "抖音商城" to "com.ss.android.ugc.aweme",
            "快手小店" to "com.smile.gifmaker",
            "唯品会" to "com.achievo.vipshop",
            "得物" to "com.shizhuang.duapp",
            "闲鱼" to "com.taobao.idlefish",
            "转转" to "com.wuba.zhuanzhuan",
            "小红书" to "com.xingin.xhs",
            "什么值得买" to "com.smzdm.client.android",
            "网易严选" to "com.netease.yanxuan",
            "小米有品" to "com.xiaomi.youpin",
            "苏宁易购" to "com.suning.mobile.ebuy",
            "当当" to "com.dangdang.buy2",
            "孔夫子旧书网" to "com.kongfz.app",
            "美团" to "com.sankuai.meituan",
            "美团外卖" to "com.sankuai.meituan.takeoutnew",
            "饿了么" to "me.ele",
            "大众点评" to "com.dianping.v1",
            "盒马" to "com.wudaokou.hippo",
            "叮咚买菜" to "com.yaya.zone",
            "小象超市" to "com.meituan.retail.v.android",
            "朴朴超市" to "com.pupumall.customer",
            "山姆会员商店" to "cn.samsclub.app",
            "永辉生活" to "cn.yonghui.hyd",
            "大润发优鲜" to "com.rt.market.fresh",
            "胖东来" to "com.pdl.app",
            "沃尔玛" to "com.walmart.china",
            "麦德龙" to "com.metro.china",
            "滴滴出行" to "com.sdu.didi.psnger",
            "高德地图" to "com.autonavi.minimap",
            "百度地图" to "com.baidu.BaiduMap",
            "腾讯地图" to "com.tencent.map",
            "花小猪打车" to "com.huaxiaozhu.rider",
            "T3出行" to "com.t3go.passenger",
            "曹操出行" to "cn.caocaokeji.user",
            "享道出行" to "com.saicmobility.passenger",
            "如祺出行" to "com.ruqi.passenger",
            "哈啰" to "com.jingyao.easybike",
            "青桔单车" to "com.didi.bike",
            "美团单车" to "com.sankuai.meituan",
            "神州租车" to "com.szzc",
            "一嗨租车" to "com.ehai",
            "携程旅行" to "ctrip.android.view",
            "去哪儿旅行" to "com.Qunar",
            "飞猪旅行" to "com.taobao.trip",
            "同程旅行" to "com.tongcheng.android",
            "马蜂窝" to "com.mfw.roadbook",
            "途牛旅游" to "com.tuniu.app.ui",
            "航旅纵横" to "com.umetrip.android.msky.app",
            "飞常准" to "com.feeyo.vz.pro.dom",
            "中国国航" to "com.rytong.airchina",
            "东方航空" to "com.rytong.ceair",
            "南方航空" to "com.csair.mbp",
            "海南航空" to "com.hnair.app",
            "厦门航空" to "com.xiamenair.app",
            "四川航空" to "com.sichuanair.app",
            "山东航空" to "com.sda.app",
            "深圳航空" to "com.shenzhenair.app",
            "春秋航空" to "com.springairlines.app",
            "吉祥航空" to "com.juneyaoair.app",
            "首都航空" to "com.jdair.app",
            "天津航空" to "com.tianjinair.app",
            "华住会" to "com.htinns",
            "亚朵" to "com.atour.app",
            "锦江荟" to "com.jinjiang.app",
            "首旅如家" to "com.homeinns.app",
            "东呈会" to "com.dossen.app",
            "开元森泊" to "com.kaiyuan.app",
            "大麦" to "cn.damai",
            "猫眼" to "com.sankuai.movie",
            "淘票票" to "com.taobao.movie.android",
            "纷玩岛" to "com.fenwandao.app",
            "秀动" to "com.showstart.app",
            "摩天轮票务" to "com.tking.app",
            "贝壳找房" to "com.lianjia.beike",
            "链家" to "com.homelink.android",
            "安居客" to "com.anjuke.android.app",
            "自如" to "com.ziroom.ziroomcustomer",
            "58同城" to "com.wuba",
            "BOSS直聘" to "com.hpbr.bosszhipin",
            "智联招聘" to "com.zhaopin.social",
            "前程无忧" to "com.job.android",
            "猎聘" to "com.lietou.mishu",
            "拉勾招聘" to "com.alpha.lagouapk",
            "脉脉" to "com.taou.maimai",
            "懂车帝" to "com.ss.android.auto",
            "汽车之家" to "com.cubic.autohome",
            "易车" to "com.yiche.autoeasy",
            "途虎养车" to "cn.TuHu.android",
            "捷停车" to "com.jslife.jtc",
            "ETCP停车" to "cn.etcp.parking",
            "特来电" to "com.teld.app",
            "星星充电" to "com.wanbang.star",
            "小桔充电" to "com.didi.charge",
            "国家电网e充电" to "com.sgcc.echarge"
        )
        commerceAndTravel.forEach { (name, pkg) ->
            add(name, pkg, name, AppCategory.SHOPPING, StressEnterprise.Sector.ECOMMERCE_LIFE)
        }

        // 5. Internet, cloud, productivity, media & gaming (~120+)
        val techCompanies = listOf(
            "阿里云" to "com.alibaba.aliyun",
            "腾讯云" to "com.tencent.qcloud",
            "华为云" to "com.huawei.cloud",
            "百度智能云" to "com.baidu.bce",
            "火山引擎" to "com.volcengine.app",
            "金山云" to "com.ksyun.app",
            "天翼云" to "com.ctyun.app",
            "移动云" to "com.ecloud.app",
            "联通云" to "com.cucloud.app",
            "七牛云" to "com.qiniu.app",
            "又拍云" to "com.upyun.app",
            "优刻得UCloud" to "com.ucloud.app",
            "青云QingCloud" to "com.qingcloud.app",
            "京东云" to "com.jdcloud.app",
            "网易数帆" to "com.netease.sf",
            "声网Agora" to "io.agora.app",
            "极光推送" to "cn.jiguang.app",
            "个推" to "com.getui.app",
            "神策数据" to "com.sensorsdata.app",
            "钉钉" to "com.alibaba.android.rimet",
            "飞书" to "com.ss.android.lark",
            "企业微信" to "com.tencent.wework",
            "微信" to "com.tencent.mm",
            "QQ" to "com.tencent.mobileqq",
            "TIM" to "com.tencent.tim",
            "腾讯会议" to "com.tencent.wemeet.app",
            "腾讯文档" to "com.tencent.docs",
            "WPS Office" to "cn.wps.moffice_eng",
            "金山文档" to "cn.wps.kdocs",
            "石墨文档" to "chuxin.shimo.shimowendang",
            "语雀" to "com.yuque.mobile.android.app",
            "印象笔记" to "com.yinxiang",
            "有道云笔记" to "com.youdao.note",
            "网易邮箱大师" to "com.netease.mail",
            "QQ邮箱" to "com.tencent.androidqqmail",
            "阿里邮箱" to "com.alibaba.alimeeting",
            "百度网盘" to "com.baidu.netdisk",
            "阿里云盘" to "com.alicloud.databox",
            "夸克网盘" to "com.quark.browser",
            "115生活" to "com.ylmf.androidclient",
            "天翼云盘" to "com.cn21.ecloud",
            "中国移动云盘" to "com.chinamobile.mcloud",
            "迅雷" to "com.xunlei.downloadprovider",
            "坚果云" to "nutstore.android",
            "蓝奏云" to "com.lanzou.app",
            "Gitee码云" to "net.oschina.app",
            "CSDN" to "net.csdn.csdnplus",
            "掘金" to "com.daimajia.gold",
            "思否SegmentFault" to "com.segmentfault.app",
            "博客园" to "com.cnblogs.app",
            "开源中国" to "net.oschina.app",
            "极客时间" to "org.geekbang.geekTime",
            "少数派" to "com.sspai.cuto",
            "IT之家" to "com.ruanmei.ithome",
            "36氪" to "com.kr36.app",
            "虎嗅" to "com.huxiu.app",
            "财新" to "com.caixin.app",
            "第一财经" to "com.yicai.news",
            "界面新闻" to "com.jiemian.news",
            "澎湃新闻" to "com.wondertek.paper",
            "微博" to "com.sina.weibo",
            "知乎" to "com.zhihu.android",
            "豆瓣" to "com.douban.frodo",
            "哔哩哔哩" to "tv.danmaku.bili",
            "爱奇艺" to "com.qiyi.video",
            "腾讯视频" to "com.tencent.qqlive",
            "优酷视频" to "com.youku.phone",
            "芒果TV" to "com.hunantv.imgo.activity",
            "咪咕视频" to "com.cmcc.cmvideo",
            "搜狐视频" to "com.sohu.sohuvideo",
            "西瓜视频" to "com.ss.android.article.video",
            "抖音" to "com.ss.android.ugc.aweme",
            "快手" to "com.smile.gifmaker",
            "虎牙直播" to "com.duowan.kiwi",
            "斗鱼直播" to "air.tv.douyu.android",
            "网易云音乐" to "com.netease.cloudmusic",
            "QQ音乐" to "com.tencent.qqmusic",
            "酷狗音乐" to "com.kugou.android",
            "酷我音乐" to "cn.kuwo.player",
            "汽水音乐" to "com.luna.music",
            "喜马拉雅" to "com.ximalaya.ting.android",
            "小宇宙" to "app.podcast.cosmos",
            "得到" to "com.luojilab.player",
            "微信读书" to "com.tencent.weread",
            "起点读书" to "com.qidian.QDReader",
            "番茄免费小说" to "com.dragon.read",
            "晋江文学城" to "com.jjwxc.reader",
            "米游社" to "com.mihoyo.hyperion",
            "网易大神" to "com.netease.gl",
            "掌上英雄联盟" to "com.tencent.qt.qtl",
            "王者营地" to "com.tencent.gamehelper.smoba",
            "TapTap" to "com.taptap",
            "好游快爆" to "com.xmcy.hykb",
            "WeGame" to "com.tencent.wegame",
            "蒸汽平台" to "com.pwrd.steamchina",
            "完美世界电竞" to "com.pwrd.esports",
            "小黑盒" to "com.max.xiaoheihe",
            "讯飞语记" to "com.iflytek.vflynote",
            "文心一言" to "com.baidu.newapp",
            "通义千问" to "com.aliyun.tongyi",
            "Kimi智能助手" to "com.moonshot.kimichat",
            "豆包" to "com.larus.nova",
            "腾讯元宝" to "com.tencent.hunyuan.app.chat",
            "智谱清言" to "com.zhipuai.qingyan",
            "DeepSeek" to "com.deepseek.chat",
            "秘塔AI搜索" to "com.metaso.app",
            "商汤商量" to "com.sensetime.app",
            "百川智能" to "com.baichuan.app",
            "阶跃星辰" to "com.stepfun.app",
            "MiniMax海螺" to "com.minimax.hailuo"
        )
        techCompanies.forEach { (name, pkg) ->
            val cat = if (name in setOf("微信", "QQ", "TIM", "钉钉", "飞书", "企业微信", "微博", "知乎", "豆瓣")) {
                AppCategory.SOCIAL
            } else {
                AppCategory.TOOLS
            }
            add(name, pkg, name, cat, StressEnterprise.Sector.INTERNET_CLOUD)
        }

        // 6. Consumer retail, hardware, automotive, healthcare, education & enterprise (~360+)
        val retailBrands = listOf(
            "瑞幸咖啡", "库迪咖啡", "星巴克中国", "Manner Coffee", "M Stand", "挪瓦咖啡", "幸运咖",
            "霸王茶姬", "喜茶", "奈雪的茶", "蜜雪冰城", "古茗", "茶百道", "沪上阿姨", "一点点",
            "茶颜悦色", "CoCo都可", "书亦烧仙草", "益禾堂", "爷爷不泡茶", "茉莉奶白", "乐乐茶",
            "麦当劳", "肯德基", "汉堡王", "必胜客", "塔斯汀", "华莱士", "达美乐比萨", "萨莉亚",
            "海底捞", "巴奴毛肚火锅", "呷哺呷哺", "凑凑火锅", "小龙坎", "大龙燚", "朱光玉火锅",
            "西贝莜面村", "太二酸菜鱼", "费大厨辣椒炒肉", "外婆家", "绿茶餐厅", "南京大牌档",
            "老乡鸡", "乡村基", "大米先生", "米村拌饭", "南城香", "袁记云饺", "熊大爷现包饺子",
            "绝味鸭脖", "周黑鸭", "煌上煌", "紫燕百味鸡", "良品铺子", "三只松鼠", "百草味", "来伊份",
            "好利来", "鲍师傅糕点", "泸溪河", "詹记桃酥", "巴黎贝甜", "85度C", "味多美", "元祖食品",
            "名创优品", "泡泡玛特", "KKV", "调色师", "三福时尚", "无印良品中国", "优衣库中国",
            "波司登", "安踏", "李宁", "特步", "361度", "鸿星尔克", "匹克", "回力", "海澜之家",
            "太平鸟", "森马", "巴拉巴拉", "江南布衣", "鄂尔多斯", "雅戈尔", "报喜鸟", "七匹狼",
            "周大福", "周生生", "老凤祥", "六福珠宝", "周大生", "潮宏基", "老庙黄金", "中国黄金",
            "屈臣氏", "丝芙兰中国", "完美日记", "花西子", "珀莱雅", "薇诺娜", "自然堂", "百雀羚",
            "毛戈平", "橘朵", "彩棠", "欧莱雅中国", "雅诗兰黛中国", "兰蔻中国", "海蓝之谜中国",
            "华为商城", "荣耀商城", "小米商城", "OPPO商城", "vivo商城", "一加社区", "realme真我",
            "魅族商城", "努比亚", "红魔游戏手机", "联想官网", "海尔智家", "美的美居", "格力董明珠店",
            "海信爱家", "TCL", "创维", "长虹", "康佳", "老板电器", "方太", "华帝", "九阳", "苏泊尔",
            "小熊电器", "科沃斯", "石头科技", "追觅科技", "云鲸智能", "添可", "大疆创新", "影石Insta360",
            "极米投影", "坚果投影", "当贝", "绿联科技", "安克创新", "品胜", "公牛集团", "小米米家",
            "比亚迪汽车", "蔚来NIO", "理想汽车", "小鹏汽车", "小米汽车", "问界AITO", "极氪ZEEKR",
            "领克汽车", "吉利汽车", "长城汽车", "哈弗智家", "坦克TANK", "魏牌", "欧拉", "长安汽车",
            "深蓝汽车", "阿维塔", "启源汽车", "奇瑞汽车", "星途汽车", "捷途汽车", "iCAR", "广汽埃安",
            "广汽传祺", "昊铂", "岚图汽车", "猛士科技", "智己汽车", "飞凡汽车", "荣威", "名爵MG",
            "上汽大众", "一汽大众", "上汽通用", "广汽丰田", "一汽丰田", "广汽本田", "东风本田",
            "东风日产", "北京现代", "华晨宝马", "北京奔驰", "一汽奥迪", "特斯拉中国", "零跑汽车",
            "哪吒汽车", "极狐汽车", "享界", "智界", "尊界", "雅迪电动车", "爱玛电动车", "九号出行",
            "小牛电动", "台铃电动车", "绿源电动车", "钱江摩托", "春风动力", "隆鑫无极"
        )
        retailBrands.forEach { name ->
            add(name, SMS_PKG, SMS_APP, AppCategory.SHOPPING, StressEnterprise.Sector.RETAIL_AUTO_MED)
        }

        val hospitals = listOf(
            "北京协和医院", "北京大学第一医院", "北京大学第三医院", "北京天坛医院", "北京同仁医院",
            "解放军总医院301", "中日友好医院", "复旦大学附属中山医院", "复旦大学附属华山医院",
            "上海瑞金医院", "上海仁济医院", "上海第九人民医院", "上海儿童医学中心", "中山大学附属第一医院",
            "广东省人民医院", "南方医科大学南方医院", "深圳市人民医院", "香港大学深圳医院",
            "浙江大学医学院附属第一医院", "浙江大学医学院附属第二医院", "邵逸夫医院", "江苏省人民医院",
            "南京鼓楼医院", "苏州大学附属第一医院", "山东大学齐鲁医院", "青岛大学附属医院",
            "青岛市立医院", "四川大学华西医院", "四川省人民医院", "重庆医科大学附属第一医院",
            "华中科技大学同济医院", "武汉协和医院", "武汉大学人民医院", "中南大学湘雅医院",
            "湘雅二医院", "郑州大学第一附属医院", "空军军医大学西京医院", "西安交通大学第一附属医院",
            "中国医科大学附属第一医院", "哈尔滨医科大学附属第一医院", "吉林大学第一医院", "天津医科大学总医院",
            "福建医科大学附属协和医院", "南昌大学第一附属医院", "安徽医科大学第一附属医院", "广西医科大学第一附属医院",
            "昆明医科大学第一附属医院", "贵州省人民医院", "兰州大学第一医院", "新疆医科大学第一附属医院",
            "微医挂号", "好大夫在线", "丁香医生", "京东健康", "阿里健康", "平安健康", "美年大健康", "爱康国宾", "瑞慈体检", "迪安诊断"
        )
        hospitals.forEach { name ->
            add(name, SMS_PKG, SMS_APP, AppCategory.OTHER, StressEnterprise.Sector.RETAIL_AUTO_MED)
        }

        val universitiesAndProperty = listOf(
            "清华大学", "北京大学", "复旦大学", "上海交通大学", "浙江大学", "南京大学", "中国科学技术大学",
            "哈尔滨工业大学", "西安交通大学", "武汉大学", "华中科技大学", "中山大学", "四川大学",
            "同济大学", "南开大学", "天津大学", "山东大学", "中国海洋大学", "厦门大学", "东南大学",
            "中南大学", "吉林大学", "大连理工大学", "北京航空航天大学", "北京理工大学", "中国人民大学",
            "北京师范大学", "华东师范大学", "电子科技大学", "西北工业大学", "重庆大学", "华南理工大学",
            "中国农业大学", "东北大学", "兰州大学", "湖南大学", "中国石油大学", "青岛科技大学", "青岛大学",
            "万科物业", "万物云", "碧桂园服务", "保利物业", "绿城服务", "龙湖智创生活", "华润万象生活",
            "中海物业", "招商积余", "金地智慧服务", "融创服务", "世茂服务", "雅生活服务", "金科服务",
            "越秀服务", "建发物业", "滨江服务", "永升服务", "新城悦服务", "美的物业", "彩生活",
            "新东方", "学而思", "作业帮", "猿辅导", "粉笔公考", "中公教育", "华图教育", "高途课堂",
            "网易有道", "百词斩", "墨墨背单词", "扇贝单词", "多邻国中国", "流利说", "Keep", "乐刻运动",
            "超级猩猩", "古德菲力", "威尔仕健身", "一兆韦德", "万达影城", "CGV影城", "英皇电影城",
            "博纳国际影城", "卢米埃影城", "百丽宫影城", "大地影院", "横店影视", "金逸影城", "幸福蓝海",
            "万达广场", "华润万象城", "大悦城", "龙湖天街", "吾悦广场", "凯德广场", "银泰百货", "SKP",
            "太古里", "恒隆广场", "港汇恒隆", "海信广场", "王府井百货", "天虹商场", "百联集团", "武商集团",
            "新世界百货", "大商集团", "步步高商业", "重百新世纪", "苏果超市", "物美超市", "京客隆",
            "罗森中国", "全家FamilyMart", "7-Eleven中国", "便利蜂", "美宜佳", "红旗连锁", "天福便利店",
            "顺丰丰泰", "中石化易捷", "中石油昆仑好客", "壳牌中国", "道达尔能源", "团油", "能链智电",
            "顺网科技", "网宿科技", "用友网络", "金蝶软件", "浪潮信息", "中科曙光", "紫光股份", "新华三",
            "深信服", "奇安信", "启明星辰", "绿盟科技", "安恒信息", "天融信", "山石网科", "科大讯飞",
            "海康威视", "大华股份", "宇视科技", "萤石云", "迈瑞医疗", "联影医疗", "鱼跃医疗", "药明康德",
            "恒瑞医药", "云南白药", "片仔癀", "同仁堂", "东阿阿胶", "益丰大药房", "老百姓大药房", "大参林",
            "一心堂", "国大药房", "海王星辰", "漱玉平民", "高济医疗", "叮当快药", "美团买药", "1药网"
        )
        universitiesAndProperty.forEach { name ->
            add(name, SMS_PKG, SMS_APP, AppCategory.OTHER, StressEnterprise.Sector.RETAIL_AUTO_MED)
        }

        return list
    }
}
