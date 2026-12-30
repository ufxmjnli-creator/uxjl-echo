package top.uxjl.echo.service

import android.os.SystemClock

import android.app.Notification
import android.app.Person
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.widget.Toast
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.uxjl.echo.EchoApp
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.util.AlertDispatcher
import top.uxjl.echo.util.AppCategorizer
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.BillExtractor
import top.uxjl.echo.util.NotificationActionCache
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.OtpExtractor
import top.uxjl.echo.util.PendingIntentCache
import top.uxjl.echo.util.PickupCodeExtractor
import top.uxjl.echo.util.PresetRules
import top.uxjl.echo.util.RuleEngine
import top.uxjl.echo.util.RuleEvaluation
import top.uxjl.echo.util.VoiceAnnouncer
import top.uxjl.echo.util.WebhookDispatcher
import top.uxjl.echo.widget.EchoWidgetProvider
import java.util.concurrent.atomic.AtomicLong

class EchoListenerService : NotificationListenerService() {

    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val insertDedupMutex = Mutex()
    private val lastRebindAttemptMs = AtomicLong(0L)

    private val screenshotHintRegex = Regex("""截屏|截图|(?i)screenshot""")
    private val systemNoiseRegex = Regex(
        """电量|低电量|请为手机充电|正在充电|充电|省电模式|电池|USB|热点|投屏|录屏|VPN|正在运行|后台运行|选择输入法|更改键盘|物理键盘|(?i)(battery|charging|power saving|hotspot|usb debugging|choose input method|change keyboard)"""
    )
    private val progressTextRegex = Regex(
        """(?:正在下载|下载中|正在上传|上传中|正在安装|正在更新|同步中|备份中|传输中).*\d{1,3}%"""
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        lastRebindAttemptMs.set(0L)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        val now = SystemClock.elapsedRealtime()
        val prev = lastRebindAttemptMs.get()
        if ((prev == 0L || now - prev >= 60_000L) && lastRebindAttemptMs.compareAndSet(prev, now)) {
            try {
                requestRebind(ComponentName(this, EchoListenerService::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNoti = sbn ?: return
        val pkg = statusBarNoti.packageName ?: return

        // Ignore self and system ongoing / group summary noise
        if (pkg == applicationContext.packageName) return
        val notification = statusBarNoti.notification ?: return
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: Bundle.EMPTY
        val featureFlags = EchoFeatureConfig.current(applicationContext)

        // 1. Filter media playback controller updates (Android 11+ MediaSession often omits FLAG_ONGOING_EVENT)
        if (featureFlags.ignoreMediaPlayback && isMediaPlaybackNotification(notification, extras)) {
            return
        }

        // 2. Deep multi-field title & content extraction (MessagingStyle / BigText / InboxStyle / Text / SubText / Ticker)
        val title = extractTitle(extras)
        val content = extractContent(notification, extras)

        // 3. Filter progress bars & SystemUI low-battery/charging spam (while preserving screenshots)
        if (featureFlags.ignoreSystemStatusNoise && isSystemStatusNoise(pkg, notification, extras, title, content)) {
            return
        }

        val contentIntent = if (featureFlags.enableDirectJump) notification.contentIntent else null
        val sbnKey = statusBarNoti.key
        val isCloneApp = try {
            statusBarNoti.user != android.os.Process.myUserHandle()
        } catch (_: Throwable) {
            false
        }
        val rawAppName = resolveAppName(pkg)
        val appName = if (isCloneApp && !rawAppName.endsWith("(分身)")) "$rawAppName (分身)" else rawAppName
        val otp = if (featureFlags.enableOtpExtract) OtpExtractor.extract(title, content) else null
        val pickupCode = if (featureFlags.enablePickupExtract) PickupCodeExtractor.extract(title, content) else null
        val bill = if (featureFlags.enableBillExtract) BillExtractor.extract(title, content) else null
        val category = if (featureFlags.enableAutoCategorize) {
            AppCategorizer.resolve(applicationContext, pkg, appName, title, content)
        } else {
            AppCategory.OTHER
        }
        val sysNow = System.currentTimeMillis()
        val rawPostTime = statusBarNoti.postTime
        val eventTime = if (rawPostTime in (sysNow - 86_400_000L)..(sysNow + 300_000L)) {
            rawPostTime
        } else {
            sysNow
        }
        val dao = (application as EchoApp).database.notificationDao()

        serviceScope.launch {
            if (dao.isPackageMuted(pkg) > 0) return@launch

            val evaluation = if (featureFlags.enableActiveRules) {
                PresetRules.syncPresetsIfNeeded(applicationContext, dao)
                val enabledRules = dao.getEnabledRules()
                RuleEngine.evaluate(
                    rules = enabledRules,
                    packageName = pkg,
                    category = category,
                    title = title,
                    content = content,
                    otpCode = otp,
                    nowMs = eventTime,
                    enableSafetyGuard = featureFlags.enableSafetyGuard
                )
            } else {
                RuleEvaluation()
            }

            val autoDismissOtp = otp != null && featureFlags.enableAutoCopyOtp && featureFlags.enableAutoDismissOtp

            if (evaluation.shouldDropFromArchive) {
                if (evaluation.shouldCancelFromShade || autoDismissOtp) {
                    runCatching { cancelNotification(sbnKey) }
                }
                return@launch
            }

            val savedImagePath = if (featureFlags.enableImageCapture) {
                NotificationMediaStore.extractAndSaveImage(applicationContext, extras, eventTime)
            } else {
                null
            }
            if (title.isEmpty() && content.isEmpty() && savedImagePath == null) return@launch

            val effectiveTitle = title.ifEmpty { appName }.take(500)
            val effectiveContent = content.ifEmpty { if (savedImagePath != null) "[图片通知]" else "" }.take(4_000)

            val dedupWindowMs = if (savedImagePath != null) 1_500L else 30_000L
            val insertedId = try {
                insertDedupMutex.withLock {
                    val dupCount = dao.countRecentDuplicate(
                        pkg = pkg,
                        title = effectiveTitle,
                        content = effectiveContent,
                        sinceMs = eventTime - dedupWindowMs
                    )
                    if (dupCount > 0) {
                        NotificationMediaStore.deleteFile(applicationContext, savedImagePath)
                        return@withLock -1L
                    }
                    dao.insert(
                        NotificationEntity(
                            packageName = pkg,
                            appName = appName,
                            title = effectiveTitle,
                            content = effectiveContent,
                            otpCode = otp,
                            pickupCode = pickupCode,
                            billAmountCents = bill?.amountCents,
                            billType = bill?.type,
                            timestamp = eventTime,
                            isStarred = evaluation.shouldAutoStar,
                            sourceDevice = "本机",
                            category = category.code,
                            imagePath = savedImagePath,
                            wasFiltered = evaluation.shouldCancelFromShade && !evaluation.shouldPrivacyMask,
                            matchedRuleName = evaluation.matchedRuleName,
                            isCloneApp = isCloneApp
                        )
                    )
                }
            } catch (t: Throwable) {
                NotificationMediaStore.deleteFile(applicationContext, savedImagePath)
                throw t
            }
            if (evaluation.shouldCancelFromShade || autoDismissOtp) {
                runCatching { cancelNotification(sbnKey) }
            }
            if (insertedId < 0L) return@launch

            if (featureFlags.enableDirectJump) {
                PendingIntentCache.put(insertedId, contentIntent)
            }
            NotificationActionCache.putFromNotification(insertedId, notification)
            EchoWidgetProvider.requestUpdate(applicationContext)

            // Feature: Voice readout (Bluetooth/headset gated by default)
            if (featureFlags.enableVoiceReadout && !evaluation.shouldCancelFromShade) {
                VoiceAnnouncer.speakIfEligible(
                    context = applicationContext,
                    headsetOnly = featureFlags.voiceReadoutHeadsetOnly,
                    appName = appName,
                    title = effectiveTitle,
                    content = effectiveContent
                )
            }

            // Feature: Auto-copy OTP to clipboard with Android 13+ sensitive flag
            if (otp != null && featureFlags.enableAutoCopyOtp) {
                mainHandler.post {
                    try {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = ClipData.newPlainText("Echo OTP", otp).apply {
                            description.extras = PersistableBundle().apply {
                                val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    ClipDescription.EXTRA_IS_SENSITIVE
                                } else {
                                    "android.content.extra.IS_SENSITIVE"
                                }
                                putBoolean(key, true)
                            }
                        }
                        if (cm != null) {
                            cm.setPrimaryClip(clip)
                            Toast.makeText(applicationContext, "Echo 已复制验证码", Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: Throwable) {
                    }
                }
            }

            // Feature: Priority Alert / Privacy Mask
            if (evaluation.shouldPriorityAlert) {
                AlertDispatcher.triggerPriorityAlert(
                    context = applicationContext,
                    appName = appName,
                    title = effectiveTitle,
                    content = effectiveContent,
                    notificationId = insertedId
                )
            } else if (evaluation.shouldPrivacyMask) {
                AlertDispatcher.postMaskedNotification(
                    context = applicationContext,
                    appName = appName,
                    notificationId = insertedId
                )
            }

            // Feature: Opt-in HTTPS Webhook forwarding
            if (featureFlags.enableWebhook &&
                featureFlags.webhookUrl.startsWith("https://", ignoreCase = true) &&
                (!evaluation.shouldCancelFromShade || evaluation.shouldPrivacyMask || otp != null) &&
                (!featureFlags.webhookOnlyOtp || otp != null)
            ) {
                WebhookDispatcher.dispatch(
                    rawUrl = featureFlags.webhookUrl,
                    method = featureFlags.webhookMethod,
                    appName = appName,
                    packageName = pkg,
                    title = effectiveTitle,
                    content = effectiveContent,
                    otpCode = otp,
                    category = category.code,
                    timestamp = eventTime
                )
            }
        }
    }

    private fun isMediaPlaybackNotification(notification: Notification, extras: Bundle): Boolean {
        if (notification.category == Notification.CATEGORY_TRANSPORT) return true
        val hasMedia = runCatching {
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
                extras.getString(Notification.EXTRA_TEMPLATE).orEmpty().contains("MediaStyle", ignoreCase = true)
        }.getOrDefault(false)
        if (hasMedia) return true
        val flags = notification.flags
        if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0 && (flags and Notification.FLAG_NO_CLEAR) != 0) {
            return true
        }
        return false
    }

    private fun isSystemStatusNoise(
        pkg: String,
        notification: Notification,
        extras: Bundle,
        title: String,
        content: String
    ): Boolean {
        // Progress bars (downloads, uploads, syncing)
        val hasProgressOrChrono = runCatching {
            extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0 ||
                extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) ||
                extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        }.getOrDefault(false)
        if (hasProgressOrChrono) return true

        // Navigation turns, stopwatches, workouts, live location sharing, background services
        if (notification.category == Notification.CATEGORY_PROGRESS ||
            notification.category == Notification.CATEGORY_SERVICE ||
            notification.category == Notification.CATEGORY_NAVIGATION ||
            notification.category == Notification.CATEGORY_LOCATION_SHARING ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (
                notification.category == Notification.CATEGORY_STOPWATCH ||
                notification.category == Notification.CATEGORY_WORKOUT
            ))
        ) {
            return true
        }

        // App stores / browsers posting text-based download progress (e.g. "正在下载 12%")
        val combinedAll = "$title $content"
        if (progressTextRegex.containsMatchIn(combinedAll)) return true

        // SystemUI / Android low-battery, charging, USB, VPN status spam (keep screenshots!)
        if (pkg == "com.android.systemui" || pkg == "android") {
            val combined = "$title $content"
            if (screenshotHintRegex.containsMatchIn(combined)) return false
            val hasPicture = runCatching {
                extras.containsKey(Notification.EXTRA_PICTURE) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && extras.containsKey(Notification.EXTRA_PICTURE_ICON))
            }.getOrDefault(false)
            if (hasPicture) return false
            if (systemNoiseRegex.containsMatchIn(combined)) return true
        }
        return false
    }

    private fun extractTitle(extras: Bundle): String {
        return runCatching {
            val candidates = listOf(
                extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE),
                extras.getCharSequence(Notification.EXTRA_TITLE_BIG),
                extras.getCharSequence(Notification.EXTRA_TITLE)
            )
            candidates.firstNotNullOfOrNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty().take(500)
        }.getOrDefault("")
    }

