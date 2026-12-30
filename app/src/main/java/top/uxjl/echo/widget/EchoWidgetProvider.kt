package top.uxjl.echo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import top.uxjl.echo.MainActivity
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.data.NotiDatabase

class EchoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            try {
                val appContext = context.applicationContext
                val mgr = AppWidgetManager.getInstance(appContext)
                val ids = mgr.getAppWidgetIds(ComponentName(appContext, EchoWidgetProvider::class.java))
                if (ids.isEmpty()) return
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgets(appContext, mgr, ids)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            } catch (_: Throwable) {
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val isBiometricLocked = EchoFeatureConfig.current(context).enableBiometricLock

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                9001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (isBiometricLocked) {
                val rowIds = listOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_echo)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppPi)
                    views.setViewVisibility(R.id.widget_code_banner, View.GONE)
                    views.setViewVisibility(rowIds[0], View.VISIBLE)
                    views.setTextViewText(rowIds[0], "Echo 已锁定 · 点按解锁查看")
                    views.setViewVisibility(rowIds[1], View.GONE)
                    views.setViewVisibility(rowIds[2], View.GONE)
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
                return
            }

            val dao = NotiDatabase.getInstance(context).notificationDao()
            val recent = dao.getRecentForWidget(limit = 15)
            val visible = recent.filter { !it.wasFiltered }
            val latestCodeItem = visible.firstOrNull { !it.otpCode.isNullOrBlank() || (!it.pickupCode.isNullOrBlank() && !it.isPickedUp) }
            val topThree = visible.take(3)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_echo)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

                if (latestCodeItem != null) {
                    val isOtp = !latestCodeItem.otpCode.isNullOrBlank()
                    val code = (if (isOtp) latestCodeItem.otpCode!! else latestCodeItem.pickupCode!!).take(32)
                    val prefix = if (isOtp) "验证码" else "取件码"
                    views.setViewVisibility(R.id.widget_code_banner, View.VISIBLE)
                    views.setTextViewText(R.id.widget_code_text, "$prefix $code · 点击复制")

                    val copyIntent = Intent(context, EchoWidgetActionReceiver::class.java).apply {
                        action = EchoWidgetActionReceiver.ACTION_COPY_CODE
                        putExtra(EchoWidgetActionReceiver.EXTRA_CODE, code)
                        putExtra(EchoWidgetActionReceiver.EXTRA_IS_SENSITIVE, isOtp)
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
                        val line = "${item.appName.take(32)} · ${item.title.take(40)}: ${item.content.take(120)}"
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
