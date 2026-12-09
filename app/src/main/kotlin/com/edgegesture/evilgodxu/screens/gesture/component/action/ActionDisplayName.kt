package com.edgegesture.evilgodxu.screens.gesture.component.action

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureAction

// 获取动作显示名称
@Composable
fun getActionDisplayName(action: GestureAction): String {
    return when (action) {
        GestureAction.NONE -> stringResource(R.string.gesture_action_none)
        GestureAction.HOME -> stringResource(R.string.gesture_action_home)
        GestureAction.RECENT -> stringResource(R.string.gesture_action_recent)
        GestureAction.BACK -> stringResource(R.string.gesture_action_back)
        GestureAction.LAST_APP -> stringResource(R.string.gesture_action_last_app)
        GestureAction.PREVIOUS_TRACK -> stringResource(R.string.gesture_action_previous_track)
        GestureAction.NEXT_TRACK -> stringResource(R.string.gesture_action_next_track)
        GestureAction.FLASHLIGHT -> stringResource(R.string.gesture_action_flashlight)
        GestureAction.VOICE_ASSISTANT -> stringResource(R.string.gesture_action_voice_assistant)
        GestureAction.POWER_MENU -> stringResource(R.string.gesture_action_power_menu)
        GestureAction.LOCK_SCREEN -> stringResource(R.string.gesture_action_lock_screen)
        GestureAction.SCREENSHOT -> stringResource(R.string.gesture_action_screenshot)
        GestureAction.FREEFORM_MODE -> stringResource(R.string.gesture_action_freeform_mode)
        GestureAction.EXPAND_PANEL -> stringResource(R.string.gesture_action_expand_panel)
        GestureAction.ALIPAY_SCAN -> stringResource(R.string.gesture_action_alipay_scan)
        GestureAction.WECHAT_SCAN -> stringResource(R.string.gesture_action_wechat_scan)
        GestureAction.REMIND -> stringResource(R.string.gesture_action_remind)
        GestureAction.LAUNCH_APP -> stringResource(R.string.gesture_action_launch_app)
        // 【EG-FEATURE】Vivid Action Picker 补齐的 8 个系统动作
        GestureAction.MEDIA_PLAY_PAUSE -> stringResource(R.string.gesture_action_media_play_pause)
        GestureAction.NOTIFICATIONS -> stringResource(R.string.gesture_action_notifications)
        GestureAction.QUICK_SETTINGS -> stringResource(R.string.gesture_action_quick_settings)
        GestureAction.TOGGLE_SPLIT_SCREEN -> stringResource(R.string.gesture_action_toggle_split_screen)
        GestureAction.SHOW_VOLUME_CONTROL -> stringResource(R.string.gesture_action_show_volume_control)
        GestureAction.TOGGLE_AUTO_ROTATION -> stringResource(R.string.gesture_action_toggle_auto_rotation)
        GestureAction.CAMERA -> stringResource(R.string.gesture_action_camera)
        GestureAction.INPUT_METHOD_PICKER -> stringResource(R.string.gesture_action_input_method_picker)
        GestureAction.VOICE_CALL_VOLUME -> stringResource(R.string.gesture_action_voice_call_volume)
        GestureAction.NOTIFICATION_VOLUME -> stringResource(R.string.gesture_action_notification_volume)
        GestureAction.SYSTEM_VOLUME -> stringResource(R.string.gesture_action_system_volume)
        GestureAction.MEDIA_VOLUME -> stringResource(R.string.gesture_action_media_volume)
        GestureAction.APP_INFO -> stringResource(R.string.gesture_action_app_info)
        // 【EG-FEATURE】通用快捷方式
        GestureAction.SHORTCUT -> stringResource(R.string.gesture_action_shortcut)
        // 【EG-FEATURE 5.3.0-27】临时记事簿
        GestureAction.NOTES -> stringResource(R.string.gesture_action_notes)
    }
}
