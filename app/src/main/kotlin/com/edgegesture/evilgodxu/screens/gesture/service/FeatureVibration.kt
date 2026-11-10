package com.edgegesture.evilgodxu.screens.gesture.service

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.VibrationMode
import com.edgegesture.evilgodxu.data.gesture.resolvedVibrationMode

// 【EG-FEATURE 功能层】统一的震动反馈执行入口。
// 随系统设置 → 系统预设触感 EFFECT_TICK（由系统/设备决定强度，并遵循系统触感开关）
// 自定义     → 按用户滑块的 1..255 强度震动，用「振幅 + 时长」两条通道表达强弱。
//
// 修复说明（5.2.2-8）：旧实现只用 createOneShot(固定 50ms, 振幅)。Android 官方
// 触感文档明确：不具振幅控制能力（hasAmplitudeControl() == false）的设备会把所有
// 非零振幅统一升到 100%，因此只调振幅在这些机型上完全无效；即使支持振幅控制，
// 固定 50ms 的一击也很难分辨强弱。现在：
//   1. 支持振幅控制 → 振幅取滑块值，时长随强度缩放；
//   2. 不支持        → 振幅固定为 DEFAULT_AMPLITUDE，改由时长表达强弱（官方建议的
//                      on/off 波形降级），保证滑块在任何机型都有实际效果；
//   3. 设置页滑块松手即试振，强度改动可立刻感知并核对。
// 不传 VibrationAttributes：自定义模式刻意不走系统触感强度缩放，与「随系统」区分。
// 震动只是反馈，任何异常都被吞掉，绝不影响手势动作本身。

/** 强度 1..255 → 震动时长（毫秒）。这条通道在所有机型上都生效。 */
private fun durationForStrength(strength: Int, maxDurationMs: Long): Long {
    val s = strength.coerceIn(1, 255)
    val minMs = (maxDurationMs / 4).coerceAtLeast(10L)
    return minMs + (maxDurationMs - minMs) * (s - 1) / 254
}

private fun customEffect(strength: Int, maxDurationMs: Long, amplitudeControl: Boolean): VibrationEffect {
    val s = strength.coerceIn(1, 255)
    val duration = durationForStrength(s, maxDurationMs)
    return if (amplitudeControl) {
        VibrationEffect.createOneShot(duration, s)
    } else {
        // 无振幅控制：振幅参数会被系统忽略并升到 100%，只能用时长表达强弱
        VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
    }
}

private fun Context.defaultVibrator(): Vibrator? {
    val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        ?: return null
    val vibrator = manager.defaultVibrator
    return vibrator.takeIf { it.hasVibrator() }
}

fun Context.performGestureVibration(settings: GestureSettingsState, durationMs: Long = 50L) {
    if (!settings.vibrationEnabled) return
    try {
        val vibrator = defaultVibrator() ?: return
        val effect = when (settings.resolvedVibrationMode()) {
            VibrationMode.SYSTEM -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            VibrationMode.CUSTOM -> customEffect(
                settings.vibrationStrength,
                durationMs.coerceAtLeast(20L),
                vibrator.hasAmplitudeControl()
            )
        }
        vibrator.vibrate(effect)
    } catch (_: Exception) {
        // no-op: 反馈失败不应中断动作
    }
}

/** 设置页滑块松手时即时试振：与手势反馈共用同一套强度映射，便于当场核对效果。 */
fun Context.previewVibrationStrength(strength: Int) {
    try {
        val vibrator = defaultVibrator() ?: return
        vibrator.vibrate(customEffect(strength, 90L, vibrator.hasAmplitudeControl()))
    } catch (_: Exception) {
        // no-op
    }
}
