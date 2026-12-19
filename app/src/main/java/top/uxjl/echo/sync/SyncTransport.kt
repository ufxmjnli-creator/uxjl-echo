package top.uxjl.echo.sync

import top.uxjl.echo.data.NotificationEntity

/**
 * Reserved E2EE sync interface for v2.0 (Cloudflare Workers + Durable Objects).
 * v1.0 runs 100% locally with zero network requests.
 */
interface SyncTransport {
    suspend fun pushEncrypted(item: NotificationEntity): Result<Unit>
}

class LocalOnlySyncTransport : SyncTransport {
    override suspend fun pushEncrypted(item: NotificationEntity): Result<Unit> = Result.success(Unit)
}
