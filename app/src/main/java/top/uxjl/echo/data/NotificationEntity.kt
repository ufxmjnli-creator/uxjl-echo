package top.uxjl.echo.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["packageName"]),
        Index(value = ["isClipboard"]),
        Index(value = ["category"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val title: String,
    val content: String,
    val otpCode: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isStarred: Boolean = false,
    val isClipboard: Boolean = false,
    val sourceDevice: String = "本机",
    val category: String = "OTHER",
    val imagePath: String? = null,
    val wasFiltered: Boolean = false,
    val matchedRuleName: String? = null,
    val pickupCode: String? = null,
    val isPickedUp: Boolean = false,
    val billAmountCents: Long? = null,
    val billType: String? = null,
    val isCloneApp: Boolean = false
)
