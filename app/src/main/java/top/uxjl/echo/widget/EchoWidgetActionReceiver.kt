package top.uxjl.echo.widget

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import top.uxjl.echo.config.EchoFeatureConfig

/**
 * Non-exported internal receiver for widget quick-copy actions.
 * Launcher PendingIntents execute with Echo's UID so they can reach this receiver,
 * while external third-party apps cannot forge ACTION_COPY_CODE broadcasts.
 */
class EchoWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COPY_CODE) return
        if (EchoFeatureConfig.current(context).enableBiometricLock) return
        val code = runCatching { intent.getStringExtra(EXTRA_CODE)?.trim().orEmpty().take(32) }.getOrDefault("")
        if (code.isEmpty()) return
        val isSensitive = runCatching { intent.getBooleanExtra(EXTRA_IS_SENSITIVE, true) }.getOrDefault(true)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("Echo Code", code).apply {
            if (isSensitive) {
                description.extras = PersistableBundle().apply {
                    val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ClipDescription.EXTRA_IS_SENSITIVE
                    } else {
                        "android.content.extra.IS_SENSITIVE"
                    }
                    putBoolean(key, true)
                }
            }
        }
        val copied = runCatching { cm.setPrimaryClip(clip) }.isSuccess
        if (copied) {
            val toastMsg = if (isSensitive) "验证码已复制" else "已复制: $code"
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_COPY_CODE = "top.uxjl.echo.widget.ACTION_COPY_CODE"
        const val EXTRA_CODE = "extra_code"
        const val EXTRA_IS_SENSITIVE = "extra_is_sensitive"
    }
}
