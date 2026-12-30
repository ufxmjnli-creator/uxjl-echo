package top.uxjl.echo

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import top.uxjl.echo.config.EchoFeatureConfig
import top.uxjl.echo.config.EchoUiTheme
import top.uxjl.echo.service.EchoListenerService
import top.uxjl.echo.ui.EchoViewModel
import top.uxjl.echo.ui.MainScreen
import top.uxjl.echo.ui.theme.EchoBrandFontFamily
import top.uxjl.echo.ui.theme.EchoHaptics
import top.uxjl.echo.ui.theme.EchoMotion
import top.uxjl.echo.ui.theme.EchoTheme
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.ui.theme.arcAmbientCanvas
import top.uxjl.echo.ui.theme.echoG2Shape
import top.uxjl.echo.ui.theme.echoGelPress
import top.uxjl.echo.util.EchoIconManager

class MainActivity : FragmentActivity() {

    private var listenerGranted by mutableStateOf(false)
    private var isLocked by mutableStateOf(false)
    private var lockErrorHint by mutableStateOf<String?>(null)
    private var lastBackgroundAtMs: Long = 0L

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyImmersiveEdgeToEdge(isDarkTheme = false)
        EchoFeatureConfig.init(this)
        listenerGranted = isNotificationServiceEnabled()

        if (shouldRequireLock()) {
            setLockedState(true)
            promptBiometricUnlock()
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: EchoViewModel = viewModel()
            val flags by EchoFeatureConfig.flags.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveTheme = EchoUiTheme.resolveEffectiveTheme(
                selectedKey = flags.uiThemeKey,
                followSystemDark = flags.followSystemDark,
                isSystemDark = systemDark
            )

            LaunchedEffect(effectiveTheme) {
                applyImmersiveEdgeToEdge(isDarkTheme = effectiveTheme == EchoUiTheme.ECHO_2022)
            }

            LaunchedEffect(flags.enableBiometricLock) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setRecentsScreenshotEnabled(!flags.enableBiometricLock)
                }
            }

            LaunchedEffect(isLocked) {
                updateWindowSecureFlag(isLocked)
            }

            EchoTheme(theme = effectiveTheme) {
                AnimatedContent(
                    targetState = isLocked,
                    transitionSpec = {
                        (fadeIn(EchoMotion.effectsSlow()) +
                            scaleIn(EchoMotion.spatialDefault(), initialScale = 0.96f)) togetherWith
                            (fadeOut(EchoMotion.effectsDefault()) +
                                scaleOut(EchoMotion.spatialExit(), targetScale = 1.03f))
                    },
                    label = "echo_lock_transition"
                ) { locked ->
                    if (locked) {
                        val tokens = LocalUxjlTokens.current
                        val view = LocalView.current
                        val unlockInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .arcAmbientCanvas(tokens),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Text(
                                    text = "Echo 已锁定",
                                    color = tokens.textPrimary,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = EchoBrandFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lockErrorHint ?: "通知归档与聊天记录已受隐私锁保护",
                                    color = tokens.textMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Surface(
                                    onClick = {
                                        EchoHaptics.tick(view)
                                        promptBiometricUnlock()
                                    },
                                    interactionSource = unlockInteraction,
                                    color = tokens.textPrimary,
                                    shape = echoG2Shape(tokens.navPillCorner),
                                    modifier = Modifier.echoGelPress(unlockInteraction)
                                ) {
                                    Text(
                                        text = "验证指纹 / 面容解锁",
                                        color = tokens.bgSurface,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        MainScreen(
                            viewModel = vm,
                            windowSizeClass = windowSizeClass,
                            hasListenerPermission = listenerGranted
                        )
                    }
                }
            }
        }
    }

    private fun setLockedState(locked: Boolean) {
        isLocked = locked
        if (!locked) {
            lockErrorHint = null
        }
        updateWindowSecureFlag(locked)
    }

    private fun updateWindowSecureFlag(locked: Boolean) {
        if (locked) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun applyImmersiveEdgeToEdge(isDarkTheme: Boolean) {
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val systemDark = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val flags = EchoFeatureConfig.current(this)
        val effectiveTheme = EchoUiTheme.resolveEffectiveTheme(
            selectedKey = flags.uiThemeKey,
            followSystemDark = flags.followSystemDark,
            isSystemDark = systemDark
        )
        applyImmersiveEdgeToEdge(isDarkTheme = effectiveTheme == EchoUiTheme.ECHO_2022)
    }

    override fun onResume() {
        super.onResume()
        listenerGranted = isNotificationServiceEnabled()
        if (lastBackgroundAtMs > 0L && (SystemClock.elapsedRealtime() - lastBackgroundAtMs) > 30_000L) {
            if (shouldRequireLock() && !isLocked) {
                setLockedState(true)
                promptBiometricUnlock()
            }
        }
        if (!isLocked) {
            updateWindowSecureFlag(false)
        }
        lastBackgroundAtMs = 0L
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundAtMs = SystemClock.elapsedRealtime()
        val flags = EchoFeatureConfig.current(this)
        if (flags.enableBiometricLock && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (listenerGranted) {
            EchoIconManager.applyIfNeeded(this, flags)
        }
    }

    private var isPromptShowing = false

    private fun shouldRequireLock(): Boolean {
        if (!EchoFeatureConfig.current(this).enableBiometricLock) return false
        val bm = BiometricManager.from(this)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            bm.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS ||
                (km?.isDeviceSecure == true)
        }
    }

    private fun promptBiometricUnlock() {
        if (isPromptShowing) return
        if (!shouldRequireLock()) {
            setLockedState(false)
            return
        }
        lockErrorHint = null
        isPromptShowing = true
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isPromptShowing = false
                    window.decorView.let { EchoHaptics.confirm(it) }
                    setLockedState(false)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    isPromptShowing = false
                    window.decorView.let { EchoHaptics.reject(it) }
                    if ((errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                            errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL ||
                            errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT) && !shouldRequireLock()
                    ) {
                        setLockedState(false)
                        return
                    }
                    setLockedState(true)
                    lockErrorHint = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_TIMEOUT -> "验证已取消，点按下方按钮重试"
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> "验证失败次数过多，请稍后再试或使用锁屏密码"
                        else -> "验证未完成，请点按下方按钮重试"
                    }
                }
            }
        )
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("解锁 Echo 回声")
            .setSubtitle("验证指纹、面容或锁屏密码以查看通知历史")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        try {
            prompt.authenticate(builder.build())
        } catch (_: Throwable) {
            isPromptShowing = false
            setLockedState(true)
            lockErrorHint = "暂时无法调起系统验证，请重试"
        }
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
