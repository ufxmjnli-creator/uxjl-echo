package top.uxjl.echo.config

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EchoFeatureFlags(
    val enableActiveRules: Boolean = true,
    val enableAutoCategorize: Boolean = true,
    val enableDirectJump: Boolean = true,
    val enableImageCapture: Boolean = true,
    val enableOtpExtract: Boolean = true,
    val enableSafetyGuard: Boolean = true,
    val enableOnlineRuleSync: Boolean = false,
    val ruleSyncUrl: String = "",
    val dictSyncUrl: String = ""
)

object EchoFeatureConfig {
    private const val PREF_NAME = "echo_feature_flags"
    private const val KEY_ACTIVE_RULES = "enable_active_rules"
    private const val KEY_AUTO_CATEGORIZE = "enable_auto_categorize"
    private const val KEY_DIRECT_JUMP = "enable_direct_jump"
    private const val KEY_IMAGE_CAPTURE = "enable_image_capture"
    private const val KEY_OTP_EXTRACT = "enable_otp_extract"
    private const val KEY_SAFETY_GUARD = "enable_safety_guard"
    private const val KEY_ONLINE_RULE_SYNC = "enable_online_rule_sync"
    private const val KEY_RULE_SYNC_URL = "rule_sync_url"
    private const val KEY_DICT_SYNC_URL = "dict_sync_url"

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
                enableImageCapture = prefs.getBoolean(KEY_IMAGE_CAPTURE, true),
                enableOtpExtract = prefs.getBoolean(KEY_OTP_EXTRACT, true),
                enableSafetyGuard = prefs.getBoolean(KEY_SAFETY_GUARD, true),
                enableOnlineRuleSync = prefs.getBoolean(KEY_ONLINE_RULE_SYNC, false),
                ruleSyncUrl = prefs.getString(KEY_RULE_SYNC_URL, "") ?: "",
                dictSyncUrl = prefs.getString(KEY_DICT_SYNC_URL, "") ?: ""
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
        val next = transform(_flags.value)
        _flags.value = next
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE_RULES, next.enableActiveRules)
            .putBoolean(KEY_AUTO_CATEGORIZE, next.enableAutoCategorize)
            .putBoolean(KEY_DIRECT_JUMP, next.enableDirectJump)
            .putBoolean(KEY_IMAGE_CAPTURE, next.enableImageCapture)
            .putBoolean(KEY_OTP_EXTRACT, next.enableOtpExtract)
            .putBoolean(KEY_SAFETY_GUARD, next.enableSafetyGuard)
            .putBoolean(KEY_ONLINE_RULE_SYNC, next.enableOnlineRuleSync)
            .putString(KEY_RULE_SYNC_URL, next.ruleSyncUrl)
            .putString(KEY_DICT_SYNC_URL, next.dictSyncUrl)
            .apply()
    }
}
