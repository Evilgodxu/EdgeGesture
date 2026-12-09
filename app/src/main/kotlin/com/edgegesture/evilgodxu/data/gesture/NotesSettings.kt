package com.edgegesture.evilgodxu.data.gesture

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

// 【EG-FEATURE 5.3.0-27】临时记事簿：单个持久化文本框，输入即写盘。
// 复用同一个 gestureDataStore，不新建数据库、不申请任何权限。
// 单独一条轻量流且 distinctUntilChanged，避免逐字写盘触发全局设置流、
// 进而让每次输入都重建边缘视图（5.3.0-22 的教训）。
object NotesSettingsKeys {
    val TEXT = stringPreferencesKey("notes_text")
    val WIDTH_DP = intPreferencesKey("notes_width_dp")
    val HEIGHT_DP = intPreferencesKey("notes_height_dp")
    val ANIMATION_SPEED = stringPreferencesKey("notes_animation_speed")

    const val DEFAULT_WIDTH_DP = 300
    const val DEFAULT_HEIGHT_DP = 220
    const val MIN_WIDTH_DP = 200
    const val MAX_WIDTH_DP = 400
    const val MIN_HEIGHT_DP = 120
    const val MAX_HEIGHT_DP = 480
}

data class NotesSettingsState(
    val text: String = "",
    val widthDp: Int = NotesSettingsKeys.DEFAULT_WIDTH_DP,
    val heightDp: Int = NotesSettingsKeys.DEFAULT_HEIGHT_DP,
    val speed: ExpandPanelAnimationSpeed = ExpandPanelAnimationSpeed.NORMAL
)

fun Context.notesSettingsFlow(): Flow<NotesSettingsState> = gestureDataStore.data
    .map { prefs ->
        NotesSettingsState(
            text = prefs[NotesSettingsKeys.TEXT].orEmpty(),
            widthDp = (prefs[NotesSettingsKeys.WIDTH_DP] ?: NotesSettingsKeys.DEFAULT_WIDTH_DP)
                .coerceIn(NotesSettingsKeys.MIN_WIDTH_DP, NotesSettingsKeys.MAX_WIDTH_DP),
            heightDp = (prefs[NotesSettingsKeys.HEIGHT_DP] ?: NotesSettingsKeys.DEFAULT_HEIGHT_DP)
                .coerceIn(NotesSettingsKeys.MIN_HEIGHT_DP, NotesSettingsKeys.MAX_HEIGHT_DP),
            speed = ExpandPanelAnimationSpeed.from(prefs[NotesSettingsKeys.ANIMATION_SPEED])
        )
    }
    .distinctUntilChanged()

// 文本为空时移除键，让「导入配置」能完整还原空记事簿状态
suspend fun Context.saveNotesText(text: String) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        if (text.isEmpty()) prefs.minusAssign(NotesSettingsKeys.TEXT)
        else prefs[NotesSettingsKeys.TEXT] = text
    }
}

suspend fun Context.saveNotesWidthDp(dp: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[NotesSettingsKeys.WIDTH_DP] =
            dp.coerceIn(NotesSettingsKeys.MIN_WIDTH_DP, NotesSettingsKeys.MAX_WIDTH_DP)
    }
}

suspend fun Context.saveNotesHeightDp(dp: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[NotesSettingsKeys.HEIGHT_DP] =
            dp.coerceIn(NotesSettingsKeys.MIN_HEIGHT_DP, NotesSettingsKeys.MAX_HEIGHT_DP)
    }
}

suspend fun Context.saveNotesAnimationSpeed(speed: ExpandPanelAnimationSpeed) =
    withContext(Dispatchers.IO) {
        gestureDataStore.edit { prefs ->
            prefs[NotesSettingsKeys.ANIMATION_SPEED] = speed.value
        }
    }
