package top.uxjl.echo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.uxjl.echo.config.EchoFeatureFlags
import java.util.Calendar

class EchoIconManagerTest {

    private fun dateMs(year: Int, month1Based: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month1Based - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun fromKeyReturnsMatchingIconOrDefault() {
        assertEquals(EchoAppIcon.Y2027, EchoAppIcon.fromKey("y2027"))
        assertEquals(EchoAppIcon.CHRISTMAS, EchoAppIcon.fromKey("christmas"))
        assertEquals(EchoAppIcon.DEFAULT, EchoAppIcon.fromKey("nonexistent"))
        assertEquals(EchoAppIcon.DEFAULT, EchoAppIcon.fromKey(null))
    }

    @Test
    fun resolveAnnualIconMapsYearsAndClampsBounds() {
        assertEquals(EchoAppIcon.Y2020, EchoIconManager.resolveAnnualIcon(dateMs(2018, 12, 31)))
        assertEquals(EchoAppIcon.Y2020, EchoIconManager.resolveAnnualIcon(dateMs(2019, 12, 31)))
        assertEquals(EchoAppIcon.Y2021, EchoIconManager.resolveAnnualIcon(dateMs(2020, 6, 1)))
        assertEquals(EchoAppIcon.Y2022, EchoIconManager.resolveAnnualIcon(dateMs(2021, 1, 1)))
        assertEquals(EchoAppIcon.Y2023, EchoIconManager.resolveAnnualIcon(dateMs(2022, 5, 10)))
        assertEquals(EchoAppIcon.Y2024, EchoIconManager.resolveAnnualIcon(dateMs(2023, 8, 15)))
        assertEquals(EchoAppIcon.Y2025, EchoIconManager.resolveAnnualIcon(dateMs(2024, 2, 29)))
        assertEquals(EchoAppIcon.Y2026, EchoIconManager.resolveAnnualIcon(dateMs(2025, 10, 1)))
        assertEquals(EchoAppIcon.Y2027, EchoIconManager.resolveAnnualIcon(dateMs(2026, 12, 25)))
        assertEquals(EchoAppIcon.Y2027, EchoIconManager.resolveAnnualIcon(dateMs(2030, 1, 1)))
    }

    @Test
    fun resolveTargetIconUsesManualSelectionWhenAutoSwitchOff() {
        val flags = EchoFeatureFlags(
            selectedIconKey = EchoAppIcon.DARK.key,
            enableHolidayAutoIcon = false
        )
        assertEquals(EchoAppIcon.DARK, EchoIconManager.resolveTargetIcon(flags, dateMs(2026, 12, 25)))
    }

    @Test
    fun allIconsHaveNonBlankStoryAndAnnualIconsSpan2019To2026WithoutStamps() {
        val annual = EchoAppIcon.entries.filter { it.category == EchoIconCategory.ANNUAL }
        assertEquals(8, annual.size)
        assertEquals("Echo 2019", annual.first().label)
        assertEquals("Echo 2026", annual.last().label)
        for (icon in EchoAppIcon.entries) {
            assertFalse("Blank story for ${icon.key}", icon.story.isBlank())
            assertFalse("Blank subtitle for ${icon.key}", icon.subtitle.isBlank())
        }
        for (icon in annual) {
            assertTrue("Expected Echo YYYY label for ${icon.key}", Regex("""^Echo 20(19|2[0-6])$""").matches(icon.label))
            assertTrue("Expected null stamp for ${icon.key}", icon.stamp == null)
        }
    }
}
