package top.uxjl.echo.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import top.uxjl.echo.data.NotiDatabase
import top.uxjl.echo.data.NotificationEntity
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.random.Random

data class LanMirrorState(
    val running: Boolean = false,
    val url: String = "",
    val pin: String = ""
)

object LanMirrorServer {
    private const val PORT = 8765
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val serverLock = Any()
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _state = MutableStateFlow(LanMirrorState())
    val state: StateFlow<LanMirrorState> = _state.asStateFlow()

    fun start(context: Context): LanMirrorState = synchronized(serverLock) {
        if (_state.value.running && serverSocket?.isClosed == false) {
            return _state.value
        }
        stopLocked()
        val appCtx = context.applicationContext
        val pin = String.format("%04d", Random.nextInt(1000, 10000))
        val ip = detectLocalIpv4() ?: "127.0.0.1"
        return try {
            val ss = ServerSocket(PORT)
            serverSocket = ss
            val next = LanMirrorState(running = true, url = "http://$ip:$PORT", pin = pin)
            _state.value = next
            acceptJob = scope.launch {
                while (!ss.isClosed) {
                    try {
                        val client = ss.accept()
                        launch { handleClient(appCtx, client, pin) }
                    } catch (_: Throwable) {
                        if (ss.isClosed) break
                    }
                }
            }
            next
        } catch (_: Throwable) {
            stopLocked()
            _state.value
        }
    }

    fun stop() = synchronized(serverLock) {
        stopLocked()
    }

    private fun stopLocked() {
        try {
            serverSocket?.close()
        } catch (_: Throwable) {
        }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        _state.value = LanMirrorState()
    }

