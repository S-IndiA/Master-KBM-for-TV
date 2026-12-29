package com.masterkbm.tv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.masterkbm.tv.model.AppSettings
import com.masterkbm.tv.model.MouseButtonAction
import com.masterkbm.tv.model.MouseButtonType
import com.masterkbm.tv.model.ScrollModifierAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.masterKbmDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "master_kbm_tv_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LEFT_CLICK = stringPreferencesKey("mouse_left_click")
        val RIGHT_CLICK = stringPreferencesKey("mouse_right_click")
        val MIDDLE_CLICK = stringPreferencesKey("mouse_middle_click")
        val SIDE_BACK = stringPreferencesKey("mouse_side_back")
        val SIDE_FORWARD = stringPreferencesKey("mouse_side_forward")
        val SCROLL_MODIFIER = stringPreferencesKey("scroll_modifier_action")
        val GESTURE_DISPATCH = booleanPreferencesKey("gesture_dispatch_enabled")
        val TEXT_INPUT_GUARD = booleanPreferencesKey("text_input_guard_enabled")
        val SHOW_OSD_TOASTS = booleanPreferencesKey("show_osd_toasts")
        val LONG_PRESS_BACKSPACE_MS = longPreferencesKey("long_press_backspace_ms")
        val LAST_KNOWN_TV_IP = stringPreferencesKey("last_known_tv_ip")

        fun hdmiSlot(slot: Int) = stringPreferencesKey("hdmi_slot_$slot")
    }

    val settingsFlow: Flow<AppSettings> = context.masterKbmDataStore.data.map { prefs ->
        val hdmiMap = buildMap {
            for (slot in 1..9) {
                val inputId = prefs[Keys.hdmiSlot(slot)]
                if (!inputId.isNullOrBlank()) {
                    put(slot, inputId)
                }
            }
        }
        AppSettings(
            hdmiSlotMap = hdmiMap,
            leftClickAction = MouseButtonAction.fromName(
                prefs[Keys.LEFT_CLICK],
                MouseButtonAction.PASS_THROUGH
            ),
            rightClickAction = MouseButtonAction.fromName(
                prefs[Keys.RIGHT_CLICK],
                MouseButtonAction.BACK
            ),
            middleClickAction = MouseButtonAction.fromName(
                prefs[Keys.MIDDLE_CLICK],
                MouseButtonAction.HOME
            ),
            sideBackAction = MouseButtonAction.fromName(
                prefs[Keys.SIDE_BACK],
                MouseButtonAction.BACK
            ),
            sideForwardAction = MouseButtonAction.fromName(
                prefs[Keys.SIDE_FORWARD],
                MouseButtonAction.RECENTS
            ),
            scrollModifierAction = ScrollModifierAction.fromName(
                prefs[Keys.SCROLL_MODIFIER],
                ScrollModifierAction.VOLUME
            ),
            gestureDispatchEnabled = prefs[Keys.GESTURE_DISPATCH] ?: false,
            textInputGuardEnabled = prefs[Keys.TEXT_INPUT_GUARD] ?: true,
            showOsdToasts = prefs[Keys.SHOW_OSD_TOASTS] ?: true,
            longPressBackspaceMs = prefs[Keys.LONG_PRESS_BACKSPACE_MS] ?: 600L,
            lastKnownTvIp = prefs[Keys.LAST_KNOWN_TV_IP] ?: ""
        )
    }

    suspend fun setHdmiSlot(slot: Int, inputId: String?) {
        require(slot in 1..9) { "HDMI slot must be between 1 and 9" }
        context.masterKbmDataStore.edit { prefs ->
            val key = Keys.hdmiSlot(slot)
            if (inputId.isNullOrBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = inputId
            }
        }
    }

    suspend fun clearHdmiSlotMap() {
        context.masterKbmDataStore.edit { prefs ->
            for (slot in 1..9) {
                prefs.remove(Keys.hdmiSlot(slot))
            }
        }
    }

    suspend fun setMouseButtonAction(button: MouseButtonType, action: MouseButtonAction) {
        context.masterKbmDataStore.edit { prefs ->
            val key = when (button) {
                MouseButtonType.LEFT -> Keys.LEFT_CLICK
                MouseButtonType.RIGHT -> Keys.RIGHT_CLICK
                MouseButtonType.MIDDLE -> Keys.MIDDLE_CLICK
                MouseButtonType.BACK_SIDE -> Keys.SIDE_BACK
                MouseButtonType.FORWARD_SIDE -> Keys.SIDE_FORWARD
            }
            prefs[key] = action.name
        }
    }

    suspend fun setScrollModifierAction(action: ScrollModifierAction) {
        context.masterKbmDataStore.edit { prefs ->
            prefs[Keys.SCROLL_MODIFIER] = action.name
        }
    }

    suspend fun setGestureDispatchEnabled(enabled: Boolean) {
        context.masterKbmDataStore.edit { prefs ->
            prefs[Keys.GESTURE_DISPATCH] = enabled
        }
    }

    suspend fun setTextInputGuardEnabled(enabled: Boolean) {
        context.masterKbmDataStore.edit { prefs ->
            prefs[Keys.TEXT_INPUT_GUARD] = enabled
        }
    }

    suspend fun setShowOsdToasts(enabled: Boolean) {
        context.masterKbmDataStore.edit { prefs ->
            prefs[Keys.SHOW_OSD_TOASTS] = enabled
        }
    }

    suspend fun setLastKnownTvIp(ip: String) {
        context.masterKbmDataStore.edit { prefs ->
            prefs[Keys.LAST_KNOWN_TV_IP] = ip.trim()
        }
    }

    suspend fun resetAllToDefaults() {
        context.masterKbmDataStore.edit { prefs ->
            for (slot in 1..9) {
                prefs.remove(Keys.hdmiSlot(slot))
            }
            prefs[Keys.LEFT_CLICK] = MouseButtonAction.PASS_THROUGH.name
            prefs[Keys.RIGHT_CLICK] = MouseButtonAction.BACK.name
            prefs[Keys.MIDDLE_CLICK] = MouseButtonAction.HOME.name
            prefs[Keys.SIDE_BACK] = MouseButtonAction.BACK.name
            prefs[Keys.SIDE_FORWARD] = MouseButtonAction.RECENTS.name
            prefs[Keys.SCROLL_MODIFIER] = ScrollModifierAction.VOLUME.name
            prefs[Keys.GESTURE_DISPATCH] = false
            prefs[Keys.TEXT_INPUT_GUARD] = true
            prefs[Keys.SHOW_OSD_TOASTS] = true
            prefs[Keys.LONG_PRESS_BACKSPACE_MS] = 600L
        }
    }
}
