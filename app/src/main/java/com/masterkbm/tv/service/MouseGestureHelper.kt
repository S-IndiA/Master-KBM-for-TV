package com.masterkbm.tv.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.media.AudioManager
import android.view.KeyEvent
import android.widget.Toast
import com.masterkbm.tv.model.MouseButtonAction

/**
 * Executes remapped mouse button actions and optional AccessibilityService gesture dispatch.
 */
object MouseGestureHelper {

    fun executeAction(
        service: AccessibilityService,
        action: MouseButtonAction,
        showToast: Boolean
    ): Boolean {
        val audioManager = service.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return when (action) {
            MouseButtonAction.PASS_THROUGH -> false
            MouseButtonAction.DISABLED -> true
            MouseButtonAction.BACK -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                true
            }
            MouseButtonAction.HOME -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                true
            }
            MouseButtonAction.RECENTS -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                true
            }
            MouseButtonAction.MENU -> {
                if (showToast) {
                    Toast.makeText(service, "Menu action requested", Toast.LENGTH_SHORT).show()
                }
                true
            }
            MouseButtonAction.PLAY_PAUSE -> {
                audioManager?.dispatchMediaKeyEvent(
                    KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                )
                audioManager?.dispatchMediaKeyEvent(
                    KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                )
                true
            }
            MouseButtonAction.MUTE -> {
                audioManager?.adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
                true
            }
            MouseButtonAction.VOLUME_UP -> {
                audioManager?.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                true
            }
            MouseButtonAction.VOLUME_DOWN -> {
                audioManager?.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                true
            }
        }
    }

    fun dispatchTap(
        service: AccessibilityService,
        x: Float,
        y: Float,
        durationMs: Long = 40L
    ): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return service.dispatchGesture(gesture, null, null)
    }

    fun dispatchSwipe(
        service: AccessibilityService,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 160L
    ): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return service.dispatchGesture(gesture, null, null)
    }
}
