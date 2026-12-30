package top.uxjl.echo.util

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.NotificationDao
import top.uxjl.echo.data.RuleAction

object PresetRules {

    const val PRESET_RULES_VERSION = 3
    private const val PREFS_NAME = "echo_preset_rules_meta"
    private const val KEY_VERSION = "preset_rules_version"
    private val syncMutex = Mutex()

    fun defaults(): List<FilterRuleEntity> = listOf(
        FilterRuleEntity(
            name = "屏蔽营销与促销",
            enabled = true,
            packageFilter = "*",
            pattern = """回复?[A-Za-z0-9]{1,2}退订|退订回[复]?[A-Za-z0-9]{1,2}|拒收请?回[复]?[A-Za-z0-9]{0,2}|限时抢购|限时秒杀|限时折扣|限时福利|会员积分|满\d+减\d+|优惠券|代金券|红包雨|立即领取|点击领取|专属福利|会员专享|会员签到|年中大促|年终大促|双11|双12|618狂欢|砍一刀|好友助力|抽奖赢|免费领|签到领|借款额度|预估额度|分期免息|免息\d+天|最高可借|授信额度|贷款额度|备用金额度|提额|广告推广|戳链接|(?i)(flash sale|limited[- ]time offer|\d+%\s*off|promo code|special offer|deal of the day|claim your reward|don't miss out|期間限定|セール開催|クーポン配布|キャンペーン実施)""",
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

    suspend fun syncPresetsIfNeeded(context: Context, dao: NotificationDao) = syncMutex.withLock {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (dao.countRules() == 0) {
            dao.insertRules(defaults())
            prefs.edit().putInt(KEY_VERSION, PRESET_RULES_VERSION).apply()
            return@withLock
        }
        val savedVersion = prefs.getInt(KEY_VERSION, 0)
        if (savedVersion >= PRESET_RULES_VERSION) return@withLock

        val latestByName = defaults().associateBy { it.name }
        val existingPresets = dao.getPresetRules()
        var mergedPromoUpdated = false

        for (rule in existingPresets) {
            when (rule.name) {
                "屏蔽营销与促销", "屏蔽营销与推广通知" -> {
                    val target = latestByName["屏蔽营销与促销"] ?: continue
                    if (!mergedPromoUpdated) {
                        dao.updatePresetRulePattern(rule.id, target.name, target.pattern, target.isRegex)
                        mergedPromoUpdated = true
                    } else {
                        dao.deleteRuleById(rule.id)
                    }
                }
                "屏蔽国际应用促销通知" -> {
                    dao.deleteRuleById(rule.id)
                }
                else -> {
                    val target = latestByName[rule.name] ?: continue
                    dao.updatePresetRulePattern(rule.id, target.name, target.pattern, target.isRegex)
                }
            }
        }
        prefs.edit().putInt(KEY_VERSION, PRESET_RULES_VERSION).apply()
    }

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

    private val validActions = setOf(
        RuleAction.DISMISS_ARCHIVE,
        RuleAction.DISMISS_DROP,
        RuleAction.COOLDOWN,
        RuleAction.STAR,
        RuleAction.PRIORITY_ALERT,
        RuleAction.PRIVACY_MASK
    )
    private const val MAX_IMPORT_RULES = 500

    fun importFromJson(rawJson: String): List<FilterRuleEntity> {
        val trimmed = rawJson.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return emptyList()
        val arr = try {
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("rules") ?: return emptyList()
            }
        } catch (_: Throwable) {
            return emptyList()
        }
        val result = mutableListOf<FilterRuleEntity>()
        val limit = minOf(arr.length(), MAX_IMPORT_RULES)
        for (i in 0 until limit) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = if (obj.isNull("name")) "" else obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val pattern = if (obj.isNull("pattern")) "" else obj.optString("pattern", "")
            val isRegex = obj.optBoolean("isRegex", true)
            if (pattern.isNotBlank() && !RuleEngine.validatePattern(pattern, isRegex).ok) {
                continue
            }
            val rawPkg = if (obj.isNull("packageFilter")) "*" else obj.optString("packageFilter", "*").trim()
            val rawAction = if (obj.isNull("action")) RuleAction.DISMISS_ARCHIVE else obj.optString("action", RuleAction.DISMISS_ARCHIVE).trim()
            val safeAction = if (rawAction in validActions) rawAction else RuleAction.DISMISS_ARCHIVE
            result.add(
                FilterRuleEntity(
                    name = name,
                    enabled = obj.optBoolean("enabled", true),
                    packageFilter = rawPkg.ifBlank { "*" },
                    pattern = pattern,
                    isRegex = isRegex,
                    action = safeAction,
                    cooldownSec = obj.optInt("cooldownSec", 0).coerceAtLeast(0),
                    isPreset = false,
                    activeTimeRange = if (obj.isNull("activeTimeRange")) "" else obj.optString("activeTimeRange", "").trim().let { if (RuleEngine.validateTimeRange(it).ok) it else "" }
                )
            )
        }
        return result
    }
}
