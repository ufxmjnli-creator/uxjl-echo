package top.uxjl.echo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT 2000")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getExportPage(limit: Int, offset: Int): List<NotificationEntity>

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

    @Query("SELECT * FROM notifications WHERE isClipboard = 0 ORDER BY timestamp DESC LIMIT :limit")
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
    @Query("SELECT * FROM muted_apps ORDER BY createdAt DESC")
    fun observeMutedApps(): Flow<List<MutedAppEntity>>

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
