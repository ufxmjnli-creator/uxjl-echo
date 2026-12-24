package top.uxjl.echo.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.icu.util.ChineseCalendar
import androidx.annotation.DrawableRes
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoFeatureFlags
import java.util.Calendar

enum class EchoIconCategory { CLASSIC, ANNUAL, FESTIVE }

enum class EchoAppIcon(
    val key: String,
    val aliasName: String,
    val label: String,
    val subtitle: String,
    val story: String,
    @DrawableRes val previewRes: Int,
    val category: EchoIconCategory,
    val stamp: String? = null
) {
    DEFAULT(
        key = "default",
        aliasName = "top.uxjl.echo.IconDefault",
        label = "经典云朵",
        subtitle = "默认",
        story = "最早画出来的那版小白云，怎么看都最顺眼。",
        previewRes = R.drawable.ic_icon_preview_default,
        category = EchoIconCategory.CLASSIC
    ),
    DARK(
        key = "dark",
        aliasName = "top.uxjl.echo.IconDark",
        label = "暗夜云朵",
        subtitle = "深色",
        story = "给偏爱深色桌面的人留的一枚，晚上亮屏不刺眼。",
        previewRes = R.drawable.ic_icon_preview_dark,
        category = EchoIconCategory.CLASSIC
    ),
    MINIMAL(
        key = "minimal",
        aliasName = "top.uxjl.echo.IconMinimal",
        label = "极简无脸",
        subtitle = "纯白",
        story = "把表情藏起来，只剩最干净的一笔轮廓。",
        previewRes = R.drawable.ic_icon_preview_minimal,
        category = EchoIconCategory.CLASSIC
    ),
    CHRISTMAS(
        key = "christmas",
        aliasName = "top.uxjl.echo.IconChristmas",
        label = "圣诞限定",
        subtitle = "12.24–26",
        story = "给云朵戴上一顶红帽子，12 月 24 到 26 日自动换上。",
        previewRes = R.drawable.ic_icon_preview_christmas,
        category = EchoIconCategory.FESTIVE
    ),
    EVE(
        key = "eve",
        aliasName = "top.uxjl.echo.IconEve",
        label = "除夕鞭炮",
        subtitle = "农历除夕",
        story = "挂上红金鞭炮和灯火，除夕这一天陪你守岁。",
        previewRes = R.drawable.ic_icon_preview_eve,
        category = EchoIconCategory.FESTIVE
    ),
    SPRING(
        key = "spring",
        aliasName = "top.uxjl.echo.IconSpring",
        label = "新春灯笼",
        subtitle = "初一至初七",
        story = "点亮一盏新春红灯笼，正月初一到初七自动上线。",
        previewRes = R.drawable.ic_icon_preview_spring,
        category = EchoIconCategory.FESTIVE
    ),
    CAISHEN(
        key = "caishen",
        aliasName = "top.uxjl.echo.IconCaishen",
        label = "初五财神",
        subtitle = "正月初五",
        story = "戴好财神帽沾点喜气，正月初五准时露面。",
        previewRes = R.drawable.ic_icon_preview_caishen,
        category = EchoIconCategory.FESTIVE
    ),
    DUANWU(
        key = "duanwu",
        aliasName = "top.uxjl.echo.IconDuanwu",
        label = "端午粽子",
        subtitle = "初四至初六",
        story = "换上清爽粽叶绿，端午节前后三天自动切换。",
        previewRes = R.drawable.ic_icon_preview_duanwu,
        category = EchoIconCategory.FESTIVE
    ),
    MIDAUTUMN(
        key = "midautumn",
        aliasName = "top.uxjl.echo.IconMidAutumn",
        label = "中秋满月",
        subtitle = "十四至十六",
        story = "把一轮暖月装进夜色里，中秋前后三天自动切换。",
        previewRes = R.drawable.ic_icon_preview_midautumn,
        category = EchoIconCategory.FESTIVE
    ),
    Y2020(
        key = "y2020",
        aliasName = "top.uxjl.echo.Icon2020",
        label = "2020",
        subtitle = "柔影拟态",
        story = "马上 2020 了，给小白云加了点软阴影，鼓鼓的挺顺眼。",
        previewRes = R.drawable.ic_icon_preview_y2020,
        category = EchoIconCategory.ANNUAL,
        stamp = "2019.12"
    ),
    Y2021(
        key = "y2021",
        aliasName = "top.uxjl.echo.Icon2021",
        label = "2021",
        subtitle = "玻璃拟态",
        story = "柔影用了一年有点腻，2021 换成透光毛玻璃，清爽些。",
        previewRes = R.drawable.ic_icon_preview_y2021,
        category = EchoIconCategory.ANNUAL,
        stamp = "2020.12"
    ),
    Y2022(
        key = "y2022",
        aliasName = "top.uxjl.echo.Icon2022",
        label = "2022",
        subtitle = "黏土拟态",
        story = "毛玻璃冬天看着有点凉，年底捏个圆滚滚的小软陶暖和点。",
        previewRes = R.drawable.ic_icon_preview_y2022,
        category = EchoIconCategory.ANNUAL,
        stamp = "2021.12"
    ),
    Y2023(
        key = "y2023",
        aliasName = "top.uxjl.echo.Icon2023",
        label = "2023",
        subtitle = "暗黑微光",
        story = "软陶看久了有点花，快跨年了换全黑配细边，安静点。",
        previewRes = R.drawable.ic_icon_preview_y2023,
        category = EchoIconCategory.ANNUAL,
        stamp = "2022.12"
    ),
    Y2024(
        key = "y2024",
        aliasName = "top.uxjl.echo.Icon2024",
        label = "2024",
        subtitle = "弥散光晕",
        story = "黑底用了一年略闷，给 2024 加点淡彩底光透透气。",
        previewRes = R.drawable.ic_icon_preview_y2024,
        category = EchoIconCategory.ANNUAL,
        stamp = "2023.12"
    ),
    Y2025(
        key = "y2025",
        aliasName = "top.uxjl.echo.Icon2025",
        label = "2025",
        subtitle = "液态玻璃",
        story = "底光挺耐看，年底干脆把整朵云做成透明玻璃试试。",
        previewRes = R.drawable.ic_icon_preview_y2025,
        category = EchoIconCategory.ANNUAL,
        stamp = "2024.12"
    ),
    Y2026(
        key = "y2026",
        aliasName = "top.uxjl.echo.Icon2026",
        label = "2026",
        subtitle = "晨雾留白",
        story = "透明玻璃日常有点累眼，2026 退回白底黑线最省心。",
        previewRes = R.drawable.ic_icon_preview_y2026,
        category = EchoIconCategory.ANNUAL,
        stamp = "2025.12"
    ),
    Y2027(
        key = "y2027",
        aliasName = "top.uxjl.echo.Icon2027",
        label = "2027",
        subtitle = "活版压印",
        story = "白底少了点手感，年底换张棉纸压个浅印，迎接 2027。",
        previewRes = R.drawable.ic_icon_preview_y2027,
        category = EchoIconCategory.ANNUAL,
        stamp = "2026.12"
    );

    val isFestive: Boolean get() = category == EchoIconCategory.FESTIVE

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

    fun resolveAnnualIcon(nowMillis: Long = System.currentTimeMillis()): EchoAppIcon {
        val year = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)
        return when {
            year <= 2020 -> EchoAppIcon.Y2020
            year == 2021 -> EchoAppIcon.Y2021
            year == 2022 -> EchoAppIcon.Y2022
            year == 2023 -> EchoAppIcon.Y2023
            year == 2024 -> EchoAppIcon.Y2024
            year == 2025 -> EchoAppIcon.Y2025
            year == 2026 -> EchoAppIcon.Y2026
            else -> EchoAppIcon.Y2027
        }
    }

    fun resolveTargetIcon(
        flags: EchoFeatureFlags,
        nowMillis: Long = System.currentTimeMillis()
    ): EchoAppIcon {
        if (flags.enableHolidayAutoIcon) {
            resolveHolidayIcon(nowMillis)?.let { return it }
            return resolveAnnualIcon(nowMillis)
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
