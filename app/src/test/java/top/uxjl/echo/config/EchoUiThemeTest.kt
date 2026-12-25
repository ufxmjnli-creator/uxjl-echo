package top.uxjl.echo.config

import org.junit.Assert.assertEquals
import org.junit.Test

class EchoUiThemeTest {

    @Test
    fun `availableThemes hides Echo 2024 below Android 13`() {
        assertEquals(
            listOf(EchoUiTheme.ECHO_2019, EchoUiTheme.ECHO_2022),
            EchoUiTheme.availableThemes(sdkInt = 32)
        )
        assertEquals(
            listOf(EchoUiTheme.ECHO_2019, EchoUiTheme.ECHO_2022, EchoUiTheme.ECHO_2024),
            EchoUiTheme.availableThemes(sdkInt = 33)
        )
    }

    @Test
    fun `resolveEffectiveTheme follows system dark to Echo 2022 when enabled`() {
        assertEquals(
            EchoUiTheme.ECHO_2022,
            EchoUiTheme.resolveEffectiveTheme(
                selectedKey = EchoUiTheme.ECHO_2024.key,
                followSystemDark = true,
                isSystemDark = true,
                sdkInt = 35
            )
        )
        assertEquals(
            EchoUiTheme.ECHO_2024,
            EchoUiTheme.resolveEffectiveTheme(
                selectedKey = EchoUiTheme.ECHO_2024.key,
                followSystemDark = false,
                isSystemDark = true,
                sdkInt = 35
            )
        )
    }

    @Test
    fun `resolveEffectiveTheme clamps Echo 2024 to Echo 2019 below API 33`() {
        assertEquals(
            EchoUiTheme.ECHO_2019,
            EchoUiTheme.resolveEffectiveTheme(
                selectedKey = EchoUiTheme.ECHO_2024.key,
                followSystemDark = false,
                isSystemDark = false,
                sdkInt = 31
            )
        )
    }
}
