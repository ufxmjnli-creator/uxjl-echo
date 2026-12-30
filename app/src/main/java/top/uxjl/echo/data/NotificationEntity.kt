package top.uxjl.echo.data

import androidx.compose.runtime.Immutable

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["isClipboard"]),
        Index(value = ["category"]),
        Index(value = ["timestamp", "id"]),
        Index(value = ["isStarred", "timestamp"]),
        Index(value = ["wasFiltered", "timestamp"]),
        Index(value = ["billAmountCents", "timestamp"]),
        Index(value = ["sourceDevice"]),
        Index(value = ["otpCode"]),
        Index(value = ["pickupCode"])
    ]
)
@Immutable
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