    private suspend fun handleClient(context: Context, socket: Socket, expectedPin: String) {
        socket.use { sock ->
            sock.soTimeout = 5_000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullPath = parts[1]

            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            val body = if (contentLength in 1..65536) {
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = reader.read(buf, read, contentLength - read)
                    if (n <= 0) break
                    read += n
                }
                String(buf, 0, read)
            } else {
                ""
            }

            val path = fullPath.substringBefore("?")
            val query = fullPath.substringAfter("?", "")
            val pinParam = query.split("&")
                .mapNotNull { kv ->
                    val idx = kv.indexOf('=')
                    if (idx > 0) kv.substring(0, idx) to URLDecoder.decode(kv.substring(idx + 1), "UTF-8") else null
                }
                .toMap()["pin"].orEmpty()

            when {
                method == "GET" && path == "/" -> {
                    writeResponse(sock, 200, "text/html; charset=utf-8", WEB_HTML)
                }
                method == "GET" && path == "/api/feed" -> {
                    if (pinParam != expectedPin) {
                        writeResponse(sock, 401, "application/json; charset=utf-8", """{"error":"PIN_INVALID"}""")
                        return
                    }
                    val items = NotiDatabase.getInstance(context).notificationDao().getRecentForWidget(limit = 60)
                    val arr = JSONArray()
                    for (it in items) {
                        arr.put(JSONObject().apply {
                            put("id", it.id)
                            put("appName", it.appName)
                            put("title", it.title)
                            put("content", it.content)
                            put("otpCode", it.otpCode ?: JSONObject.NULL)
                            put("pickupCode", it.pickupCode ?: JSONObject.NULL)
                            put("billAmountCents", it.billAmountCents ?: JSONObject.NULL)
                            put("billType", it.billType ?: JSONObject.NULL)
                            put("timestamp", it.timestamp)
                            put("wasFiltered", it.wasFiltered)
                        })
                    }
                    writeResponse(sock, 200, "application/json; charset=utf-8", arr.toString())
                }
                method == "POST" && path == "/api/clipboard" -> {
                    if (pinParam != expectedPin) {
                        writeResponse(sock, 401, "application/json; charset=utf-8", """{"error":"PIN_INVALID"}""")
                        return
                    }
                    val text = try {
                        JSONObject(body).optString("text", body)
                    } catch (_: Throwable) {
                        body
                    }.trim()
                    if (text.isNotEmpty()) {
                        mainHandler.post {
                            try {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Echo LAN", text))
                            } catch (_: Throwable) {
                            }
                        }
                        NotiDatabase.getInstance(context).notificationDao().insert(
                            NotificationEntity(
                                packageName = "top.uxjl.clipboard",
                                appName = "跨屏剪贴板",
                                title = "来自局域网设备",
                                content = text,
                                isClipboard = true,
                                sourceDevice = "局域网",
                                category = AppCategory.TOOLS.code
                            )
                        )
                    }
                    writeResponse(sock, 200, "application/json; charset=utf-8", """{"ok":true}""")
                }
                else -> {
                    writeResponse(sock, 404, "text/plain; charset=utf-8", "Not Found")
                }
            }
        }
    }

    private fun writeResponse(socket: Socket, code: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val statusText = when (code) {
            200 -> "OK"
            401 -> "Unauthorized"
            else -> "Not Found"
        }
        val header = buildString {
            append("HTTP/1.1 $code $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun detectLocalIpv4(): String? {
        return try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.")) return ip
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Throwable) {
            null
        }
    }

    private val WEB_HTML = """
<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>Echo 跨屏同步站</title>
<style>
  :root{--bg:#F8F7F4;--card:#fff;--sub:#F2F0EC;--txt:#18181B;--mut:#71717A;--acc:#007AFF;--bd:rgba(24,24,27,.09)}
  @media(prefers-color-scheme:dark){:root{--bg:#0E0F11;--card:#16181C;--sub:#1E2026;--txt:#F4F4F5;--mut:#A1A1AA;--acc:#0A84FF;--bd:rgba(255,255,255,.1)}}
  *{box-sizing:border-box} body{margin:0;background:var(--bg);color:var(--txt);font:14px/1.5 -apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif}
  .wrap{max-width:760px;margin:0 auto;padding:20px 16px 48px}
  .top{display:flex;justify-content:space-between;align-items:center;margin-bottom:14px}
  h1{margin:0;font-size:20px} .pill{background:var(--sub);padding:4px 10px;border-radius:99px;font-size:12px;color:var(--mut)}
  .box{background:var(--card);border:1px solid var(--bd);border-radius:16px;padding:14px;margin-bottom:12px}
  .row{display:flex;gap:8px;align-items:center}
  input{flex:1;padding:9px 12px;border-radius:10px;border:1px solid var(--bd);background:var(--sub);color:var(--txt);font-size:14px;outline:none}
  button{background:var(--acc);color:#fff;border:0;border-radius:99px;padding:9px 16px;font-weight:600;cursor:pointer}
  .card{background:var(--card);border:1px solid var(--bd);border-radius:16px;padding:13px 14px;margin-bottom:10px}
  .meta{display:flex;justify-content:space-between;font-size:12px;color:var(--mut);margin-bottom:4px}
  .title{font-weight:600;margin-bottom:4px} .content{color:var(--mut);white-space:pre-wrap;word-break:break-word}
  .chip{display:inline-block;margin-top:8px;margin-right:6px;background:rgba(0,122,255,.12);color:var(--acc);padding:4px 10px;border-radius:99px;font-size:12px;font-weight:600;cursor:pointer}
</style>
</head>
<body>
<div class="wrap">
  <div class="top"><h1>Echo 跨屏同步站</h1><span class="pill" id="st">未连接</span></div>
  <div class="box" id="authBox">
    <div class="row">
      <input id="pin" placeholder="输入手机上显示的 4 位配对 PIN" maxlength="4" />
      <button onclick="connect()">连接</button>
    </div>
  </div>
  <div class="box" id="sendBox" style="display:none">
    <div class="row">
      <input id="clipInput" placeholder="输入文字或链接，一键推送到手机剪贴板…" />
      <button onclick="sendClip()">推到手机</button>
    </div>
  </div>
  <div id="list"></div>
</div>
<script>
let PIN = sessionStorage.getItem('echo_pin') || '';
if (PIN) { document.getElementById('pin').value = PIN; connect(); }
async function connect() {
  PIN = document.getElementById('pin').value.trim();
  if (!PIN) return;
  const ok = await refresh();
  if (ok) {
    sessionStorage.setItem('echo_pin', PIN);
    document.getElementById('authBox').style.display = 'none';
    document.getElementById('sendBox').style.display = 'block';
    document.getElementById('st').textContent = '局域网实时同步中';
    setInterval(refresh, 3000);
  } else {
    document.getElementById('st').textContent = 'PIN 错误';
  }
}
async function refresh() {
  try {
    const r = await fetch('/api/feed?pin=' + encodeURIComponent(PIN));
    if (!r.ok) return false;
    const data = await r.json();
    window.__feed = data;
    const list = document.getElementById('list');
    list.innerHTML = data.map((n, i) => {
      const t = new Date(n.timestamp).toLocaleTimeString();
      let chips = '';
      if (n.otpCode) chips += `<span class="chip" onclick="cpField(${'$'}{i},'otpCode')">复制验证码 ${'$'}{esc(n.otpCode)}</span>`;
      if (n.pickupCode) chips += `<span class="chip" onclick="cpField(${'$'}{i},'pickupCode')">复制取件码 ${'$'}{esc(n.pickupCode)}</span>`;
      chips += `<span class="chip" onclick="cpField(${'$'}{i},'content')">复制正文</span>`;
      return `<div class="card"><div class="meta"><span>${'$'}{esc(n.appName)}</span><span>${'$'}{t}</span></div><div class="title">${'$'}{esc(n.title)}</div><div class="content">${'$'}{esc(n.content)}</div><div>${'$'}{chips}</div></div>`;
    }).join('');
    return true;
  } catch(e) { return false; }
}
async function sendClip() {
  const el = document.getElementById('clipInput');
  const txt = el.value.trim();
  if (!txt) return;
  await fetch('/api/clipboard?pin=' + encodeURIComponent(PIN), { method:'POST', body: JSON.stringify({text: txt}) });
  el.value = '';
  document.getElementById('st').textContent = '已推送到手机剪贴板';
  setTimeout(() => document.getElementById('st').textContent = '局域网实时同步中', 1800);
}
function cpField(i, k){ const v = window.__feed?.[i]?.[k]; if (v) navigator.clipboard?.writeText(String(v)); }
function esc(s){ return String(s||'').replace(/[&<>]/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;'}[c])); }
</script>
</body>
</html>
""".trimIndent()
}
