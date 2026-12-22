package top.uxjl.echo.util

import org.json.JSONArray
import org.json.JSONObject
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.RuleAction

object PresetRules {

    fun defaults(): List<FilterRuleEntity> = listOf(
        FilterRuleEntity(
            name = "屏蔽营销与推广通知",
            enabled = true,
            packageFilter = "*",
            pattern = """回T退订|退订回[TN]|拒收请回复|限时抢购|限时秒杀|满\d+减\d+|优惠券|代金券|红包雨|立即领取|点击领取|专属福利|会员专享|年中大促|双11|双12|618狂欢|砍一刀|好友助力|抽奖赢|免费领|签到领""",
            isRegex = true,
            action = RuleAction.DISMISS_ARCHIVE,
            cooldownSec = 0,
            isPreset = true
        ),
        FilterRuleEntity(
            name = "屏蔽国际应用促销通知",
            enabled = true,
            packageFilter = "*",
            pattern = """(?i)(flash sale|limited[- ]time offer|\d+%\s*off|promo code|special offer|deal of the day|claim your reward|don't miss out|期間限定|セール開催|クーポン配布|キャンペーン実施)""",
            isRegex = true,
            action = RuleAction.DISMISS_ARCHIVE,
            cooldownSec = 0,
            isPreset = true
        ),
        FilterRuleEntity(
            name = "自动标星取件与账单",
            enabled = true,
            packageFilter = "*",
            pattern = """取件码|凭码取件|菜鸟驿站|丰巢|快递柜|已签收|已到账|收款到账|微信支付收款|支付宝到账|交易提醒|(?i)(out for delivery|package delivered|payment received)""",
            isRegex = true,
            action = RuleAction.STAR,
            cooldownSec = 0,
            isPreset = true
        ),
        FilterRuleEntity(
            name = "合并社交群聊连续提醒",
            enabled = false,
            packageFilter = "CAT:SOCIAL",
            pattern = "",
            isRegex = false,
            action = RuleAction.COOLDOWN,
            cooldownSec = 90,
            isPreset = true
        ),
        FilterRuleEntity(
            name = "屏蔽应用更新与清理提醒",
            enabled = false,
            packageFilter = "*",
            pattern = """发现新版本|应用更新|版本升级|立即更新|垃圾清理|一键优化|内存不足|加速清理""",
            isRegex = true,
            action = RuleAction.DISMISS_ARCHIVE,
            cooldownSec = 0,
            isPreset = true
        )
    )

    fun exportToJson(rules: List<FilterRuleEntity>): String {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(
                JSONObject().apply {
                    put("name", r.name)
                    put("enabled", r.enabled)
                    put("packageFilter", r.packageFilter)
                    put("pattern", r.pattern)
                    put("isRegex", r.isRegex)
                    put("action", r.action)
                    put("cooldownSec", r.cooldownSec)
                    if (r.activeTimeRange.isNotBlank()) put("activeTimeRange", r.activeTimeRange)
                }
            )
        }
        return JSONObject().apply {
            put("schema", "uxjl-echo-rules-v1")
            put("rules", arr)
        }.toString(2)
    }

    fun importFromJson(rawJson: String): List<FilterRuleEntity> {
        val trimmed = rawJson.trim()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("rules")
        }
        val result = mutableListOf<FilterRuleEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val name = obj.optString("name").trim()
            if (name.isEmpty()) continue
            result.add(
                FilterRuleEntity(
                    name = name,
                    enabled = obj.optBoolean("enabled", true),
                    packageFilter = obj.optString("packageFilter", "*").ifBlank { "*" },
                    pattern = obj.optString("pattern", ""),
                    isRegex = obj.optBoolean("isRegex", true),
                    action = obj.optString("action", RuleAction.DISMISS_ARCHIVE),
                    cooldownSec = obj.optInt("cooldownSec", 0).coerceAtLeast(0),
                    isPreset = false,
                    activeTimeRange = obj.optString("activeTimeRange", "").trim()
                )
            )
        }
        return result
    }
}
