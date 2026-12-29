package top.uxjl.echo.config

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

enum class EchoUiTheme(
    val key: String,
    val label: String
) {
    ECHO_2019("echo_2019", "Echo 2019"),
    ECHO_2022("echo_2022", "Echo 2022"),
    ECHO_2024("echo_2024", "Echo 2024");

    companion object {
        fun fromKey(key: String?): EchoUiTheme =
            entries.firstOrNull { it.key == key } ?: ECHO_2019

        fun availableThemes(sdkInt: Int = Build.VERSION.SDK_INT): List<EchoUiTheme> =
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                listOf(ECHO_2019, ECHO_2022, ECHO_2024)
            } else {
                listOf(ECHO_2019, ECHO_2022)
            }

        fun resolveEffectiveTheme(
            selectedKey: String,
            followSystemDark: Boolean,
            isSystemDark: Boolean,
            sdkInt: Int = Build.VERSION.SDK_INT
        ): EchoUiTheme {
            if (followSystemDark && isSystemDark) return ECHO_2022
            val chosen = fromKey(selectedKey)
            return if (chosen == ECHO_2024 && sdkInt < Build.VERSION_CODES.TIRAMISU) {
                ECHO_2019
            } else {
                chosen
            }
        }
    }
}

data class EchoFeatureFlags(
    val enableActiveRules: Boolean = true,
    val enableAutoCategorize: Boolean = true,
    val enableDirectJump: Boolean = true,
    val tapCardToOpenApp: Boolean = false,
    val enableImageCapture: Boolean = true,
    val enableOtpExtract: Boolean = true,
    val enablePickupExtract: Boolean = true,
    val enableBillExtract: Boolean = true,
    val enableVoiceReadout: Boolean = false,
    val voiceReadoutHeadsetOnly: Boolean = true,
    val enableAutoCopyOtp: Boolean = false,
    val enableAutoDismissOtp: Boolean = false,
    val enableSafetyGuard: Boolean = true,
    val ignoreMediaPlayback: Boolean = true,
    val ignoreSystemStatusNoise: Boolean = true,
    val enableBiometricLock: Boolean = false,
    val enableOnlineRuleSync: Boolean = false,
    val ruleSyncUrl: String = "",
    val dictSyncUrl: String = "",
    val enableWebhook: Boolean = false,
    val webhookUrl: String = "",
    val webhookMethod: String = "POST",
    val webhookOnlyOtp: Boolean = false,
    val retentionDays: Int = 0,
    val selectedIconKey: String = "default",
    val enableHolidayAutoIcon: Boolean = true,
    val uiThemeKey: String = EchoUiTheme.ECHO_2019.key,
    val followSystemDark: Boolean = true,
    // Glass physical optical parameters (default: 光学玻璃 / iOS 27 Regular official kit calibration)
    val glassFrost: Float = 0.44f,          // Blur normalized 0..1 -> 0..24dp (default 10.5dp / iOS 27 Regular)
    val glassTint: Float = 0.48f,           // Surface white veil normalized 0..1 -> 0..75% (default 36% / Regular)
    val glassRefraction: Float = 0.167f,    // Lens displacement amount 0..1 -> 0..72dp (default 12dp)
    val glassLensHeight: Float = 0.094f,    // Lens bevel band width 0..1 -> 4..36dp (default 7dp)
    val glassCardAlpha: Float = 0.88f,      // Feed card opacity 0.45..0.98
    val glassDepthEffect: Boolean = true,   // 3D radial normal bending inside SDF lens
    val glassChromatic: Boolean = false,    // Prism RGB dispersion (off by default in 光学玻璃 for crisp text)
    val glassVibrancy: Boolean = true,      // Backdrop color vibrancy boost
    val glassDarkEdge: Boolean = true,      // iOS 27 3-layer micro-optics: 4% lift + 1dp 8% edge-shade + 0deg 75% rim-light
    val glassExperimentalAdaptive: Boolean = false // Experimental per-frame GPU AGSL adaptive backdrop shader
)

