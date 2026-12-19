package top.uxjl.echo.service

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import top.uxjl.echo.EchoApp
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.util.AppCategorizer
import top.uxjl.echo.util.AppCategory
import top.uxjl.echo.util.NotificationMediaStore
import top.uxjl.echo.util.OtpExtractor
import top.uxjl.echo.util.PendingIntentCache
import top.uxjl.echo.util.PresetRules
import top.uxjl.echo.util.RuleEngine
import top.uxjl.echo.util.RuleEvaluation

class EchoListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNoti = sbn ?: return
        val pkg = statusBarNoti.packageName ?: return

        // Ignore self and system ongoing / group summary noise
        if (pkg == applicationContext.packageName) return
        val notification = statusBarNoti.notification ?: return
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val content = if (bigText.isNotEmpty()) bigText else text

        val featureFlags = EchoFeatureConfig.current(applicationContext)
        val contentIntent = if (featureFlags.enableDirectJump) notification.contentIntent else null
        val sbnKey = statusBarNoti.key
        val appName = resolveAppName(pkg)
        val otp = if (featureFlags.enableOtpExtract) OtpExtractor.extract(title, content) else null
        val category = if (featureFlags.enableAutoCategorize) {
            AppCategorizer.resolve(applicationContext, pkg, appName, title, content)
        } else {
            AppCategory.OTHER
        }
        val now = System.currentTimeMillis()
        val dao = (application as EchoApp).database.notificationDao()

        serviceScope.launch {
            if (dao.isPackageMuted(pkg) > 0) return@launch

            val evaluation = if (featureFlags.enableActiveRules) {
                if (dao.countRules() == 0) {
                    dao.insertRules(PresetRules.defaults())
                }
                val enabledRules = dao.getEnabledRules()
                RuleEngine.evaluate(
                    rules = enabledRules,
                    packageName = pkg,
                    category = category,
                    title = title,
                    content = content,
                    otpCode = otp,
                    nowMs = now,
                    enableSafetyGuard = featureFlags.enableSafetyGuard
                )
            } else {
                RuleEvaluation()
            }

            if (evaluation.shouldCancelFromShade) {
                try {
                    cancelNotification(sbnKey)
                } catch (_: Throwable) {
                }
            }

            if (evaluation.shouldDropFromArchive) return@launch

            val savedImagePath = if (featureFlags.enableImageCapture) {
                NotificationMediaStore.extractAndSaveImage(applicationContext, extras, now)
            } else {
                null
            }
            if (title.isEmpty() && content.isEmpty() && savedImagePath == null) return@launch

            val effectiveTitle = title.ifEmpty { appName }
            val effectiveContent = content.ifEmpty { if (savedImagePath != null) "[图片通知]" else "" }

            val dupCount = dao.countRecentDuplicate(
                pkg = pkg,
                title = effectiveTitle,
                content = effectiveContent,
                sinceMs = now - 5_000L
            )
            if (dupCount > 0) {
                NotificationMediaStore.deleteFile(applicationContext, savedImagePath)
                return@launch
            }

            val insertedId = dao.insert(
                NotificationEntity(
                    packageName = pkg,
                    appName = appName,
                    title = effectiveTitle,
                    content = effectiveContent,
                    otpCode = otp,
                    timestamp = now,
                    isStarred = evaluation.shouldAutoStar,
                    sourceDevice = "本机",
                    category = category.code,
                    imagePath = savedImagePath,
                    wasFiltered = evaluation.shouldCancelFromShade,
                    matchedRuleName = evaluation.matchedRuleName
                )
            )

            if (featureFlags.enableDirectJump) {
                PendingIntentCache.put(insertedId, contentIntent)
            }
        }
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
        serviceScope.cancel()
    }
}
