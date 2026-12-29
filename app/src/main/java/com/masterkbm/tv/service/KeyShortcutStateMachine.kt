package com.masterkbm.tv.service

import android.view.KeyEvent

/**
 * Pure Kotlin state machine for keyboard shortcut decisions.
 * Kept free of Android framework service dependencies so it is unit-testable on the JVM.
 */
class KeyShortcutStateMachine(
    private val longPressBackspaceMs: Long = 600L
) {
    sealed interface Decision {
        data object PassThrough : Decision
        data object ConsumeOnly : Decision
        data object TriggerHome : Decision
        data object TriggerBack : Decision
        data object TriggerRecents : Decision
        data object TriggerClearAll : Decision
        data object ScheduleBackspaceLongPress : Decision
        data object CancelBackspaceLongPress : Decision
        data class SwitchHdmi(val slot: Int) : Decision
    }

    private var altDown = false
    private var chordPressedDuringAlt = false
    private var backspaceDown = false
    private var backspaceLongPressFired = false

    fun onBackspaceLongPressTimerFired(): Decision {
        return if (backspaceDown && !backspaceLongPressFired) {
            backspaceLongPressFired = true
            Decision.TriggerClearAll
        } else {
            Decision.PassThrough
        }
    }

    fun processKey(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        isCtrlPressed: Boolean,
        isAltPressed: Boolean,
        isTextFieldFocused: Boolean,
        textInputGuardEnabled: Boolean
    ): Decision {
        val isMetaKey = keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT
        val isAltKey = keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT

        // Track chords pressed while Alt is held so Alt+Tab (or any Alt+<key>) is never hijacked.
        if (action == KeyEvent.ACTION_DOWN && !isAltKey && (altDown || isAltPressed)) {
            chordPressedDuringAlt = true
        }

        // 1. Windows / Meta key -> Home
        if (isMetaKey) {
            return if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                Decision.TriggerHome
            } else {
                Decision.ConsumeOnly
            }
        }

        // 2. Escape -> Back
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            return if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                Decision.TriggerBack
            } else {
                Decision.ConsumeOnly
            }
        }

        // 3. Alt key tap -> Recent Apps (on ACTION_UP only if no chord key was pressed)
        if (isAltKey) {
            return when (action) {
                KeyEvent.ACTION_DOWN -> {
                    if (repeatCount == 0) {
                        altDown = true
                        chordPressedDuringAlt = false
                    }
                    // Let the OS still see Alt so chords like Alt+Tab function normally.
                    Decision.PassThrough
                }

                KeyEvent.ACTION_UP -> {
                    val shouldOpenRecents = altDown && !chordPressedDuringAlt
                    altDown = false
                    chordPressedDuringAlt = false
                    if (shouldOpenRecents) Decision.TriggerRecents else Decision.PassThrough
                }

                else -> Decision.PassThrough
            }
        }

        // 4. Backspace -> Short press: Back, Long press (>=600ms): Clear All Apps
        //    Guarded when an editable text field is actively accepting text.
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            if (textInputGuardEnabled && isTextFieldFocused && !backspaceDown) {
                return Decision.PassThrough
            }
            return when (action) {
                KeyEvent.ACTION_DOWN -> {
                    if (repeatCount == 0) {
                        backspaceDown = true
                        backspaceLongPressFired = false
                        Decision.ScheduleBackspaceLongPress
                    } else {
                        Decision.ConsumeOnly
                    }
                }

                KeyEvent.ACTION_UP -> {
                    val wasDown = backspaceDown
                    val longFired = backspaceLongPressFired
                    backspaceDown = false
                    backspaceLongPressFired = false
                    if (!wasDown) {
                        Decision.PassThrough
                    } else if (longFired) {
                        Decision.ConsumeOnly
                    } else {
                        Decision.TriggerBack
                    }
                }

                else -> Decision.CancelBackspaceLongPress
            }
        }

        // 5. Ctrl + 1..9 -> Switch HDMI Input
        if (isCtrlPressed && keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9) {
            val slot = keyCode - KeyEvent.KEYCODE_1 + 1
            return if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                Decision.SwitchHdmi(slot)
            } else {
                Decision.ConsumeOnly
            }
        }

        return Decision.PassThrough
    }

    fun reset() {
        altDown = false
        chordPressedDuringAlt = false
        backspaceDown = false
        backspaceLongPressFired = false
    }

    fun longPressThresholdMs(): Long = longPressBackspaceMs
}