object EchoFeatureConfig {
    private const val PREF_NAME = "echo_feature_flags"
    private const val KEY_ACTIVE_RULES = "enable_active_rules"
    private const val KEY_AUTO_CATEGORIZE = "enable_auto_categorize"
    private const val KEY_DIRECT_JUMP = "enable_direct_jump"
    private const val KEY_TAP_CARD_TO_OPEN_APP = "tap_card_to_open_app"
    private const val KEY_IMAGE_CAPTURE = "enable_image_capture"
    private const val KEY_OTP_EXTRACT = "enable_otp_extract"
    private const val KEY_PICKUP_EXTRACT = "enable_pickup_extract"
    private const val KEY_BILL_EXTRACT = "enable_bill_extract"
    private const val KEY_VOICE_READOUT = "enable_voice_readout"
    private const val KEY_VOICE_HEADSET_ONLY = "voice_readout_headset_only"
    private const val KEY_AUTO_COPY_OTP = "enable_auto_copy_otp"
    private const val KEY_AUTO_DISMISS_OTP = "enable_auto_dismiss_otp"
    private const val KEY_SAFETY_GUARD = "enable_safety_guard"
    private const val KEY_IGNORE_MEDIA = "ignore_media_playback"
    private const val KEY_IGNORE_SYS_NOISE = "ignore_system_status_noise"
    private const val KEY_BIOMETRIC_LOCK = "enable_biometric_lock"
    private const val KEY_ONLINE_RULE_SYNC = "enable_online_rule_sync"
    private const val KEY_RULE_SYNC_URL = "rule_sync_url"
    private const val KEY_DICT_SYNC_URL = "dict_sync_url"
    private const val KEY_WEBHOOK = "enable_webhook"
    private const val KEY_WEBHOOK_URL = "webhook_url"
    private const val KEY_WEBHOOK_METHOD = "webhook_method"
    private const val KEY_WEBHOOK_ONLY_OTP = "webhook_only_otp"
    private const val KEY_RETENTION_DAYS = "retention_days"
    private const val KEY_SELECTED_ICON = "selected_icon_key"
    private const val KEY_HOLIDAY_AUTO_ICON = "enable_holiday_auto_icon"
    private const val KEY_UI_THEME = "ui_theme_key"
    private const val KEY_FOLLOW_SYSTEM_DARK = "follow_system_dark"
    private const val KEY_GLASS_FROST = "glass_frost_v3"
    private const val KEY_GLASS_TINT = "glass_tint_v3"
    private const val KEY_GLASS_REFRACTION = "glass_refraction_v3"
    private const val KEY_GLASS_LENS_HEIGHT = "glass_lens_height_v3"
    private const val KEY_GLASS_CARD_ALPHA = "glass_card_alpha"
    private const val KEY_GLASS_DEPTH = "glass_depth_effect_v2"
    private const val KEY_GLASS_CHROMATIC = "glass_chromatic_v3"
    private const val KEY_GLASS_VIBRANCY = "glass_vibrancy_v2"
    private const val KEY_GLASS_DARK_EDGE = "glass_dark_edge_v1"
    private const val KEY_GLASS_EXP_ADAPTIVE = "glass_exp_adaptive_v1"

