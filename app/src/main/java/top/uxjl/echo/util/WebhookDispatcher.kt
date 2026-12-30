package top.uxjl.echo.util

import kotlinx.coroutines.CancellationException

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WebhookResult(
    val ok: Boolean,
    val message: String
)

object WebhookDispatcher {
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 6_000

    suspend fun dispatch(
        rawUrl: String,
        method: String,
        appName: String,
        packageName: String,
        title: String,
        content: String,
        otpCode: String?,
        category: String,
        timestamp: Long
    ): WebhookResult = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        val effectiveMethod = if (method.equals("GET", ignoreCase = true)) "GET" else "POST"
        val finalUrl = if (effectiveMethod == "GET" || trimmed.contains("{")) {
            renderUrlTemplate(trimmed, appName, packageName, title, content, otpCode.orEmpty())
        } else {
            trimmed
        }
        val validation = NetworkSecurityGuard.validateHttpsPublicUrl(finalUrl)
        if (!validation.ok) {
            return@withContext WebhookResult(false, validation.errorMessage)
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(finalUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = effectiveMethod
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Echo-Android/26.12")
                if (effectiveMethod == "POST") {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }

            if (effectiveMethod == "POST") {
                val payload = JSONObject().apply {
                    put("source", "uxjl-echo")
                    put("appName", appName)
                    put("packageName", packageName)
                    put("title", title)
                    put("content", content)
                    put("otpCode", otpCode ?: JSONObject.NULL)
                    put("category", category)
                    put("timestamp", timestamp)
                    // Compatibility fields for Bark / Feishu / DingTalk / generic receivers
                    put("body", content)
                    put("text", "[$appName] $title\n$content")
                }.toString()
                conn.outputStream.use { os ->
                    os.write(payload.toByteArray(Charsets.UTF_8))
                }
            }

            val code = conn.responseCode
            when {
                code in 200..299 -> WebhookResult(true, "转发成功 (HTTP $code)")
                code in 300..399 -> WebhookResult(false, "服务端发生重定向，已中止转发")
                else -> WebhookResult(false, "服务端返回 HTTP $code")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            WebhookResult(false, "转发失败：${t.message ?: "网络异常"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun renderUrlTemplate(
        template: String,
        appName: String,
        packageName: String,
        title: String,
        content: String,
        otp: String
    ): String {
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        return template
            .replace("{app}", enc(appName.take(120)))
            .replace("{pkg}", enc(packageName.take(120)))
            .replace("{title}", enc(title.take(256)))
            .replace("{content}", enc(content.take(1024)))
            .replace("{otp}", enc(otp.take(32)))
    }
}
