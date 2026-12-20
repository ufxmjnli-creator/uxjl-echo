package top.uxjl.echo.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import top.uxjl.echo.MainActivity
import top.uxjl.echo.data.NotificationEntity

object AlertDispatcher {
    private const val CHANNEL_PRIORITY = "echo_priority_alert"
    private const val CHANNEL_MASK = "echo_privacy_mask"
    private const val CHANNEL_RESTORED = "echo_restored"

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (nm.getNotificationChannel(CHANNEL_PRIORITY) == null) {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val priorityChannel = NotificationChannel(
                CHANNEL_PRIORITY,
                "Echo 强提醒告警",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "命中强提醒规则时以高优先级响铃与震动提醒"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 180, 350, 180, 500)
                setSound(alarmUri, attrs)
                setBypassDnd(true)
            }
            nm.createNotificationChannel(priorityChannel)
        }

        if (nm.getNotificationChannel(CHANNEL_MASK) == null) {
            val maskChannel = NotificationChannel(
                CHANNEL_MASK,
                "Echo 隐私脱敏通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "命中隐私脱敏规则时替换展示的通用安全提示"
            }
            nm.createNotificationChannel(maskChannel)
        }

        if (nm.getNotificationChannel(CHANNEL_RESTORED) == null) {
            val restoredChannel = NotificationChannel(
                CHANNEL_RESTORED,
                "Echo 还原通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "从 Echo 手动重新挂回系统通知栏的待办/历史通知"
            }
            nm.createNotificationChannel(restoredChannel)
        }
    }

    fun triggerPriorityAlert(
        context: Context,
        appName: String,
        title: String,
        content: String,
        notificationId: Long
    ) {
        try {
            ensureChannels(context)
            vibrateUrgent(context)

            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pi = PendingIntent.getActivity(
                context,
                (notificationId and 0x7FFFFFFFL).toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_PRIORITY)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("强提醒 · $appName · $title")
                .setContentText(content.ifBlank { "收到重要通知" })
                .setStyle(NotificationCompat.BigTextStyle().bigText(content.ifBlank { "收到重要通知" }))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pi)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(200000 + (notificationId % 50000).toInt(), builder.build())
        } catch (_: Throwable) {
        }
    }

    fun postMaskedNotification(
        context: Context,
        appName: String,
        notificationId: Long
    ) {
        try {
            ensureChannels(context)
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pi = PendingIntent.getActivity(
                context,
                (notificationId and 0x7FFFFFFFL).toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_MASK)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("新消息（已隐私脱敏）")
                .setContentText("来自 $appName · 打开 Echo 验证后查看完整内容")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(300000 + (notificationId % 50000).toInt(), builder.build())
        } catch (_: Throwable) {
        }
    }


    fun restoreToShade(context: Context, item: NotificationEntity): Boolean {
        return try {
            ensureChannels(context)
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
            val cachedPi = PendingIntentCache.get(item.id)
            val targetPi = cachedPi ?: run {
                val launch = context.packageManager.getLaunchIntentForPackage(item.packageName)
                    ?: Intent(context, MainActivity::class.java)
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                PendingIntent.getActivity(
                    context,
                    (item.id and 0x7FFFFFFFL).toInt(),
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            val builder = NotificationCompat.Builder(context, CHANNEL_RESTORED)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("${item.appName} · ${item.title}")
                .setContentText(item.content.ifBlank { "(无正文)" })
                .setStyle(NotificationCompat.BigTextStyle().bigText(item.content.ifBlank { "(无正文)" }))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(targetPi)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            nm.notify(400000 + (item.id % 50000).toInt(), builder.build())
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun vibrateUrgent(context: Context) {
        try {
            val pattern = longArrayOf(0, 300, 150, 300, 150, 450)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(pattern, -1)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
