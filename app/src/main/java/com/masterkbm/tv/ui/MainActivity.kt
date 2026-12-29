package com.masterkbm.tv.ui

import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.media.AudioManager
import android.content.Context
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.masterkbm.tv.MasterKbmApp
import com.masterkbm.tv.model.HdmiInputInfo
import com.masterkbm.tv.model.ScrollModifierAction
import com.masterkbm.tv.service.TvInputHelper
import com.masterkbm.tv.ui.theme.MasterKbmTvTheme
import com.masterkbm.tv.util.TvDiagnostics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var detectedHdmiInputs by mutableStateOf<List<HdmiInputInfo>>(emptyList())
    private var localIp by mutableStateOf<String?>(null)
    private var adbEnabled by mutableStateOf(false)
    private var accessibilityEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshDiagnostics()

        setContent {
            MasterKbmTvTheme {
                DashboardScreen(
                    app = application as MasterKbmApp,
                    accessibilityEnabled = accessibilityEnabled,
                    hdmiInputs = detectedHdmiInputs,
                    localIp = localIp,
                    adbEnabled = adbEnabled,
                    onOpenAccessibilitySettings = { openAccessibilitySettings() },
                    onRefreshDiagnostics = { refreshDiagnostics() },
                    onTestHdmiSlot = { slot, map, showToast ->
                        TvInputHelper.switchToHdmi(this, slot, map, showToast)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDiagnostics()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val app = application as MasterKbmApp
        when (event.actionMasked) {
            MotionEvent.ACTION_SCROLL -> {
                val scrollY = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                val scrollX = event.getAxisValue(MotionEvent.AXIS_HSCROLL)
                val isCtrl = (event.metaState and KeyEvent.META_CTRL_ON) != 0

                if (isCtrl && scrollY != 0f) {
                    lifecycleScope.launch {
                        val settings = app.settingsRepository.settingsFlow.first()
                        when (settings.scrollModifierAction) {
                            ScrollModifierAction.VOLUME -> {
                                val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                val dir = if (scrollY > 0f) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                                audio?.adjustVolume(dir, AudioManager.FLAG_SHOW_UI)
                            }
                            ScrollModifierAction.ZOOM_HINT -> {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Ctrl+Scroll zoom hint (${if (scrollY > 0) "+" else "-"})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            ScrollModifierAction.NONE -> Unit
                        }
                    }
                }

                app.liveInputBus.publish(
                    deviceType = "Mouse",
                    eventName = "ACTION_SCROLL",
                    modifiers = if (isCtrl) "Ctrl" else "",
                    scrollDeltaX = scrollX,
                    scrollDeltaY = scrollY,
                    actionLabel = if (isCtrl) "Ctrl+Scroll" else "Wheel scroll",
                    consumed = isCtrl
                )
            }

            MotionEvent.ACTION_BUTTON_PRESS -> {
                val btnLabel = when (event.actionButton) {
                    MotionEvent.BUTTON_PRIMARY -> "Left Click"
                    MotionEvent.BUTTON_SECONDARY -> "Right Click"
                    MotionEvent.BUTTON_TERTIARY -> "Middle Click"
                    MotionEvent.BUTTON_BACK -> "Side Back"
                    MotionEvent.BUTTON_FORWARD -> "Side Forward"
                    else -> "Button ${event.actionButton}"
                }
                app.liveInputBus.publish(
                    deviceType = "Mouse",
                    eventName = "BUTTON_PRESS",
                    mouseButton = btnLabel,
                    actionLabel = "Detected in Live Tester",
                    consumed = false
                )
            }
        }
        return super.onGenericMotionEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val app = application as MasterKbmApp
        if (event.action == KeyEvent.ACTION_DOWN) {
            val mods = buildList {
                if (event.isCtrlPressed) add("Ctrl")
                if (event.isAltPressed) add("Alt")
                if (event.isShiftPressed) add("Shift")
                if (event.isMetaPressed) add("Meta")
            }.joinToString("+")

            app.liveInputBus.publish(
                deviceType = "Keyboard (UI)",
                eventName = KeyEvent.keyCodeToString(event.keyCode),
                keyCode = event.keyCode,
                modifiers = mods,
                actionLabel = "Received by dashboard",
                consumed = false
            )
        }
        return super.dispatchKeyEvent(event)
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Unable to open Accessibility Settings directly on this TV ROM.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun refreshDiagnostics() {
        accessibilityEnabled = TvDiagnostics.isAccessibilityServiceEnabled(this)
        detectedHdmiInputs = TvInputHelper.getHdmiInputs(this)
        adbEnabled = TvDiagnostics.isAdbWirelessEnabled(this)
        val detected = TvDiagnostics.getLocalIpv4Address()
        localIp = detected
        if (!detected.isNullOrBlank()) {
            val app = application as MasterKbmApp
            lifecycleScope.launch {
                app.settingsRepository.setLastKnownTvIp(detected)
            }
        }
    }
}
