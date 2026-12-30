package top.uxjl.echo.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Three-tier semantic haptic orchestration engine for Echo:
 * - L1 (API 30–34): Semantic HapticFeedbackConstants replacing monotonous CLOCK_TICK
 * - L2 (API 30/31+): VibrationEffect.Composition primitives gated by strict API level
 *   (PRIMITIVE_LOW_TICK / PRIMITIVE_THUD require API 31+) and areAllPrimitivesSupported
 * - L3 (API 36): BasicEnvelopeBuilder continuous waveform envelopes gated by areEnvelopeEffectsSupported
 */
object EchoHaptics {
    @Volatile
    private var cachedVibrator: Vibrator? = null

    @Volatile
    private var cachedCompositionSupport: Boolean? = null

    @Volatile
    private var cachedEnvelopeSupport: Boolean? = null

    private val primitiveSupportCache = java.util.concurrent.ConcurrentHashMap<Int, Boolean>()

    private fun resolveVibrator(context: Context): Vibrator? {
        cachedVibrator?.let { return it }
        val appCtx = context.applicationContext ?: context
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
        if (resolved != null) {
            cachedVibrator = resolved
        }
        return resolved
    }

    private fun vibrateTouch(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vibrator.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect)
        }
    }

    private fun supportsMercuryComposition(vibrator: Vibrator?): Boolean {
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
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

    private fun playSinglePrimitive(view: View, primitiveId: Int, scale: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val vibrator = resolveVibrator(view.context) ?: return false
        val supported = primitiveSupportCache.getOrPut(primitiveId) {
            runCatching {
                vibrator.hasVibrator() && vibrator.areAllPrimitivesSupported(primitiveId)
            }.getOrDefault(false)
        }
        if (!supported) return false
        return runCatching {
            val effect = VibrationEffect.startComposition()
                .addPrimitive(primitiveId, scale.coerceIn(0.15f, 1f), 0)
                .compose()
            vibrateTouch(vibrator, effect)
            true
        }.getOrDefault(false)
    }

    /** Crisp detent / tab / boundary tick. */
    fun tick(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
            return
        }
        if (playSinglePrimitive(view, VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Subtle continuous scrub micro-tick (10% slider notches). */
    fun microTick(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
            return
        }
        if (playSinglePrimitive(view, VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f)) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Differentiated switch ON vs OFF feel. */
    fun toggle(view: View, checked: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(
                if (checked) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
            )
            return
        }
        val prim = when {
            checked -> VibrationEffect.Composition.PRIMITIVE_CLICK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            else -> VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val scale = if (checked) 0.78f else 0.45f
        if (playSinglePrimitive(view, prim, scale)) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Crossing or retreating across a swipe-action threshold. */
    fun threshold(view: View, activated: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(
                if (activated) {
                    HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                } else {
                    HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE
                }
            )
            return
        }
        val prim = if (activated) VibrationEffect.Composition.PRIMITIVE_CLICK else VibrationEffect.Composition.PRIMITIVE_TICK
        val scale = if (activated) 0.70f else 0.40f
        if (playSinglePrimitive(view, prim, scale)) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Long-press / lens drag pick-up feel. */
    fun dragStart(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(HapticFeedbackConstants.DRAG_START)
            return
        }
        val prim = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && playSinglePrimitive(view, prim, 0.72f)) return
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    /** Echo 2024 liquid mercury droplet fusion / pill lock-in (API 31+ primitives). */
    fun mercuryFuse(view: View) {
        val vibrator = resolveVibrator(view.context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsMercuryComposition(vibrator)) {
            val played = runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f, 55)
                    .compose()
                vibrateTouch(vibrator!!, effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        tick(view)
    }

    /** Echo 2024 liquid mercury surface-tension snap-apart / refresh break (API 31+ primitives). */
    fun mercurySplit(view: View) {
        val vibrator = resolveVibrator(view.context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsMercuryComposition(vibrator)) {
            val played = runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f, 50)
                    .compose()
                vibrateTouch(vibrator!!, effect)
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
                vibrateTouch(vibrator!!, effect)
                true
            }.getOrDefault(false)
            if (played) return
        }
        tick(view)
    }
}
