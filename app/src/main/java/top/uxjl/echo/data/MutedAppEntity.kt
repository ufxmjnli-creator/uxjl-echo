package top.uxjl.echo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "muted_apps")
data class MutedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val createdAt: Long = System.currentTimeMillis()
)
