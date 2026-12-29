package com.masterkbm.tv.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.masterkbm.tv.MasterKbmApp
import com.masterkbm.tv.model.AppSettings
import com.masterkbm.tv.model.MouseButtonType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * System-wide AccessibilityService intercepting USB/Bluetooth keyboard and mouse-button key events.
 * Requires canRequestFilterKeyEvents="true" and user enablement in Android TV Accessibility Settings.
 */
class KeyInterceptorService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var currentSettings = AppSettings()

    private val stateMachine = KeyShortcutStateMachine(longPressBackspaceMs = 600L)

    private val backspaceLongPressRunnable = Runnable {
        val decision = stateMachine.onBackspaceLongPressTimerFired()
        if (decision is KeyShortcutStateMachine.Decision.TriggerClearAll) {
            ClearAllAppsHelper.trigger(
                service = this,
                showToast = currentSettings.showOsdToasts
            ) { msg ->
                app().liveInputBus.setLastStatusMessage(msg)
                app().liveInputBus.publish(
                    deviceType = "Keyboard",
                    eventName = "BACKSPACE (Long >= ${currentSettings.longPressBackspaceMs}ms)",
                    keyCode = KeyEvent.KEYCODE_DEL,
                    actionLabel = msg,
                    consumed = true
                )
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        app().liveInputBus.setServiceConnected(true)
        app().liveInputBus.setLastStatusMessage("Key & Mouse Interceptor active")
        serviceScope.launch {
            app().settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Window state & focus events are used on-demand via rootInActiveWindow.
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacks(backspaceLongPressRunnable)
        stateMachine.reset()
        app().liveInputBus.setLastStatusMessage("Interceptor interrupted by system")
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(backspaceLongPressRunnable)
        stateMachine.reset()
        app().liveInputBus.setServiceConnected(false)
        app().liveInputBus.setLastStatusMessage("Key & Mouse Interceptor disconnected")
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val settings = currentSettings
        val modifiers = formatModifiers(event)
        val keyName = KeyEvent.keyCodeToString(event.keyCode)
        val isMouseSource = (event.source and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE

        // Handle hardware mouse buttons reported as KeyEvents by Android TV / HID drivers.
        val mouseButton = detectMouseButtonFromKeyEvent(event.keyCode, isMouseSource)
        if (mouseButton != null) {
            val mappedAction = settings.actionForMouseButton(mouseButton)
            val consumed = if (event.action == KeyEvent.ACTION_DOWN) {
                MouseGestureHelper.executeAction(this, mappedAction, settings.showOsdToasts)
            } else {
                mappedAction.name != "PASS_THROUGH"
            }
            if (event.action == KeyEvent.ACTION_DOWN) {
                app().liveInputBus.publish(
                    deviceType = "Mouse",
                    eventName = keyName,
                    keyCode = event.keyCode,
                    modifiers = modifiers,
                    mouseButton = mouseButton.label,
                    actionLabel = mappedAction.label,
                    consumed = consumed
                )
            }
            return consumed
        }

        // Only check editable text field when Backspace is pressed to keep overhead near zero.
        val isTextFocused = if (event.keyCode == KeyEvent.KEYCODE_DEL && settings.textInputGuardEnabled) {
            TextInputGuard.isEditableFieldFocused(this)
        } else {
            false
        }

        val decision = stateMachine.processKey(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            isCtrlPressed = event.isCtrlPressed,
            isAltPressed = event.isAltPressed,
            isTextFieldFocused = isTextFocused,
            textInputGuardEnabled = settings.textInputGuardEnabled
        )

        val (consumed, label) = when (decision) {
            KeyShortcutStateMachine.Decision.PassThrough -> false to "Pass through"
            KeyShortcutStateMachine.Decision.ConsumeOnly -> true to "Consumed"
            KeyShortcutStateMachine.Decision.TriggerHome -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                true to "Home (GLOBAL_ACTION_HOME)"
            }
            KeyShortcutStateMachine.Decision.TriggerBack -> {
                mainHandler.removeCallbacks(backspaceLongPressRunnable)
                performGlobalAction(GLOBAL_ACTION_BACK)
                true to "Back (GLOBAL_ACTION_BACK)"
            }
            KeyShortcutStateMachine.Decision.TriggerRecents -> {
                performGlobalAction(GLOBAL_ACTION_RECENTS)
                true to "Recents (Alt tap)"
            }
            KeyShortcutStateMachine.Decision.TriggerClearAll -> {
                true to "Clear All Apps"
            }
            KeyShortcutStateMachine.Decision.ScheduleBackspaceLongPress -> {
                mainHandler.removeCallbacks(backspaceLongPressRunnable)
                mainHandler.postDelayed(backspaceLongPressRunnable, settings.longPressBackspaceMs)
                true to "Backspace down (holding for Clear All)"
            }
            KeyShortcutStateMachine.Decision.CancelBackspaceLongPress -> {
                mainHandler.removeCallbacks(backspaceLongPressRunnable)
                false to "Backspace cancelled"
            }
            is KeyShortcutStateMachine.Decision.SwitchHdmi -> {
                val (_, msg) = TvInputHelper.switchToHdmi(
                    context = this,
                    slot = decision.slot,
                    slotMap = settings.hdmiSlotMap,
                    showToast = settings.showOsdToasts
                )
                app().liveInputBus.setLastStatusMessage(msg)
                true to msg
            }
        }

        if (event.action == KeyEvent.ACTION_DOWN || decision == KeyShortcutStateMachine.Decision.TriggerRecents) {
            app().liveInputBus.publish(
                deviceType = "Keyboard",
                eventName = if (event.action == KeyEvent.ACTION_UP) "$keyName (UP)" else keyName,
                keyCode = event.keyCode,
                modifiers = modifiers,
                actionLabel = if (isTextFocused && event.keyCode == KeyEvent.KEYCODE_DEL) {
                    "Text field active — Backspace passed through"
                } else {
                    label
                },
                consumed = consumed
            )
        }

        return consumed
    }

    private fun detectMouseButtonFromKeyEvent(keyCode: Int, isMouseSource: Boolean): MouseButtonType? {
        return when (keyCode) {
            KeyEvent.KEYCODE_FORWARD -> MouseButtonType.FORWARD_SIDE
            KeyEvent.KEYCODE_BACK -> if (isMouseSource) MouseButtonType.BACK_SIDE else null
            KeyEvent.KEYCODE_BUTTON_B -> if (isMouseSource) MouseButtonType.RIGHT else null
            KeyEvent.KEYCODE_BUTTON_C -> if (isMouseSource) MouseButtonType.MIDDLE else null
            else -> null
        }
    }

    private fun formatModifiers(event: KeyEvent): String {
        val parts = mutableListOf<String>()
        if (event.isCtrlPressed) parts.add("Ctrl")
        if (event.isAltPressed) parts.add("Alt")
        if (event.isShiftPressed) parts.add("Shift")
        if (event.isMetaPressed) parts.add("Meta")
        return parts.joinToString("+")
    }

    private fun app(): MasterKbmApp = application as MasterKbmApp
}
