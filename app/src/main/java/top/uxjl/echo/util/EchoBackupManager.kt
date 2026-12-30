package top.uxjl.echo.util

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.data.FilterRuleEntity
import top.uxjl.echo.data.MutedAppEntity
import top.uxjl.echo.data.NotiDatabase
import top.uxjl.echo.data.NotificationDao
import top.uxjl.echo.data.NotificationEntity
import java.io.ByteArrayOutputStream
import java.io.File

object EchoBackupManager {

    private const val MAX_IMPORT_BYTES = 128 * 1024 * 1024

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
                            put("imagePath", n.imagePath ?: JSONObject.NULL)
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
        } catch (e: CancellationException) {
            throw e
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
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8_192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n == -1) break
                    total += n
                    if (total > MAX_IMPORT_BYTES) {
                        return@withContext false to "备份文件超过 128 MB 上限"
                    }
                    out.write(buf, 0, n)
                }
                out.toByteArray().toString(Charsets.UTF_8)
            } ?: return@withContext false to "无法读取备份文件"

            val root = JSONObject(raw)
            if (!root.optString("schema").startsWith("uxjl-echo-backup")) {
                return@withContext false to "文件格式不匹配，请选择 Echo 备份 JSON"
            }

            val mediaDirCanonical = try {
                File(context.filesDir, "media").canonicalPath + File.separator
            } catch (_: Throwable) {
                ""
            }

            var mutedCount = 0
            var ruleCount = 0
            var notiCount = 0

            val db = NotiDatabase.getInstance(context)
            db.withTransaction {
                root.optJSONArray("mutedApps")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val pkg = if (o.isNull("packageName")) "" else o.optString("packageName").trim()
                        if (pkg.isNotEmpty()) {
                            dao.muteApp(
                                MutedAppEntity(
                                    packageName = pkg,
                                    appName = if (o.isNull("appName")) pkg else o.optString("appName").ifBlank { pkg },
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                            mutedCount++
                        }
                    }
                }

                val validActions = setOf(
                    "DISMISS_ARCHIVE", "DISMISS_DROP", "COOLDOWN", "STAR", "PRIORITY_ALERT", "PRIVACY_MASK"
                )
                val byName = LinkedHashMap<String, FilterRuleEntity>()
                for (r in dao.getAllRules()) {
                    byName.putIfAbsent(r.name.trim(), r)
                }
                root.optJSONArray("rules")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = if (o.isNull("name")) "" else o.optString("name", "").trim()
                        if (name.isEmpty()) continue
                        val pattern = if (o.isNull("pattern")) "" else o.optString("pattern", "")
                        val isRegex = o.optBoolean("isRegex", true)
                        if (pattern.isNotBlank() && !RuleEngine.validatePattern(pattern, isRegex).ok) {
                            continue
                        }
                        val prev = byName[name]
                        val safeRange = if (o.isNull("activeTimeRange")) "" else o.optString("activeTimeRange", "").trim().let { if (RuleEngine.validateTimeRange(it).ok) it else "" }
                        val rawPkg = if (o.isNull("packageFilter")) "*" else o.optString("packageFilter", "*").trim()
                        val rawAction = if (o.isNull("action")) "DISMISS_ARCHIVE" else o.optString("action", "DISMISS_ARCHIVE").trim()
                        val safeAction = if (rawAction in validActions) rawAction else "DISMISS_ARCHIVE"
                        val entity = FilterRuleEntity(
                            id = prev?.id ?: 0,
                            name = name,
                            enabled = o.optBoolean("enabled", true),
                            packageFilter = rawPkg.ifBlank { "*" },
                            pattern = pattern,
                            isRegex = isRegex,
                            action = safeAction,
                            cooldownSec = o.optInt("cooldownSec", 0).coerceAtLeast(0),
                            isPreset = prev?.isPreset ?: o.optBoolean("isPreset", false),
                            activeTimeRange = safeRange
                        )
                        val newId = dao.insertRule(entity)
                        byName[name] = entity.copy(id = if (entity.id != 0L) entity.id else newId)
                        ruleCount++
                    }
                }

                root.optJSONArray("notifications")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val pkg = if (o.isNull("packageName")) "" else o.optString("packageName").trim()
                        if (pkg.isEmpty()) continue
                        val ts = o.optLong("timestamp", System.currentTimeMillis())
                        val title = if (o.isNull("title")) "" else o.optString("title", "")
                        val content = if (o.isNull("content")) "" else o.optString("content", "")
                        val dup = dao.countExactNotificationWithContent(pkg, title, content, ts)
                        if (dup > 0) continue

                        val rawImagePath = if (o.isNull("imagePath")) null else o.optString("imagePath").ifBlank { null }
                        val safeImagePath = rawImagePath?.let { rel ->
                            if (rel.startsWith("/") || rel.startsWith("\\")) return@let null
                            try {
                                val resolved = File(context.filesDir, rel).canonicalPath
                                if (mediaDirCanonical.isNotEmpty() && resolved.startsWith(mediaDirCanonical)) rel else null
                            } catch (_: Throwable) {
                                null
                            }
                        }

                        val rawBillCents = if (o.isNull("billAmountCents")) {
                            null
                        } else {
                            when (val v = o.opt("billAmountCents")) {
                                is Number -> v.toLong()
                                else -> null
                            }
                        }

                        dao.insert(
                            NotificationEntity(
                                packageName = pkg,
                                appName = if (o.isNull("appName")) pkg else o.optString("appName").ifBlank { pkg },
                                title = title,
                                content = content,
                                otpCode = if (o.isNull("otpCode")) null else o.optString("otpCode").ifBlank { null },
                                pickupCode = if (o.isNull("pickupCode")) null else o.optString("pickupCode").ifBlank { null },
                                isPickedUp = o.optBoolean("isPickedUp", false),
                                billAmountCents = rawBillCents,
                                billType = if (o.isNull("billType")) null else o.optString("billType").ifBlank { null },
                                isCloneApp = o.optBoolean("isCloneApp", false),
                                imagePath = safeImagePath,
                                timestamp = ts,
                                isStarred = o.optBoolean("isStarred", false),
                                isClipboard = o.optBoolean("isClipboard", false),
                                sourceDevice = if (o.isNull("sourceDevice")) "备份恢复" else o.optString("sourceDevice").ifBlank { "备份恢复" },
                                category = if (o.isNull("category")) "OTHER" else o.optString("category").ifBlank { "OTHER" },
                                wasFiltered = o.optBoolean("wasFiltered", false),
                                matchedRuleName = if (o.isNull("matchedRuleName")) null else o.optString("matchedRuleName").ifBlank { null }
                            )
                        )
                        notiCount++
                    }
                }
            }

            // Apply only non-sensitive preference flags after DB transaction succeeds.
            // Security & network exfiltration settings (enableBiometricLock, enableSafetyGuard,
            // enableOnlineRuleSync, ruleSyncUrl, dictSyncUrl, enableWebhook, webhookUrl,
            // webhookMethod, webhookOnlyOtp, retentionDays) are preserved from current device.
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
                        selectedIconKey = if (fj.isNull("selectedIconKey")) cur.selectedIconKey else fj.optString("selectedIconKey").ifBlank { cur.selectedIconKey },
                        enableHolidayAutoIcon = fj.optBoolean("enableHolidayAutoIcon", cur.enableHolidayAutoIcon)
                    )
                }
            }

            true to "恢复完成：新增 $notiCount 条记录、$ruleCount 条规则、$mutedCount 个屏蔽项（已保留本机锁屏、转发与同步设置）"
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            false to "恢复失败：${t.message ?: "解析错误"}"
        }
    }
}
