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
import top.uxjl.echo.data.NotificationEntity
import top.uxjl.echo.util.OtpExtractor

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

        if (title.isEmpty() && content.isEmpty()) return

        val appName = resolveAppName(pkg)
        val otp = OtpExtractor.extract(title, content)
        val now = System.currentTimeMillis()
        val dao = (application as EchoApp).database.notificationDao()

        serviceScope.launch {
            val dupCount = dao.countRecentDuplicate(
                pkg = pkg,
                title = title,
                content = content,
                sinceMs = now - 5_000L
            )
            if (dupCount > 0) return@launch

            dao.insert(
                NotificationEntity(
                    packageName = pkg,
                    appName = appName,
                    title = title.ifEmpty { appName },
                    content = content,
                    otpCode = otp,
                    timestamp = now,
                    sourceDevice = "本机"
                )
            )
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
