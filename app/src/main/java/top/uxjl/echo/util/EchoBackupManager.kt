package top.uxjl.echo.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.MutedAppEntity
import top.uxjl.echo.data.NotificationDao
import top.uxjl.echo.data.NotificationEntity

object EchoBackupManager {

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
        notifications: List<NotificationEntity>,
        rules: List<FilterRuleEntity>,
        mutedApps: List<MutedAppEntity>
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val f = EchoFeatureConfig.current(context)
            val root = JSONObject().apply {
                put("schema", "uxjl-echo-backup-v1")
                put("exportedAt", System.currentTimeMillis())
                put("flags", JSONObject().apply {
                    put("enableActiveRules", f.enableActiveRules)
                    put("enableAutoCategorize", f.enableAutoCategorize)
                    put("enableDirectJump", f.enableDirectJump)
                    put("tapCardToOpenApp", f.tapCardToOpenApp)
                    put("enableImageCapture", f.enableImageCapture)
                    put("enableOtpExtract", f.enableOtpExtract)
                    put("enablePickupExtract", f.enablePickupExtract)
                    put("enableBillExtract", f.enableBillExtract)
                    put("enableVoiceReadout", f.enableVoiceReadout)
                    put("voiceReadoutHeadsetOnly", f.voiceReadoutHeadsetOnly)
                    put("ignoreMediaPlayback", f.ignoreMediaPlayback)
                    put("ignoreSystemStatusNoise", f.ignoreSystemStatusNoise)
                    put("enableAutoCopyOtp", f.enableAutoCopyOtp)
                    put("enableAutoDismissOtp", f.enableAutoDismissOtp)
                    put("enableSafetyGuard", f.enableSafetyGuard)
                    put("enableBiometricLock", f.enableBiometricLock)
                    put("enableOnlineRuleSync", f.enableOnlineRuleSync)
                    put("ruleSyncUrl", f.ruleSyncUrl)
                    put("dictSyncUrl", f.dictSyncUrl)
                    put("enableWebhook", f.enableWebhook)
                    put("webhookUrl", f.webhookUrl)
                    put("webhookMethod", f.webhookMethod)
                    put("webhookOnlyOtp", f.webhookOnlyOtp)
                    put("retentionDays", f.retentionDays)
                    put("selectedIconKey", f.selectedIconKey)
                    put("enableHolidayAutoIcon", f.enableHolidayAutoIcon)
                })
                put("mutedApps", JSONArray().apply {
                    for (m in mutedApps) {
                        put(JSONObject().apply {
                            put("packageName", m.packageName)
                            put("appName", m.appName)
                            put("createdAt", m.createdAt)
                        })
                    }
                })
                put("rules", JSONArray().apply {
                    for (r in rules) {
                        put(JSONObject().apply {
                            put("name", r.name)
                            put("enabled", r.enabled)
                            put("packageFilter", r.packageFilter)
                            put("pattern", r.pattern)
                            put("isRegex", r.isRegex)
                            put("action", r.action)
                            put("cooldownSec", r.cooldownSec)
                            put("isPreset", r.isPreset)
                            put("activeTimeRange", r.activeTimeRange)
                        })
                    }
                })
                put("notifications", JSONArray().apply {
                    for (n in notifications) {
                        put(JSONObject().apply {
                            put("packageName", n.packageName)
                            put("appName", n.appName)
                            put("title", n.title)
                            put("content", n.content)
                            put("otpCode", n.otpCode ?: JSONObject.NULL)
                            put("pickupCode", n.pickupCode ?: JSONObject.NULL)
                            put("isPickedUp", n.isPickedUp)
                            put("billAmountCents", n.billAmountCents ?: JSONObject.NULL)
                            put("billType", n.billType ?: JSONObject.NULL)
                        put("isCloneApp", n.isCloneApp)
                            put("timestamp", n.timestamp)
                            put("isStarred", n.isStarred)
                            put("isClipboard", n.isClipboard)
                            put("sourceDevice", n.sourceDevice)
                            put("category", n.category)
                            put("wasFiltered", n.wasFiltered)
                            put("matchedRuleName", n.matchedRuleName ?: JSONObject.NULL)
                        })
                    }
                })
            }

