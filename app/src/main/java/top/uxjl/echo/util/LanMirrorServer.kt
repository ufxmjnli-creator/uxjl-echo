package top.uxjl.echo.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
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
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore

data class LanMirrorState(
    val running: Boolean = false,
    val url: String = "",
    val pin: String = ""
)

object LanMirrorServer {
    private const val PORT = 8765
    private const val PAIRING_TOKEN_BYTES = 16
    private const val MAX_CONCURRENT_SOCKETS = 8
    private const val SOCKET_TIMEOUT_MS = 5_000
    private const val MAX_REQUEST_LINE_BYTES = 4_096
    private const val MAX_HEADER_COUNT = 32
    private const val MAX_HEADER_LINE_BYTES = 8_192
    private const val MAX_BODY_BYTES = 65_536
    private const val MAX_AUTH_FAILURES = 5
    private const val LOCKOUT_DURATION_MS = 60_000L
    private const val MAX_TRACKED_IPS = 64

    private data class FailureRecord(val failures: Int, val lockedUntilMs: Long, val lastSeenMs: Long)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> })
    private val mainHandler = Handler(Looper.getMainLooper())
    private val secureRandom = SecureRandom()
    @Volatile
    private var connectionSemaphore = Semaphore(MAX_CONCURRENT_SOCKETS, true)
    private val authFailures = ConcurrentHashMap<String, FailureRecord>()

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
        val token = generatePairingToken()
        val ip = detectLocalIpv4() ?: "127.0.0.1"
        return try {
            val ss = ServerSocket(PORT)
            val sem = Semaphore(MAX_CONCURRENT_SOCKETS, true)
            connectionSemaphore = sem
            serverSocket = ss
            authFailures.clear()
            val next = LanMirrorState(running = true, url = "http://$ip:$PORT", pin = token)
            _state.value = next
            acceptJob = scope.launch {
                while (!ss.isClosed) {
                    try {
                        val client = ss.accept()
                        if (!sem.tryAcquire()) {
                            try {
                                client.use {
                                    it.soTimeout = 1_500
                                    writeResponse(it, 503, "application/json; charset=utf-8", """{"error":"BUSY"}""")
                                }
                            } catch (_: Throwable) {
                            }
                            continue
                        }
                        try {
                            launch {
                                try {
                                    handleClient(appCtx, client, token, ip)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                } finally {
                                    sem.release()
                                }
                            }
                        } catch (_: Throwable) {
                            sem.release()
                            try { client.close() } catch (_: Throwable) {}
                        }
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
        authFailures.clear()
        _state.value = LanMirrorState()
    }

    private fun generatePairingToken(): String {
        val bytes = ByteArray(PAIRING_TOKEN_BYTES)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun readHeaderLine(input: BufferedInputStream, maxBytes: Int): String? {
        val out = ByteArrayOutputStream(128)
        var count = 0
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (count == 0) null else out.toString(Charsets.ISO_8859_1.name())
            }
            if (b == '\n'.code) {
                val bytes = out.toByteArray()
                val len = if (bytes.isNotEmpty() && bytes[bytes.size - 1] == '\r'.code.toByte()) {
                    bytes.size - 1
                } else {
                    bytes.size
                }
                return String(bytes, 0, len, Charsets.ISO_8859_1)
            }
            count++
            if (count > maxBytes) {
                throw IllegalArgumentException("LINE_TOO_LONG")
            }
            out.write(b)
        }
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray? {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val n = input.read(buf, offset, length - offset)
            if (n <= 0) return null
            offset += n
        }
        return buf
    }

    private fun isOriginAllowed(origin: String?, localIp: String): Boolean {
        if (origin.isNullOrBlank()) return true
        val norm = origin.trim().lowercase(Locale.US)
        if (norm == "null") return false
        val allowed = setOf(
            "http://$localIp:$PORT",
            "http://127.0.0.1:$PORT",
            "http://localhost:$PORT"
        )
        return norm in allowed
    }

    private fun isHostAllowed(host: String?, localIp: String): Boolean {
        if (host.isNullOrBlank()) return true
        val norm = host.trim().lowercase(Locale.US)
        val allowed = setOf(
            "$localIp:$PORT",
            "127.0.0.1:$PORT",
            "localhost:$PORT"
        )
        return norm in allowed
    }

    private fun isIpLockedOut(ip: String, nowMs: Long): Boolean {
        val rec = authFailures[ip] ?: return false
        if (rec.lockedUntilMs > nowMs) return true
        if (rec.lockedUntilMs > 0L && rec.lockedUntilMs <= nowMs) {
            authFailures.remove(ip)
        }
        return false
    }

    private fun recordAuthFailure(ip: String, nowMs: Long) {
        if (authFailures.size >= MAX_TRACKED_IPS && !authFailures.containsKey(ip)) {
            authFailures.entries.removeIf { it.value.lockedUntilMs in 1..nowMs }
            if (authFailures.size >= MAX_TRACKED_IPS) {
                val victim = authFailures.entries.minByOrNull { it.value.lastSeenMs }?.key
                if (victim != null) authFailures.remove(victim)
            }
        }
        authFailures.compute(ip) { _, prev ->
            val nextCount = (prev?.failures ?: 0) + 1
            if (nextCount >= MAX_AUTH_FAILURES) {
                FailureRecord(nextCount, nowMs + LOCKOUT_DURATION_MS, nowMs)
            } else {
                FailureRecord(nextCount, 0L, nowMs)
            }
        }
    }

    private fun clearAuthFailures(ip: String) {
        authFailures.remove(ip)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val ab = a.toByteArray(Charsets.UTF_8)
        val bb = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ab, bb)
    }

    private suspend fun handleClient(context: Context, socket: Socket, expectedToken: String, localIp: String) {
        socket.use { sock ->
            sock.soTimeout = SOCKET_TIMEOUT_MS
            val remoteIp = sock.inetAddress?.hostAddress ?: "unknown"
            val input = BufferedInputStream(sock.getInputStream())

            val requestLine = try {
                readHeaderLine(input, MAX_REQUEST_LINE_BYTES)
            } catch (_: IllegalArgumentException) {
                writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"BAD_REQUEST"}""")
                return
            } ?: return

            val parts = requestLine.split(" ")
            if (parts.size < 2) {
                writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"BAD_REQUEST"}""")
                return
            }
            val method = parts[0].uppercase(Locale.US)
            val fullPath = parts[1]

            val headers = HashMap<String, String>(16)
            var headerCount = 0
            var contentLengthValue: Long? = null
            var hasTransferEncoding = false

            while (true) {
                val line = try {
                    readHeaderLine(input, MAX_HEADER_LINE_BYTES)
                } catch (_: IllegalArgumentException) {
                    writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"HEADER_TOO_LARGE"}""")
                    return
                } ?: break
                if (line.isEmpty()) break
                headerCount++
                if (headerCount > MAX_HEADER_COUNT) {
                    writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"TOO_MANY_HEADERS"}""")
                    return
                }
                val colon = line.indexOf(':')
                if (colon <= 0) {
                    writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"BAD_REQUEST"}""")
                    return
                }
                val name = line.substring(0, colon).trim().lowercase(Locale.US)
                val value = line.substring(colon + 1).trim()
                if (name == "content-length") {
                    val parsed = value.toLongOrNull()
                    if (parsed == null || parsed < 0L || (contentLengthValue != null && contentLengthValue != parsed)) {
                        writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"BAD_CONTENT_LENGTH"}""")
                        return
                    }
                    contentLengthValue = parsed
                } else if (name == "transfer-encoding") {
                    hasTransferEncoding = true
                }
                headers[name] = value
            }

            if (hasTransferEncoding) {
                writeResponse(sock, 501, "application/json; charset=utf-8", """{"error":"CHUNKED_UNSUPPORTED"}""")
                return
            }

            if (!isHostAllowed(headers["host"], localIp)) {
                writeResponse(sock, 403, "application/json; charset=utf-8", """{"error":"HOST_DENIED"}""")
                return
            }

            val contentLength = contentLengthValue ?: 0L
            if (contentLength > MAX_BODY_BYTES) {
                writeResponse(sock, 413, "application/json; charset=utf-8", """{"error":"PAYLOAD_TOO_LARGE"}""")
                return
            }

            val body = if (contentLength > 0L) {
                val rawBytes = readExactBytes(input, contentLength.toInt())
                if (rawBytes == null) {
                    writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"INCOMPLETE_BODY"}""")
                    return
                }
                String(rawBytes, Charsets.UTF_8)
            } else {
                ""
            }

            val path = fullPath.substringBefore("?")
            val query = fullPath.substringAfter("?", "")
            val queryParams = try {
                if (query.isEmpty()) {
                    emptyMap()
                } else {
                    query.split("&")
                        .mapNotNull { kv ->
                            val idx = kv.indexOf('=')
                            if (idx > 0) {
                                kv.substring(0, idx) to URLDecoder.decode(kv.substring(idx + 1), "UTF-8")
                            } else {
                                null
                            }
                        }
                        .toMap()
                }
            } catch (_: Throwable) {
                writeResponse(sock, 400, "application/json; charset=utf-8", """{"error":"BAD_QUERY"}""")
                return
            }

            if (method == "OPTIONS") {
                if (!isOriginAllowed(headers["origin"], localIp)) {
                    writeResponse(sock, 403, "application/json; charset=utf-8", """{"error":"ORIGIN_DENIED"}""")
                } else {
                    writeResponse(sock, 200, "text/plain; charset=utf-8", "")
                }
                return
            }

            when {
                method == "GET" && path == "/" -> {
                    writeResponse(sock, 200, "text/html; charset=utf-8", WEB_HTML)
                }
                path.startsWith("/api/") -> {
                    if (!isOriginAllowed(headers["origin"], localIp)) {
                        writeResponse(sock, 403, "application/json; charset=utf-8", """{"error":"ORIGIN_DENIED"}""")
                        return
                    }
                    val nowMs = System.currentTimeMillis()
                    if (isIpLockedOut(remoteIp, nowMs)) {
                        writeResponse(
                            sock,
                            429,
                            "application/json; charset=utf-8",
                            """{"error":"TOO_MANY_ATTEMPTS"}""",
                            extraHeaders = mapOf("Retry-After" to (LOCKOUT_DURATION_MS / 1000L).toString())
                        )
                        return
                    }

                    val authHeader = headers["authorization"].orEmpty()
                    val bearerToken = if (authHeader.startsWith("Bearer ", ignoreCase = true)) {
                        authHeader.substring(7).trim()
                    } else {
                        ""
                    }
                    val suppliedToken = bearerToken
                        .ifEmpty { headers["x-echo-token"].orEmpty().trim() }

                    if (suppliedToken.isEmpty() || !constantTimeEquals(suppliedToken, expectedToken)) {
                        recordAuthFailure(remoteIp, nowMs)
                        writeResponse(sock, 401, "application/json; charset=utf-8", """{"error":"TOKEN_INVALID"}""")
                        return
                    }
                    clearAuthFailures(remoteIp)

                    when {
                        method == "GET" && path == "/api/feed" -> {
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
                else -> {
                    writeResponse(sock, 404, "text/plain; charset=utf-8", "Not Found")
                }
            }
        }
    }

    private fun writeResponse(
        socket: Socket,
        code: Int,
        contentType: String,
        body: String,
        extraHeaders: Map<String, String> = emptyMap()
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val statusText = when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            429 -> "Too Many Requests"
            501 -> "Not Implemented"
            503 -> "Service Unavailable"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 $code $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("X-Frame-Options: DENY\r\n")
            append("Referrer-Policy: no-referrer\r\n")
            if (contentType.startsWith("text/html")) {
                append("Content-Security-Policy: default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'\r\n")
            }
            for ((k, v) in extraHeaders) {
                append("$k: $v\r\n")
            }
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
      <input id="pin" placeholder="输入手机上显示的配对码" maxlength="64" autocomplete="off" />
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
let TOKEN = '';
let pollTimer = null;
(function initFromHash() {
  const hash = window.location.hash || '';
  const m = hash.match(/token=([^&]+)/);
  if (m && m[1]) {
    try { TOKEN = decodeURIComponent(m[1]).trim(); } catch(_) { TOKEN = m[1].trim(); }
    history.replaceState(null, '', window.location.pathname);
  } else {
    try { TOKEN = (sessionStorage.getItem('echo_lan_token') || '').trim(); } catch(_) {}
  }
  if (TOKEN) {
    document.getElementById('pin').value = TOKEN;
    connect();
  }
})();
async function connect() {
  TOKEN = document.getElementById('pin').value.trim();
  if (!TOKEN) return;
  const status = await refresh();
  if (status === 200) {
    try { sessionStorage.setItem('echo_lan_token', TOKEN); } catch(_) {}
    document.getElementById('authBox').style.display = 'none';
    document.getElementById('sendBox').style.display = 'block';
    document.getElementById('st').textContent = '局域网实时同步中';
    if (!pollTimer) pollTimer = setInterval(refresh, 3000);
  } else if (status === 429) {
    document.getElementById('st').textContent = '尝试次数过多，请 1 分钟后再试';
  } else {
    try { sessionStorage.removeItem('echo_lan_token'); } catch(_) {}
    document.getElementById('st').textContent = '配对码错误';
  }
}
function handleUnauthorized() {
  TOKEN = '';
  try { sessionStorage.removeItem('echo_lan_token'); } catch(_) {}
  if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
  document.getElementById('authBox').style.display = 'block';
  document.getElementById('sendBox').style.display = 'none';
  document.getElementById('list').innerHTML = '';
  document.getElementById('st').textContent = '会话已失效，请重新输入配对码';
}
async function refresh() {
  try {
    const r = await fetch('/api/feed', {
      headers: { 'Authorization': 'Bearer ' + TOKEN }
    });
    if (r.status === 401 && pollTimer) { handleUnauthorized(); return 401; }
    if (!r.ok) return r.status;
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
    return 200;
  } catch(e) { return 0; }
}
async function sendClip() {
  const el = document.getElementById('clipInput');
  const txt = el.value.trim();
  if (!txt) return;
  try {
    const r = await fetch('/api/clipboard', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json; charset=utf-8', 'Authorization': 'Bearer ' + TOKEN },
      body: JSON.stringify({text: txt})
    });
    if (r.ok) {
      el.value = '';
      document.getElementById('st').textContent = '已推送到手机剪贴板';
      setTimeout(() => document.getElementById('st').textContent = '局域网实时同步中', 1800);
    } else if (r.status === 401) {
      handleUnauthorized();
    } else {
      document.getElementById('st').textContent = '推送失败（' + r.status + '）';
    }
  } catch(e) {
    document.getElementById('st').textContent = '连接异常，推送未送达';
  }
}
async function cpField(i, k) {
  const v = window.__feed?.[i]?.[k];
  if (!v) return;
  const text = String(v);
  let ok = false;
  if (navigator.clipboard && window.isSecureContext) {
    try { await navigator.clipboard.writeText(text); ok = true; } catch(_) {}
  }
  if (!ok) {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.cssText = 'position:fixed;top:-9999px;left:-9999px;opacity:0;';
    document.body.appendChild(ta);
    ta.select();
    ta.setSelectionRange(0, text.length);
    try { ok = document.execCommand('copy'); } catch(_) {}
    document.body.removeChild(ta);
  }
  if (ok) {
    document.getElementById('st').textContent = '已复制到剪贴板';
    setTimeout(() => document.getElementById('st').textContent = '局域网实时同步中', 1500);
  }
}
function esc(s){ return (s===null||s===undefined?'':String(s)).replace(/[&<>"']/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); }
</script>
</body>
</html>
""".trimIndent()
}
