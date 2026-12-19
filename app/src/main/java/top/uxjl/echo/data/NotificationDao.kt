package top.uxjl.echo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT 500")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationEntity): Long

    @Query(
        "SELECT COUNT(*) FROM notifications " +
        "WHERE packageName = :pkg AND title = :title AND content = :content AND timestamp >= :sinceMs"
    )
    suspend fun countRecentDuplicate(pkg: String, title: String, content: String, sinceMs: Long): Int

    @Query("UPDATE notifications SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications WHERE isStarred = 0 AND timestamp < :cutoffMs")
    suspend fun purgeOlderThan(cutoffMs: Long)
}
