package top.uxjl.echo.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.uxjl.echo.data.NotificationEntity
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        items: List<NotificationEntity>
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val os = context.contentResolver.openOutputStream(uri)
                ?: return@withContext false to "无法写入目标文件"
            os.use { stream ->
                // UTF-8 BOM for clean Chinese display in Excel / WPS
                stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                BufferedWriter(OutputStreamWriter(stream, Charsets.UTF_8)).use { w ->
                    w.write("时间,应用名称,包名,分类,标题,正文,验证码,取件码,收支金额,是否拦截,命中规则,是否标星")
                    w.newLine()
                    for (item in items) {
                        val row = listOf(
                            fmt.format(Date(item.timestamp)),
                            item.appName,
                            item.packageName,
                            AppCategory.fromCode(item.category).label,
                            item.title,
                            item.content,
                            item.otpCode.orEmpty(),
                            item.pickupCode.orEmpty(),
                            item.billAmountCents?.let { c -> (if (item.billType == "INCOME") "+" else "-") + BillExtractor.formatYuan(c) }.orEmpty(),
                            if (item.wasFiltered) "是" else "否",
                            item.matchedRuleName.orEmpty(),
                            if (item.isStarred) "是" else "否"
                        ).joinToString(",") { escapeCsv(it) }
                        w.write(row)
                        w.newLine()
                    }
                    w.flush()
                }
            }
            true to "已导出 ${items.size} 条记录到 CSV"
        } catch (t: Throwable) {
            false to "导出失败：${t.message ?: "写入异常"}"
        }
    }

    private fun escapeCsv(raw: String): String {
        val needsQuote = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        return if (needsQuote) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }
}