    private val _flags = MutableStateFlow(EchoFeatureFlags())
    val flags: StateFlow<EchoFeatureFlags> = _flags.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _flags.value = EchoFeatureFlags(
                enableActiveRules = prefs.getBoolean(KEY_ACTIVE_RULES, true),
                enableAutoCategorize = prefs.getBoolean(KEY_AUTO_CATEGORIZE, true),
                enableDirectJump = prefs.getBoolean(KEY_DIRECT_JUMP, true),
                tapCardToOpenApp = prefs.getBoolean(KEY_TAP_CARD_TO_OPEN_APP, false),
                enableImageCapture = prefs.getBoolean(KEY_IMAGE_CAPTURE, true),
                enableOtpExtract = prefs.getBoolean(KEY_OTP_EXTRACT, true),
                enablePickupExtract = prefs.getBoolean(KEY_PICKUP_EXTRACT, true),
                enableBillExtract = prefs.getBoolean(KEY_BILL_EXTRACT, true),
                enableVoiceReadout = prefs.getBoolean(KEY_VOICE_READOUT, false),
                voiceReadoutHeadsetOnly = prefs.getBoolean(KEY_VOICE_HEADSET_ONLY, true),
                enableAutoCopyOtp = prefs.getBoolean(KEY_AUTO_COPY_OTP, false),
                enableAutoDismissOtp = prefs.getBoolean(KEY_AUTO_DISMISS_OTP, false),
                enableSafetyGuard = prefs.getBoolean(KEY_SAFETY_GUARD, true),
                ignoreMediaPlayback = prefs.getBoolean(KEY_IGNORE_MEDIA, true),
                ignoreSystemStatusNoise = prefs.getBoolean(KEY_IGNORE_SYS_NOISE, true),
                enableBiometricLock = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false),
                enableOnlineRuleSync = prefs.getBoolean(KEY_ONLINE_RULE_SYNC, false),
                ruleSyncUrl = prefs.getString(KEY_RULE_SYNC_URL, "") ?: "",
                dictSyncUrl = prefs.getString(KEY_DICT_SYNC_URL, "") ?: "",
                enableWebhook = prefs.getBoolean(KEY_WEBHOOK, false),
                webhookUrl = prefs.getString(KEY_WEBHOOK_URL, "") ?: "",
                webhookMethod = prefs.getString(KEY_WEBHOOK_METHOD, "POST") ?: "POST",
                webhookOnlyOtp = prefs.getBoolean(KEY_WEBHOOK_ONLY_OTP, false),
                retentionDays = prefs.getInt(KEY_RETENTION_DAYS, 0),
                selectedIconKey = prefs.getString(KEY_SELECTED_ICON, "default") ?: "default",
                enableHolidayAutoIcon = prefs.getBoolean(KEY_HOLIDAY_AUTO_ICON, true),
                uiThemeKey = prefs.getString(KEY_UI_THEME, EchoUiTheme.ECHO_2019.key) ?: EchoUiTheme.ECHO_2019.key,
                followSystemDark = prefs.getBoolean(KEY_FOLLOW_SYSTEM_DARK, true),
                glassFrost = prefs.getFloat(KEY_GLASS_FROST, 0.44f).coerceIn(0f, 1f),
                glassTint = prefs.getFloat(KEY_GLASS_TINT, 0.48f).coerceIn(0f, 1f),
                glassRefraction = prefs.getFloat(KEY_GLASS_REFRACTION, 0.167f).coerceIn(0f, 1f),
                glassLensHeight = prefs.getFloat(KEY_GLASS_LENS_HEIGHT, 0.094f).coerceIn(0f, 1f),
                glassCardAlpha = prefs.getFloat(KEY_GLASS_CARD_ALPHA, 0.88f).coerceIn(0.45f, 0.98f),
                glassDepthEffect = prefs.getBoolean(KEY_GLASS_DEPTH, true),
                glassChromatic = prefs.getBoolean(KEY_GLASS_CHROMATIC, false),
                glassVibrancy = prefs.getBoolean(KEY_GLASS_VIBRANCY, true),
                glassDarkEdge = prefs.getBoolean(KEY_GLASS_DARK_EDGE, true),
                glassExperimentalAdaptive = prefs.getBoolean(KEY_GLASS_EXP_ADAPTIVE, false)
            )
            initialized = true
        }
    }

    fun current(context: Context): EchoFeatureFlags {
        init(context)
        return _flags.value
    }

    fun update(context: Context, transform: (EchoFeatureFlags) -> EchoFeatureFlags) {
        init(context)
        val next = _flags.updateAndGet(transform)
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE_RULES, next.enableActiveRules)
            .putBoolean(KEY_AUTO_CATEGORIZE, next.enableAutoCategorize)
            .putBoolean(KEY_DIRECT_JUMP, next.enableDirectJump)
            .putBoolean(KEY_TAP_CARD_TO_OPEN_APP, next.tapCardToOpenApp)
            .putBoolean(KEY_IMAGE_CAPTURE, next.enableImageCapture)
            .putBoolean(KEY_OTP_EXTRACT, next.enableOtpExtract)
            .putBoolean(KEY_PICKUP_EXTRACT, next.enablePickupExtract)
            .putBoolean(KEY_BILL_EXTRACT, next.enableBillExtract)
            .putBoolean(KEY_VOICE_READOUT, next.enableVoiceReadout)
            .putBoolean(KEY_VOICE_HEADSET_ONLY, next.voiceReadoutHeadsetOnly)
            .putBoolean(KEY_AUTO_COPY_OTP, next.enableAutoCopyOtp)
            .putBoolean(KEY_AUTO_DISMISS_OTP, next.enableAutoDismissOtp)
            .putBoolean(KEY_SAFETY_GUARD, next.enableSafetyGuard)
            .putBoolean(KEY_IGNORE_MEDIA, next.ignoreMediaPlayback)
            .putBoolean(KEY_IGNORE_SYS_NOISE, next.ignoreSystemStatusNoise)
            .putBoolean(KEY_BIOMETRIC_LOCK, next.enableBiometricLock)
            .putBoolean(KEY_ONLINE_RULE_SYNC, next.enableOnlineRuleSync)
            .putString(KEY_RULE_SYNC_URL, next.ruleSyncUrl)
            .putString(KEY_DICT_SYNC_URL, next.dictSyncUrl)
            .putBoolean(KEY_WEBHOOK, next.enableWebhook)
            .putString(KEY_WEBHOOK_URL, next.webhookUrl)
            .putString(KEY_WEBHOOK_METHOD, next.webhookMethod)
            .putBoolean(KEY_WEBHOOK_ONLY_OTP, next.webhookOnlyOtp)
            .putInt(KEY_RETENTION_DAYS, next.retentionDays)
            .putString(KEY_SELECTED_ICON, next.selectedIconKey)
            .putBoolean(KEY_HOLIDAY_AUTO_ICON, next.enableHolidayAutoIcon)
            .putString(KEY_UI_THEME, next.uiThemeKey)
            .putBoolean(KEY_FOLLOW_SYSTEM_DARK, next.followSystemDark)
            .putFloat(KEY_GLASS_FROST, next.glassFrost.coerceIn(0f, 1f))
            .putFloat(KEY_GLASS_TINT, next.glassTint.coerceIn(0f, 1f))
            .putFloat(KEY_GLASS_REFRACTION, next.glassRefraction.coerceIn(0f, 1f))
            .putFloat(KEY_GLASS_LENS_HEIGHT, next.glassLensHeight.coerceIn(0f, 1f))
            .putFloat(KEY_GLASS_CARD_ALPHA, next.glassCardAlpha.coerceIn(0.45f, 0.98f))
            .putBoolean(KEY_GLASS_DEPTH, next.glassDepthEffect)
            .putBoolean(KEY_GLASS_CHROMATIC, next.glassChromatic)
            .putBoolean(KEY_GLASS_VIBRANCY, next.glassVibrancy)
            .putBoolean(KEY_GLASS_DARK_EDGE, next.glassDarkEdge)
            .putBoolean(KEY_GLASS_EXP_ADAPTIVE, next.glassExperimentalAdaptive)
            .apply()
    }
}
