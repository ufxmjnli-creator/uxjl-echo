package top.uxjl.echo.util

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import java.util.Locale

object VoiceAnnouncer {
    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var ready = false

    private val initLock = Any()

    fun speakIfEligible(
        context: Context,
        headsetOnly: Boolean,
        appName: String,
        title: String,
        content: String
    ) {
        if (headsetOnly && !isHeadsetOrBluetoothConnected(context)) return

        val spoken = buildString {
            append(appName)
            if (title.isNotBlank() && title != appName) {
                append("，")
                append(title.take(24))
            }
            if (content.isNotBlank()) {
                append("，")
                append(content.take(72))
            }
        }
        if (spoken.isBlank()) return

        ensureInit(context.applicationContext) { engine ->
            try {
                engine.speak(spoken, TextToSpeech.QUEUE_ADD, null, "echo_${System.currentTimeMillis()}")
            } catch (_: Throwable) {
            }
        }
    }

    private fun isHeadsetOrBluetoothConnected(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            devices.any { dev ->
                when (dev.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> true
                    else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun ensureInit(appContext: Context, onReady: (TextToSpeech) -> Unit) {
        val current = tts
        if (current != null && ready) {
            onReady(current)
            return
        }
        synchronized(initLock) {
            val existing = tts
            if (existing != null && ready) {
                onReady(existing)
                return
            }
            if (existing == null) {
                lateinit var created: TextToSpeech
                created = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val res = created.setLanguage(Locale.CHINESE)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            created.setLanguage(Locale.getDefault())
                        }
                        ready = true
                        onReady(created)
                    }
                }
                tts = created
            }
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ready = false
    }
}