    private fun extractContent(notification: Notification, extras: Bundle): String {
        val raw = runCatching {
            // 1. MessagingStyle EXTRA_MESSAGES (Telegram, WhatsApp, QQ/Feishu/DingTalk/Xiaohongshu)
            @Suppress("DEPRECATION")
            val msgParcelables = try {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            } catch (_: Throwable) {
                null
            }
            if (!msgParcelables.isNullOrEmpty()) {
                val latest = msgParcelables.lastOrNull() as? Bundle
                if (latest != null) {
                    val body = latest.getCharSequence("text")?.toString()?.trim().orEmpty()
                    if (body.isNotEmpty()) {
                        val sender = try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                @Suppress("DEPRECATION")
                                (latest.getParcelable<Person>("sender_person")?.name?.toString()
                                    ?: latest.getCharSequence("sender")?.toString())?.trim().orEmpty()
                            } else {
                                latest.getCharSequence("sender")?.toString()?.trim().orEmpty()
                            }
                        } catch (_: Throwable) {
                            ""
                        }
                        return@runCatching if (sender.isNotEmpty()) "$sender: $body" else body
                    }
                }
            }

            // 2. BigTextStyle
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            if (bigText.isNotEmpty()) return@runCatching bigText

            // 3. InboxStyle EXTRA_TEXT_LINES (multi-line summaries, mail, chat stacks)
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            if (lines.isNotEmpty()) return@runCatching lines.joinToString("\n")

            // 4. Standard EXTRA_TEXT
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) return@runCatching text

            // 5. SubText / SummaryText / InfoText fallbacks
            val fallbackExtras = listOf(
                extras.getCharSequence(Notification.EXTRA_SUB_TEXT),
                extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT),
                extras.getCharSequence(Notification.EXTRA_INFO_TEXT)
            ).firstNotNullOfOrNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            if (!fallbackExtras.isNullOrEmpty()) return@runCatching fallbackExtras

            // 6. Legacy / custom RemoteViews tickerText fallback
            notification.tickerText?.toString()?.trim().orEmpty()
        }.getOrDefault("")
        return raw.take(4_000)
    }

    // Intentionally keep archived records when notifications are cleared or recalled
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
    }

    private fun resolveAppName(pkg: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            pkg
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        serviceScope.cancel()
        VoiceAnnouncer.shutdown()
    }
}
