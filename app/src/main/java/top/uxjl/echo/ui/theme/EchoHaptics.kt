package top.uxjl.echo.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Three-tier semantic haptic orchestration engine for Echo:
 * - L1 (API 30–34): Semantic HapticFeedbackConstants replacing monotonous CLOCK_TICK
 * - L2 (API 30+): VibrationEffect.Composition primitives gated by areAllPrimitivesSupported
 *   (>= 50ms inter-primitive gap, >= 1.4x intensity contrast)
 * - L3 (API 36): BasicEnvelopeBuilder continuous waveform envelopes gated by areEnvelopeEffectsSupported
 */
object EchoHaptics {
    @Volatile
    private var cachedCompositionSupport: Boolean? = null

    @Volatile
    private var cachedEnvelopeSupport: Boolean? = null

    private fun resolveVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun supportsMercuryComposition(vibrator: Vibrator?): Boolean {
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        cachedCompositionSupport?.let { return it }
        val supported = runCatching {
            vibrator.hasVibrator() && vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_TICK
            )
        }.getOrDefault(false)
        cachedCompositionSupport = supported
        return supported
    }

    private fun supportsEnvelope(vibrator: Vibrator?): Boolean {
        if (vibrator == null || Build.VERSION.SDK_INT < 36) return false
        cachedEnvelopeSupport?.let { return it }
        val supported = runCatching {
            vibrator.hasVibrator() && vibrator.areEnvelopeEffectsSupported()
        }.getOrDefault(false)
        cachedEnvelopeSupport = supported
        return supported
    }

    /** Crisp detent / tab / boundary tick. */
    fun tick(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Subtle continuous scrub micro-tick (10% slider notches). */
    fun microTick(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Differentiated switch ON vs OFF feel. */
    fun toggle(view: View, checked: Boolean) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (checked) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Crossing or retreating across a swipe-action threshold. */
    fun threshold(view: View, activated: Boolean) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (activated) {
                HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
            } else {
                HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE
            }
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Long-press / lens drag pick-up feel. */
    fun dragStart(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.DRAG_START
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    /** Positive save / copy / success confirmation. */
    fun confirm(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Error / warning / blocked action rejection. */
    fun reject(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    /** Echo 2024 liquid mercury droplet fusion / pill lock-in. */
    fun mercuryFuse(view: View) {
        val vibrator = resolveVibrator(view.context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsMercuryComposition(vibrator)) {
            val played = runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f, 55)
                    .compose()
                vibrator!!.vibrate(effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        tick(view)
    }

    /** Echo 2024 liquid mercury surface-tension snap-apart / refresh break. */
    fun mercurySplit(view: View) {
        val vibrator = resolveVibrator(view.context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsMercuryComposition(vibrator)) {
            val played = runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f, 50)
                    .compose()
                vibrator!!.vibrate(effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        threshold(view, activated = true)
    }

    /** API 36 continuous envelope bounce for rubber-band overscroll endpoints. */
    fun rubberBandBounce(view: View, intensity: Float = 0.65f) {
        val clamped = intensity.coerceIn(0.20f, 1.0f)
        val vibrator = resolveVibrator(view.context)
        if (Build.VERSION.SDK_INT >= 36 && supportsEnvelope(vibrator)) {
            val played = runCatching {
                val effect = VibrationEffect.BasicEnvelopeBuilder()
                    .setInitialSharpness(0.35f)
                    .addControlPoint(clamped * 0.55f, 0.45f, 18L)
                    .addControlPoint(clamped, 0.75f, 22L)
                    .addControlPoint(0.0f, 0.25f, 34L)
                    .build()
                vibrator!!.vibrate(effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        tick(view)
    }
}
