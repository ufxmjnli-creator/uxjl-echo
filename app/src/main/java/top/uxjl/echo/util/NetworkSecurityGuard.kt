package top.uxjl.echo.util

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI

/**
 * Shared SSRF & HTTPS URL validation guard for WebhookDispatcher and OnlineRuleUpdater.
 * Blocks loopback, RFC 1918 private networks, link-local / cloud metadata, CGNAT,
 * multicast, unspecified, and IPv6 ULA (fc00::/7) or IPv4-mapped private addresses.
 */
object NetworkSecurityGuard {

    data class ValidationResult(
        val ok: Boolean,
        val errorMessage: String = ""
    )

    fun validateHttpsPublicUrl(rawUrl: String): ValidationResult {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            return ValidationResult(false, "仅允许 HTTPS 安全地址")
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Throwable) {
            return ValidationResult(false, "地址格式不正确")
        }
        if (!"https".equals(uri.scheme, ignoreCase = true)) {
            return ValidationResult(false, "仅允许 HTTPS 安全地址")
        }
        val host = uri.host?.trim()?.lowercase().orEmpty()
        if (host.isEmpty()) {
            return ValidationResult(false, "地址缺少有效主机名")
        }
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) {
            return ValidationResult(false, "地址不能指向本机或内网")
        }
        val addresses = try {
            InetAddress.getAllByName(host)
        } catch (_: Throwable) {
            return ValidationResult(false, "无法解析主机地址")
        }
        if (addresses.isEmpty()) {
            return ValidationResult(false, "无法解析主机地址")
        }
        for (addr in addresses) {
            if (isBlockedAddress(addr)) {
                return ValidationResult(false, "地址不能指向本机或内网")
            }
        }
        return ValidationResult(true)
    }

    internal fun isBlockedAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress ||
            addr.isLoopbackAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
        ) {
            return true
        }
        return when (addr) {
            is Inet4Address -> isBlockedIpv4Bytes(addr.address)
            is Inet6Address -> isBlockedIpv6Bytes(addr.address)
            else -> true
        }
    }

    private fun isBlockedIpv4Bytes(b: ByteArray): Boolean {
        if (b.size != 4) return true
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        // 0.0.0.0/8 (unspecified), 127.0.0.0/8 (loopback), 10.0.0.0/8 (RFC1918)
        if (b0 == 0 || b0 == 127 || b0 == 10) return true
        // 100.64.0.0/10 (CGNAT)
        if (b0 == 100 && (b1 and 0xC0) == 64) return true
        // 169.254.0.0/16 (link-local / cloud metadata)
        if (b0 == 169 && b1 == 254) return true
        // 172.16.0.0/12 (RFC1918)
        if (b0 == 172 && b1 in 16..31) return true
        // 192.168.0.0/16 (RFC1918)
        if (b0 == 192 && b1 == 168) return true
        // 198.18.0.0/15 (RFC 2544 benchmark)
        if (b0 == 198 && (b1 == 18 || b1 == 19)) return true
        // 224.0.0.0/4 (multicast) and 240.0.0.0/4 (reserved)
        if (b0 >= 224) return true
        return false
    }

    private fun isBlockedIpv6Bytes(b: ByteArray): Boolean {
        if (b.size != 16) return true
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        // fc00::/7 (IPv6 Unique Local Address)
        if ((b0 and 0xFE) == 0xFC) return true
        // fe80::/10 (IPv6 Link-Local)
        if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return true
        // ::ffff:0:0/96 (IPv4-mapped IPv6)
        val isV4Mapped = (0..9).all { b[it].toInt() == 0 } &&
            (b[10].toInt() and 0xFF) == 0xFF &&
            (b[11].toInt() and 0xFF) == 0xFF
        if (isV4Mapped) {
            return isBlockedIpv4Bytes(byteArrayOf(b[12], b[13], b[14], b[15]))
        }
        // 64:ff9b::/96 (NAT64 well-known prefix embedding IPv4)
        val isNat64 = b0 == 0x00 && b1 == 0x64 &&
            (b[2].toInt() and 0xFF) == 0xFF && (b[3].toInt() and 0xFF) == 0x9B &&
            (4..11).all { b[it].toInt() == 0 }
        if (isNat64) {
            return isBlockedIpv4Bytes(byteArrayOf(b[12], b[13], b[14], b[15]))
        }
        // ::/96 (deprecated IPv4-compatible IPv6)
        if ((0..11).all { b[it].toInt() == 0 }) return true
        // ::ffff:0:0:0/96 (IPv4-translated RFC 2765)
        if ((0..7).all { b[it].toInt() == 0 } &&
            (b[8].toInt() and 0xFF) == 0xFF && (b[9].toInt() and 0xFF) == 0xFF &&
            b[10].toInt() == 0 && b[11].toInt() == 0
        ) return true
        // 64:ff9b:1::/48 (local-use NAT64 RFC 8215)
        if (b0 == 0x00 && b1 == 0x64 &&
            (b[2].toInt() and 0xFF) == 0xFF && (b[3].toInt() and 0xFF) == 0x9B &&
            b[4].toInt() == 0 && (b[5].toInt() and 0xFF) == 0x01
        ) return true
        // 2001:0000::/32 (Teredo) and 2002::/16 (6to4)
        if (b0 == 0x20 && b1 == 0x01 && b[2].toInt() == 0 && b[3].toInt() == 0) return true
        if (b0 == 0x20 && b1 == 0x02) return true
        return false
    }
}
