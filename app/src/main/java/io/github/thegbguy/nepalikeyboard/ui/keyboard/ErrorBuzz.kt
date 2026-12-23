package io.github.thegbguy.nepalikeyboard.ui.keyboard

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Two short buzzes for a failed voice attempt. Goes to the vibrator directly rather than through
 * haptic feedback, which the phone drops when its touch vibration is off: this one reports a
 * problem to someone who may not be looking, so it isn't touch feedback.
 */
fun errorBuzz(context: Context) {
    val vibrator = context.getSystemService(Vibrator::class.java) ?: return
    val pattern = longArrayOf(0, 60, 90, 60)
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> vibrator.vibrate(
            VibrationEffect.createWaveform(pattern, -1),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ACCESSIBILITY)
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        else -> @Suppress("DEPRECATION") vibrator.vibrate(pattern, -1)
    }
}