            val os = context.contentResolver.openOutputStream(uri)
                ?: return@withContext false to "无法写入备份文件"
            os.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
            true to "备份成功：${notifications.size} 条记录，${rules.size} 条规则，${mutedApps.size} 个屏蔽应用"
        } catch (t: Throwable) {
            false to "备份失败：${t.message ?: "写入异常"}"
        }
    }

    suspend fun importBackup(
        context: Context,
        uri: Uri,
        dao: NotificationDao,
        existingRules: List<FilterRuleEntity>
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return@withContext false to "无法读取备份文件"

            val root = JSONObject(raw)
            if (!root.optString("schema").startsWith("uxjl-echo-backup")) {
                return@withContext false to "文件格式不匹配，请选择 Echo 备份 JSON"
            }

            root.optJSONObject("flags")?.let { fj ->
                EchoFeatureConfig.update(context) { cur ->
                    cur.copy(
                        enableActiveRules = fj.optBoolean("enableActiveRules", cur.enableActiveRules),
                        enableAutoCategorize = fj.optBoolean("enableAutoCategorize", cur.enableAutoCategorize),
                        enableDirectJump = fj.optBoolean("enableDirectJump", cur.enableDirectJump),
                        tapCardToOpenApp = fj.optBoolean("tapCardToOpenApp", cur.tapCardToOpenApp),
                        enableImageCapture = fj.optBoolean("enableImageCapture", cur.enableImageCapture),
                        enableOtpExtract = fj.optBoolean("enableOtpExtract", cur.enableOtpExtract),
                        enablePickupExtract = fj.optBoolean("enablePickupExtract", cur.enablePickupExtract),
                        enableBillExtract = fj.optBoolean("enableBillExtract", cur.enableBillExtract),
                        enableVoiceReadout = fj.optBoolean("enableVoiceReadout", cur.enableVoiceReadout),
                        voiceReadoutHeadsetOnly = fj.optBoolean("voiceReadoutHeadsetOnly", cur.voiceReadoutHeadsetOnly),
                        ignoreMediaPlayback = fj.optBoolean("ignoreMediaPlayback", cur.ignoreMediaPlayback),
                        ignoreSystemStatusNoise = fj.optBoolean("ignoreSystemStatusNoise", cur.ignoreSystemStatusNoise),
                        enableAutoCopyOtp = fj.optBoolean("enableAutoCopyOtp", cur.enableAutoCopyOtp),
                        enableAutoDismissOtp = fj.optBoolean("enableAutoDismissOtp", cur.enableAutoDismissOtp),
                        enableSafetyGuard = fj.optBoolean("enableSafetyGuard", cur.enableSafetyGuard),
                        enableBiometricLock = fj.optBoolean("enableBiometricLock", cur.enableBiometricLock),
                        enableOnlineRuleSync = fj.optBoolean("enableOnlineRuleSync", cur.enableOnlineRuleSync),
                        ruleSyncUrl = fj.optString("ruleSyncUrl", cur.ruleSyncUrl),
                        dictSyncUrl = fj.optString("dictSyncUrl", cur.dictSyncUrl),
                        enableWebhook = fj.optBoolean("enableWebhook", cur.enableWebhook),
                        webhookUrl = fj.optString("webhookUrl", cur.webhookUrl),
                        webhookMethod = fj.optString("webhookMethod", cur.webhookMethod),
                        webhookOnlyOtp = fj.optBoolean("webhookOnlyOtp", cur.webhookOnlyOtp),
                        retentionDays = fj.optInt("retentionDays", cur.retentionDays),
                        selectedIconKey = fj.optString("selectedIconKey", cur.selectedIconKey),
                        enableHolidayAutoIcon = fj.optBoolean("enableHolidayAutoIcon", cur.enableHolidayAutoIcon)
                    )
                }
            }

            var mutedCount = 0
            root.optJSONArray("mutedApps")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = o.optString("packageName").trim()
                    if (pkg.isNotEmpty()) {
                        dao.muteApp(
                            MutedAppEntity(
                                packageName = pkg,
                                appName = o.optString("appName", pkg),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        mutedCount++
                    }
                }
            }

            var ruleCount = 0
            val byName = existingRules.associateBy { it.name }
            root.optJSONArray("rules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    val prev = byName[name]
                    dao.insertRule(
                        FilterRuleEntity(
                            id = prev?.id ?: 0,
                            name = name,
                            enabled = o.optBoolean("enabled", true),
                            packageFilter = o.optString("packageFilter", "*"),
                            pattern = o.optString("pattern", ""),
                            isRegex = o.optBoolean("isRegex", true),
                            action = o.optString("action", "DISMISS_ARCHIVE"),
                            cooldownSec = o.optInt("cooldownSec", 0),
                            isPreset = prev?.isPreset ?: o.optBoolean("isPreset", false),
                            activeTimeRange = o.optString("activeTimeRange", "")
                        )
                    )
                    ruleCount++
                }
            }

            var notiCount = 0
            root.optJSONArray("notifications")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = o.optString("packageName").trim()
                    if (pkg.isEmpty()) continue
                    val ts = o.optLong("timestamp", System.currentTimeMillis())
                    val title = o.optString("title", "")
                    val content = o.optString("content", "")
                    val dup = dao.countExactNotification(pkg, title, ts)
                    if (dup > 0) continue
                    dao.insert(
                        NotificationEntity(
                            packageName = pkg,
                            appName = o.optString("appName", pkg),
                            title = title,
                            content = content,
                            otpCode = if (o.isNull("otpCode")) null else o.optString("otpCode").ifBlank { null },
                            pickupCode = if (o.isNull("pickupCode")) null else o.optString("pickupCode").ifBlank { null },
                            isPickedUp = o.optBoolean("isPickedUp", false),
                            billAmountCents = if (o.isNull("billAmountCents")) null else o.optLong("billAmountCents"),
                            billType = if (o.isNull("billType")) null else o.optString("billType").ifBlank { null },
                            timestamp = ts,
                            isStarred = o.optBoolean("isStarred", false),
                            isClipboard = o.optBoolean("isClipboard", false),
                            sourceDevice = o.optString("sourceDevice", "备份恢复"),
                            category = o.optString("category", "OTHER"),
                            wasFiltered = o.optBoolean("wasFiltered", false),
                            matchedRuleName = if (o.isNull("matchedRuleName")) null else o.optString("matchedRuleName").ifBlank { null }
                        )
                    )
                    notiCount++
                }
            }

            true to "恢复完成：新增 $notiCount 条记录、$ruleCount 条规则、$mutedCount 个屏蔽项"
        } catch (t: Throwable) {
            false to "恢复失败：${t.message ?: "解析错误"}"
        }
    }
}
