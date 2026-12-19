package top.uxjl.echo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object RuleAction {
    const val DISMISS_ARCHIVE = "DISMISS_ARCHIVE" // Cancel from shade, keep in Echo archive
    const val DISMISS_DROP = "DISMISS_DROP"       // Cancel from shade, do not archive
    const val COOLDOWN = "COOLDOWN"               // Suppress repeated buzzes within cooldownSec, keep archiving
    const val STAR = "STAR"                       // Keep in shade and auto-star in Echo

    fun label(action: String): String = when (action) {
        DISMISS_ARCHIVE -> "划掉并归档"
        DISMISS_DROP -> "划掉且不留档"
        COOLDOWN -> "防轰炸冷却"
        STAR -> "自动标星"
        else -> action
    }
}

@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
    val packageFilter: String = "*",
    val pattern: String = "",
    val isRegex: Boolean = true,
    val action: String = RuleAction.DISMISS_ARCHIVE,
    val cooldownSec: Int = 0,
    val isPreset: Boolean = false
)
