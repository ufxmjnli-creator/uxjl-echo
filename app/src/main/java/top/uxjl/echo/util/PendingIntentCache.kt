package top.uxjl.echo.util

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

enum class JumpOutcome {
    DIRECT_THREAD,
    APP_FALLBACK,
    FAILED
}

object PendingIntentCache {
    private const val MAX_ENTRIES = 300

    private val lock = Any()
    private val map = object : LinkedHashMap<Long, PendingIntent>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, PendingIntent>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun put(notificationId: Long, pendingIntent: PendingIntent?) {
        if (pendingIntent == null) return
        synchronized(lock) {
            map[notificationId] = pendingIntent
        }
    }

    fun get(notificationId: Long): PendingIntent? {
        return synchronized(lock) { map[notificationId] }
    }

    fun hasDirectIntent(notificationId: Long): Boolean {
        synchronized(lock) {
            return map.containsKey(notificationId)
        }
    }

    fun remove(notificationId: Long) {
        synchronized(lock) {
            map.remove(notificationId)
        }
    }

    fun launch(context: Context, notificationId: Long, packageName: String): JumpOutcome {
        val cached = synchronized(lock) { map[notificationId] }
        if (cached != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                    cached.send(context, 0, null, null, null, null, options)
                } else {
                    cached.send()
                }
                return JumpOutcome.DIRECT_THREAD
            } catch (_: Throwable) {
                remove(notificationId)
            }
        }

        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                JumpOutcome.APP_FALLBACK
            } else {
                JumpOutcome.FAILED
            }
        } catch (_: Throwable) {
            JumpOutcome.FAILED
        }
    }
}
