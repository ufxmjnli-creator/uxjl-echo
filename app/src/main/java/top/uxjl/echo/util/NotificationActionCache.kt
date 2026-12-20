package top.uxjl.echo.util

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle

data class CachedNotiAction(
    val title: String,
    val actionIntent: PendingIntent,
    val remoteInput: RemoteInput? = null
)

object NotificationActionCache {
    private const val MAX_ENTRIES = 200
    private val lock = Any()
    private val map = object : LinkedHashMap<Long, List<CachedNotiAction>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, List<CachedNotiAction>>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun putFromNotification(notificationId: Long, notification: Notification?) {
        val actions = notification?.actions ?: return
        if (actions.isEmpty()) return
        val extracted = actions.mapNotNull { act ->
            val pi = act.actionIntent ?: return@mapNotNull null
            val title = act.title?.toString()?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val ri = act.remoteInputs?.firstOrNull()
            CachedNotiAction(title = title, actionIntent = pi, remoteInput = ri)
        }
        if (extracted.isEmpty()) return
        synchronized(lock) {
            map[notificationId] = extracted
        }
    }

    fun get(notificationId: Long): List<CachedNotiAction> {
        return synchronized(lock) { map[notificationId].orEmpty() }
    }

    fun remove(notificationId: Long) {
        synchronized(lock) { map.remove(notificationId) }
    }

    fun sendReply(context: Context, action: CachedNotiAction, text: String): Boolean {
        val ri = action.remoteInput ?: return false
        val clean = text.trim()
        if (clean.isEmpty()) return false
        return try {
            val fillIn = Intent()
            val results = Bundle().apply {
                putCharSequence(ri.resultKey, clean)
            }
            RemoteInput.addResultsToIntent(arrayOf(ri), fillIn, results)
            action.actionIntent.send(context, 0, fillIn)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun triggerAction(action: CachedNotiAction): Boolean {
        return try {
            action.actionIntent.send()
            true
        } catch (_: Throwable) {
            false
        }
    }
}
