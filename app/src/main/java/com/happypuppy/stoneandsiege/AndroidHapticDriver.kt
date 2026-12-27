package com.happypuppy.stoneandsiege

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AndroidHapticDriver(private val context: Context) : HapticDriver {
    override fun pulse(style: HapticStyle) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            val (ms, amp) = when (style) {
                HapticStyle.LIGHT -> 14L to 70
                HapticStyle.MEDIUM -> 24L to 130
                HapticStyle.HEAVY -> 40L to 210
            }
            vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
        } catch (_: Exception) {
            // Safe ignore if vibration unavailable
        }
    }
}
