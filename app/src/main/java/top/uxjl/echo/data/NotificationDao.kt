package top.uxjl.echo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC, id DESC LIMIT 2000")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM notifications WHERE isStarred = 1 ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeStarred(limit: Int = 2000): Flow<List<NotificationEntity>>

    @Query(
        "SELECT notifications.* FROM notifications " +
        "JOIN notifications_fts ON notifications.id = notifications_fts.docid " +
        "WHERE notifications_fts MATCH :ftsQuery " +
        "ORDER BY notifications.timestamp DESC, notifications.id DESC LIMIT :limit"
    )
    fun searchFts(ftsQuery: String, limit: Int = 500): Flow<List<NotificationEntity>>

    @Query(
        "SELECT * FROM notifications " +
        "WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' " +
        "OR appName LIKE '%' || :q || '%' OR otpCode LIKE '%' || :q || '%' " +
        "OR pickupCode LIKE '%' || :q || '%' " +
        "ORDER BY timestamp DESC, id DESC LIMIT 500"
    )
    fun searchAll(q: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE billAmountCents IS NOT NULL AND timestamp >= :sinceMs ORDER BY timestamp DESC, id DESC")
    fun observeBillsSince(sinceMs: Long): Flow<List<NotificationEntity>>

    @Query(
        "SELECT * FROM notifications " +
        "WHERE (timestamp < :lastTimestamp) OR (timestamp = :lastTimestamp AND id < :lastId) " +
        "ORDER BY timestamp DESC, id DESC LIMIT :limit"
    )
    suspend fun getExportPageKeyset(lastTimestamp: Long, lastId: Long, limit: Int): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<NotificationEntity>)

    @Query("DELETE FROM notifications WHERE sourceDevice = :sourceDevice")
    suspend fun deleteBySourceDevice(sourceDevice: String): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE sourceDevice = :sourceDevice")
    suspend fun countBySourceDevice(sourceDevice: String): Int

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun countAll(): Int

    @Query(
        "SELECT COUNT(*) FROM notifications " +
        "WHERE packageName = :pkg AND title = :title AND content = :content AND timestamp >= :sinceMs"
    )
    suspend fun countRecentDuplicate(pkg: String, title: String, content: String, sinceMs: Long): Int

    @Query("UPDATE notifications SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean)

    @Query("UPDATE notifications SET isPickedUp = :pickedUp WHERE id = :id")
    suspend fun setPickedUp(id: Long, pickedUp: Boolean)

    @Query("SELECT * FROM notifications WHERE isClipboard = 0 AND wasFiltered = 0 ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentForWidget(limit: Int): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE packageName = :pkg AND title = :title AND timestamp = :ts")
    suspend fun countExactNotification(pkg: String, title: String, ts: Long): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE packageName = :pkg AND title = :title AND content = :content AND timestamp = :ts")
    suspend fun countExactNotificationWithContent(pkg: String, title: String, content: String, ts: Long): Int

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT imagePath FROM notifications WHERE isStarred = 0 AND otpCode IS NULL AND (pickupCode IS NULL OR isPickedUp = 1) AND timestamp < :cutoffMs AND imagePath IS NOT NULL")
    suspend fun getExpiredImagePaths(cutoffMs: Long): List<String>

    @Query("DELETE FROM notifications WHERE isStarred = 0 AND otpCode IS NULL AND (pickupCode IS NULL OR isPickedUp = 1) AND timestamp < :cutoffMs")
    suspend fun purgeOlderThan(cutoffMs: Long): Int

    @Query("UPDATE notifications SET imagePath = NULL WHERE imagePath IS NOT NULL")
    suspend fun clearAllImagePaths()

    // Muted app rules
    @Query("SELECT * FROM muted_apps ORDER BY createdAt DESC, packageName ASC")
    fun observeMutedApps(): Flow<List<MutedAppEntity>>

    @Query("SELECT * FROM muted_apps ORDER BY createdAt DESC, packageName ASC")
    suspend fun getAllMutedApps(): List<MutedAppEntity>

    @Query("SELECT COUNT(*) FROM muted_apps WHERE packageName = :pkg")
    suspend fun isPackageMuted(pkg: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun muteApp(entity: MutedAppEntity)

    @Query("DELETE FROM muted_apps WHERE packageName = :pkg")
    suspend fun unmuteApp(pkg: String)

    // Active filter rules
    @Query("SELECT * FROM filter_rules ORDER BY isPreset DESC, id ASC")
    fun observeRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE enabled = 1 ORDER BY isPreset ASC, id ASC")
    suspend fun getEnabledRules(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules ORDER BY isPreset DESC, id ASC")
    suspend fun getAllRules(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE isPreset = 1 ORDER BY id ASC")
    suspend fun getPresetRules(): List<FilterRuleEntity>

    @Query("SELECT COUNT(*) FROM filter_rules")
    suspend fun countRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FilterRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<FilterRuleEntity>)

    @Query("UPDATE filter_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE filter_rules SET name = :name, pattern = :pattern, isRegex = :isRegex WHERE id = :id")
    suspend fun updatePresetRulePattern(id: Long, name: String, pattern: String, isRegex: Boolean)

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)
}
