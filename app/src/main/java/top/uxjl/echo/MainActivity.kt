package top.uxjl.echo

import android.content.ComponentName
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import top.uxjl.echo.service.EchoListenerService
import top.uxjl.echo.ui.MainScreen
import top.uxjl.echo.ui.EchoViewModel
import top.uxjl.echo.ui.theme.EchoTheme

class MainActivity : ComponentActivity() {

    private var listenerGranted by mutableStateOf(false)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        listenerGranted = isNotificationServiceEnabled()

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: EchoViewModel = viewModel()
            EchoTheme {
                MainScreen(
                    viewModel = vm,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    hasListenerPermission = listenerGranted
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        listenerGranted = isNotificationServiceEnabled()
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(this, EchoListenerService::class.java).flattenToString()
        return enabledListeners.contains(expected)
    }
}
