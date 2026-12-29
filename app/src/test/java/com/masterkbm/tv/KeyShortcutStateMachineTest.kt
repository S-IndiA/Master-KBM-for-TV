package com.masterkbm.tv

import android.view.KeyEvent
import com.masterkbm.tv.service.KeyShortcutStateMachine
import com.masterkbm.tv.service.KeyShortcutStateMachine.Decision
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyShortcutStateMachineTest {

    @Test
    fun metaKeyTriggersHomeOnFirstDown() {
        val sm = KeyShortcutStateMachine()
        val down = sm.processKey(
            keyCode = KeyEvent.KEYCODE_META_LEFT,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.TriggerHome, down)

        val repeat = sm.processKey(
            keyCode = KeyEvent.KEYCODE_META_LEFT,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 1,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.ConsumeOnly, repeat)
    }

    @Test
    fun escapeTriggersBack() {
        val sm = KeyShortcutStateMachine()
        val decision = sm.processKey(
            keyCode = KeyEvent.KEYCODE_ESCAPE,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.TriggerBack, decision)
    }

    @Test
    fun backspaceShortPressTriggersBackOnUp() {
        val sm = KeyShortcutStateMachine()
        val down = sm.processKey(
            keyCode = KeyEvent.KEYCODE_DEL,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.ScheduleBackspaceLongPress, down)

        val up = sm.processKey(
            keyCode = KeyEvent.KEYCODE_DEL,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.TriggerBack, up)
    }

    @Test
    fun backspaceLongPressTriggersClearAllAndSuppressesBackOnUp() {
        val sm = KeyShortcutStateMachine()
        sm.processKey(
            keyCode = KeyEvent.KEYCODE_DEL,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )

        val timer = sm.onBackspaceLongPressTimerFired()
        assertEquals(Decision.TriggerClearAll, timer)

        val up = sm.processKey(
            keyCode = KeyEvent.KEYCODE_DEL,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = false,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.ConsumeOnly, up)
    }

    @Test
    fun backspacePassesThroughWhenTextFieldFocused() {
        val sm = KeyShortcutStateMachine()
        val down = sm.processKey(
            keyCode = KeyEvent.KEYCODE_DEL,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            isCtrlPressed = false,
            isAltPressed = false,
            isTextFieldFocused = true,
            textInputGuardEnabled = true
        )
        assertEquals(Decision.PassThrough, down)
    }

    @Test
    fun altTapTriggersRecentsButAltTabDoesNot() {
        val sm = KeyShortcutStateMachine()

        // Pure Alt tap
        assertEquals(
            Decision.PassThrough,
            sm.processKey(KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.ACTION_DOWN, 0, false, true, false, true)
        )
        assertEquals(
            Decision.TriggerRecents,
            sm.processKey(KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.ACTION_UP, 0, false, false, false, true)
        )

        // Alt + Tab chord must NOT trigger Recents
        assertEquals(
            Decision.PassThrough,
            sm.processKey(KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.ACTION_DOWN, 0, false, true, false, true)
        )
        assertEquals(
            Decision.PassThrough,
            sm.processKey(KeyEvent.KEYCODE_TAB, KeyEvent.ACTION_DOWN, 0, false, true, false, true)
        )
        assertEquals(
            Decision.PassThrough,
            sm.processKey(KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.ACTION_UP, 0, false, false, false, true)
        )
    }

    @Test
    fun ctrlNumberSwitchesHdmiSlot() {
        val sm = KeyShortcutStateMachine()
        assertEquals(
            Decision.SwitchHdmi(1),
            sm.processKey(KeyEvent.KEYCODE_1, KeyEvent.ACTION_DOWN, 0, true, false, false, true)
        )
        assertEquals(
            Decision.SwitchHdmi(4),
            sm.processKey(KeyEvent.KEYCODE_4, KeyEvent.ACTION_DOWN, 0, true, false, false, true)
        )
        assertEquals(
            Decision.SwitchHdmi(9),
            sm.processKey(KeyEvent.KEYCODE_9, KeyEvent.ACTION_DOWN, 0, true, false, false, true)
        )
    }
}
