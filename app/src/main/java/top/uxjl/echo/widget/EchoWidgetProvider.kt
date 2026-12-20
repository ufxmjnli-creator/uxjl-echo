package top.uxjl.echo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import top.uxjl.echo.MainActivity
import top.uxjl.echo.R
import top.uxjl.echo.data.NotiDatabase

class EchoWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_COPY_CODE) {
            val code = intent.getStringExtra(EXTRA_CODE)?.trim().orEmpty()
            if (code.isNotEmpty()) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Echo Code", code))
                Toast.makeText(context, "已复制: $code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_COPY_CODE = "top.uxjl.echo.widget.ACTION_COPY_CODE"
        private const val EXTRA_CODE = "extra_code"

        fun requestUpdate(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, EchoWidgetProvider::class.java))
                if (ids.isEmpty()) return
                CoroutineScope(Dispatchers.IO).launch {
                    updateWidgets(context, mgr, ids)
                }
            } catch (_: Throwable) {
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = NotiDatabase.getInstance(context).notificationDao()
            val recent = dao.getRecentForWidget(limit = 15)
            val latestCodeItem = recent.firstOrNull { !it.otpCode.isNullOrBlank() || (!it.pickupCode.isNullOrBlank() && !it.isPickedUp) }
            val topThree = recent.filter { !it.wasFiltered }.take(3)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                9001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_echo)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

                if (latestCodeItem != null) {
                    val isOtp = !latestCodeItem.otpCode.isNullOrBlank()
                    val code = if (isOtp) latestCodeItem.otpCode!! else latestCodeItem.pickupCode!!
                    val prefix = if (isOtp) "验证码" else "取件码"
                    views.setViewVisibility(R.id.widget_code_banner, View.VISIBLE)
                    views.setTextViewText(R.id.widget_code_text, "$prefix $code · 点击复制")

                    val copyIntent = Intent(context, EchoWidgetProvider::class.java).apply {
                        action = ACTION_COPY_CODE
                        putExtra(EXTRA_CODE, code)
                    }
                    val copyPi = PendingIntent.getBroadcast(
                        context,
                        9002 + widgetId,
                        copyIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_code_banner, copyPi)
                } else {
                    views.setViewVisibility(R.id.widget_code_banner, View.GONE)
                }

                val rowIds = listOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
                for (i in 0 until 3) {
                    val item = topThree.getOrNull(i)
                    if (item != null) {
                        views.setViewVisibility(rowIds[i], View.VISIBLE)
                        val line = "${item.appName} · ${item.title}: ${item.content}"
                        views.setTextViewText(rowIds[i], line)
                    } else {
                        views.setViewVisibility(rowIds[i], View.GONE)
                    }
                }
                views.setViewVisibility(
                    R.id.widget_empty,
                    if (topThree.isEmpty()) View.VISIBLE else View.GONE
                )

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
