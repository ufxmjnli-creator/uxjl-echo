package top.uxjl.echo.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.icu.util.ChineseCalendar
import androidx.annotation.DrawableRes
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoFeatureFlags
import java.util.Calendar

enum class EchoAppIcon(
    val key: String,
    val aliasName: String,
    val label: String,
    val subtitle: String,
    @DrawableRes val previewRes: Int,
    val isFestive: Boolean
) {
    DEFAULT(
        key = "default",
        aliasName = "top.uxjl.echo.IconDefault",
        label = "经典云朵",
        subtitle = "默认",
        previewRes = R.drawable.ic_icon_preview_default,
        isFestive = false
    ),
    DARK(
        key = "dark",
        aliasName = "top.uxjl.echo.IconDark",
        label = "暗夜云朵",
        subtitle = "深色",
        previewRes = R.drawable.ic_icon_preview_dark,
        isFestive = false
    ),
    MINIMAL(
        key = "minimal",
        aliasName = "top.uxjl.echo.IconMinimal",
        label = "极简无脸",
        subtitle = "纯白",
        previewRes = R.drawable.ic_icon_preview_minimal,
        isFestive = false
    ),
    CHRISTMAS(
        key = "christmas",
        aliasName = "top.uxjl.echo.IconChristmas",
        label = "圣诞限定",
        subtitle = "12月24日–26日",
        previewRes = R.drawable.ic_icon_preview_christmas,
        isFestive = true
    ),
    EVE(
        key = "eve",
        aliasName = "top.uxjl.echo.IconEve",
        label = "除夕鞭炮",
        subtitle = "农历除夕",
        previewRes = R.drawable.ic_icon_preview_eve,
        isFestive = true
    ),
    SPRING(
        key = "spring",
        aliasName = "top.uxjl.echo.IconSpring",
        label = "新春灯笼",
        subtitle = "正月初一至初七",
        previewRes = R.drawable.ic_icon_preview_spring,
        isFestive = true
    ),
    CAISHEN(
        key = "caishen",
        aliasName = "top.uxjl.echo.IconCaishen",
        label = "初五财神",
        subtitle = "正月初五",
        previewRes = R.drawable.ic_icon_preview_caishen,
        isFestive = true
    ),
    DUANWU(
        key = "duanwu",
        aliasName = "top.uxjl.echo.IconDuanwu",
        label = "端午粽子",
        subtitle = "五月初四–初六",
        previewRes = R.drawable.ic_icon_preview_duanwu,
        isFestive = true
    ),
    MIDAUTUMN(
        key = "midautumn",
        aliasName = "top.uxjl.echo.IconMidAutumn",
        label = "中秋满月",
        subtitle = "八月十四–十六",
        previewRes = R.drawable.ic_icon_preview_midautumn,
        isFestive = true
    );

    companion object {
        fun fromKey(key: String?): EchoAppIcon {
            return entries.firstOrNull { it.key == key } ?: DEFAULT
        }
    }
}

object EchoIconManager {

    fun resolveHolidayIcon(nowMillis: Long = System.currentTimeMillis()): EchoAppIcon? {
        val greg = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val gMonth = greg.get(Calendar.MONTH) + 1
        val gDay = greg.get(Calendar.DAY_OF_MONTH)
        if (gMonth == 12 && gDay in 24..26) {
            return EchoAppIcon.CHRISTMAS
        }

        // Check tomorrow in Chinese lunar calendar so 29-day and 30-day 12th months both match Lunar New Year's Eve.
        val tomorrowLunar = ChineseCalendar().apply { timeInMillis = nowMillis + 86_400_000L }
        val tomorrowLeap = tomorrowLunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        val tomorrowMonth = tomorrowLunar.get(ChineseCalendar.MONTH) + 1
        val tomorrowDay = tomorrowLunar.get(ChineseCalendar.DAY_OF_MONTH)
        if (!tomorrowLeap && tomorrowMonth == 1 && tomorrowDay == 1) {
            return EchoAppIcon.EVE
        }

        val todayLunar = ChineseCalendar().apply { timeInMillis = nowMillis }
        val isLeap = todayLunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        if (isLeap) return null

        val lunarMonth = todayLunar.get(ChineseCalendar.MONTH) + 1
        val lunarDay = todayLunar.get(ChineseCalendar.DAY_OF_MONTH)

        return when {
            lunarMonth == 1 && lunarDay == 5 -> EchoAppIcon.CAISHEN
            lunarMonth == 1 && lunarDay in 1..7 -> EchoAppIcon.SPRING
            lunarMonth == 5 && lunarDay in 4..6 -> EchoAppIcon.DUANWU
            lunarMonth == 8 && lunarDay in 14..16 -> EchoAppIcon.MIDAUTUMN
            else -> null
        }
    }

    fun resolveTargetIcon(
        flags: EchoFeatureFlags,
        nowMillis: Long = System.currentTimeMillis()
    ): EchoAppIcon {
        if (flags.enableHolidayAutoIcon) {
            resolveHolidayIcon(nowMillis)?.let { return it }
        }
        return EchoAppIcon.fromKey(flags.selectedIconKey)
    }

    private fun isAliasEnabled(pm: PackageManager, packageName: String, icon: EchoAppIcon): Boolean {
        val state = pm.getComponentEnabledSetting(ComponentName(packageName, icon.aliasName))
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> icon == EchoAppIcon.DEFAULT
        }
    }

    /**
     * Enables the target launcher alias before disabling previous aliases to preserve home-screen placement.
     * Intended to be called from MainActivity.onStop() so switching never interrupts foreground UI.
     */
    fun applyIfNeeded(context: Context, flags: EchoFeatureFlags): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkg = appContext.packageName
        val target = resolveTargetIcon(flags)

        val targetAlreadyOn = isAliasEnabled(pm, pkg, target)
        val othersToDisable = EchoAppIcon.entries.filter { it != target && isAliasEnabled(pm, pkg, it) }
        if (targetAlreadyOn && othersToDisable.isEmpty()) {
            return false
        }

        return runCatching {
            if (!targetAlreadyOn) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, target.aliasName),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            for (other in othersToDisable) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, other.aliasName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        }.getOrDefault(false)
    }
}
