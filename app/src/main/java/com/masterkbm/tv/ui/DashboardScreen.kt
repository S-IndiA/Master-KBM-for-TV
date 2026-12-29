package com.masterkbm.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsAccessibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masterkbm.tv.MasterKbmApp
import com.masterkbm.tv.model.AppSettings
import com.masterkbm.tv.model.HdmiInputInfo
import com.masterkbm.tv.model.InputEventRecord
import com.masterkbm.tv.model.MouseButtonAction
import com.masterkbm.tv.model.MouseButtonType
import com.masterkbm.tv.model.ScrollModifierAction
import com.masterkbm.tv.ui.theme.TvAmber
import com.masterkbm.tv.ui.theme.TvBg
import com.masterkbm.tv.ui.theme.TvBorder
import com.masterkbm.tv.ui.theme.TvCyan
import com.masterkbm.tv.ui.theme.TvGreen
import com.masterkbm.tv.ui.theme.TvRed
import com.masterkbm.tv.ui.theme.TvSurface
import com.masterkbm.tv.ui.theme.TvSurfaceElevated
import com.masterkbm.tv.ui.theme.TvTextPrimary
import com.masterkbm.tv.ui.theme.TvTextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    app: MasterKbmApp,
    accessibilityEnabled: Boolean,
    hdmiInputs: List<HdmiInputInfo>,
    localIp: String?,
    adbEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onTestHdmiSlot: (Int, Map<Int, String>, Boolean) -> Pair<Boolean, String>
) {
    val settings by app.settingsRepository.settingsFlow.collectAsState(initial = AppSettings())
    val serviceConnected by app.liveInputBus.serviceConnected.collectAsState()
    val recentEvents by app.liveInputBus.recentEvents.collectAsState()
    val lastStatusMessage by app.liveInputBus.lastStatusMessage.collectAsState()
    val scope = rememberCoroutineScope()

    val isActive = serviceConnected || accessibilityEnabled

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DashboardHeader(
                    isActive = isActive,
                    onRefresh = onRefreshDiagnostics,
                    onResetDefaults = {
                        scope.launch {
                            app.settingsRepository.resetAllToDefaults()
                            app.liveInputBus.setLastStatusMessage("Reset all key & mouse mappings to defaults")
                        }
                    }
                )
            }

            item {
                DefaultKeyCombosCard(
                    hdmiInputs = hdmiInputs,
                    hdmiSlotMap = settings.hdmiSlotMap,
                    settings = settings
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ServiceStatusCard(
                        modifier = Modifier.weight(1.1f),
                        isActive = isActive,
                        serviceConnected = serviceConnected,
                        accessibilityEnabled = accessibilityEnabled,
                        settings = settings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onToggleTextGuard = { enabled ->
                            scope.launch { app.settingsRepository.setTextInputGuardEnabled(enabled) }
                        },
                        onToggleOsdToasts = { enabled ->
                            scope.launch { app.settingsRepository.setShowOsdToasts(enabled) }
                        },
                        onToggleGestureDispatch = { enabled ->
                            scope.launch { app.settingsRepository.setGestureDispatchEnabled(enabled) }
                        }
                    )

                    ConnectionHelperCard(
                        modifier = Modifier.weight(0.9f),
                        localIp = localIp,
                        lastKnownIp = settings.lastKnownTvIp,
                        adbEnabled = adbEnabled,
                        lastStatusMessage = lastStatusMessage
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HdmiRemapperCard(
                        modifier = Modifier.weight(1f),
                        hdmiInputs = hdmiInputs,
                        hdmiSlotMap = settings.hdmiSlotMap,
                        onCycleSlot = { slot ->
                            scope.launch {
                                val nextId = nextHdmiIdForSlot(hdmiInputs, settings.hdmiSlotMap[slot])
                                app.settingsRepository.setHdmiSlot(slot, nextId)
                            }
                        },
                        onTestSlot = { slot ->
                            val (_, msg) = onTestHdmiSlot(slot, settings.hdmiSlotMap, settings.showOsdToasts)
                            app.liveInputBus.setLastStatusMessage(msg)
                        },
                        onResetMap = {
                            scope.launch { app.settingsRepository.clearHdmiSlotMap() }
                        }
                    )

                    MouseMappingCard(
                        modifier = Modifier.weight(1f),
                        settings = settings,
                        onCycleMouseButton = { button ->
                            scope.launch {
                                val current = settings.actionForMouseButton(button)
                                val all = MouseButtonAction.entries
                                val next = all[(all.indexOf(current) + 1) % all.size]
                                app.settingsRepository.setMouseButtonAction(button, next)
                            }
                        },
                        onCycleScrollModifier = {
                            scope.launch {
                                val all = ScrollModifierAction.entries
                                val next = all[(all.indexOf(settings.scrollModifierAction) + 1) % all.size]
                                app.settingsRepository.setScrollModifierAction(next)
                            }
                        }
                    )
                }
            }

            item {
                LiveTesterCard(
                    events = recentEvents,
                    onClear = { app.liveInputBus.clearEvents() }
                )
            }

            item {
                ShortcutsAndLimitationsCard()
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    isActive: Boolean,
    onRefresh: () -> Unit,
    onResetDefaults: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isActive) TvGreen else TvAmber)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isActive) "SERVICE ACTIVE" else "SETUP REQUIRED",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) TvGreen else TvAmber
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Master KBM for TV",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Default keyboard & mouse shortcuts for Home, Apps, and HDMI inputs",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onResetDefaults,
                border = BorderStroke(1.dp, TvAmber.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TvAmber)
            ) {
                Text("Reset Defaults")
            }

            OutlinedButton(
                onClick = onRefresh,
                border = BorderStroke(1.dp, TvBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TvCyan)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh")
            }
        }
    }
}

@Composable
private fun DefaultKeyCombosCard(
    hdmiInputs: List<HdmiInputInfo>,
    hdmiSlotMap: Map<Int, String>,
    settings: AppSettings
) {
    TvCard(
        title = "Default Key Combos — Quick Reference",
        icon = Icons.Default.Keyboard,
        accent = TvCyan
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Column 1: Navigation & Apps
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "HOME, BACK & APPS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TvCyan
                )
                KeyComboRow("Win / Meta", "Home Screen")
                KeyComboRow("Esc", "Back")
                KeyComboRow("Backspace", "Back (short press)")
                KeyComboRow("Hold Backspace", "Clear All Apps (≥600ms)")
                KeyComboRow("Alt (tap)", "Recent Apps")
                KeyComboRow("Alt + Tab", "System App Switcher")
            }

            // Column 2: HDMI Inputs
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "HDMI INPUTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TvAmber
                )
                for (slot in 1..4) {
                    val mappedId = hdmiSlotMap[slot]
                    val resolved = hdmiInputs.firstOrNull { it.id == mappedId }
                        ?: hdmiInputs.getOrNull(slot - 1)
                    val target = resolved?.displayName ?: "HDMI $slot"
                    KeyComboRow("Ctrl + $slot", target, keyColor = TvAmber)
                }
                KeyComboRow("Ctrl + 5..9", "Extra HDMI Ports", keyColor = TvAmber)
            }

            // Column 3: Mouse Buttons & Scroll
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "MOUSE & WHEEL",
                    style = MaterialTheme.typography.labelMedium,
                    color = TvGreen
                )
                KeyComboRow("Left Click", settings.leftClickAction.label, keyColor = TvGreen)
                KeyComboRow("Right Click", settings.rightClickAction.label, keyColor = TvGreen)
                KeyComboRow("Middle Click", settings.middleClickAction.label, keyColor = TvGreen)
                KeyComboRow("Side Back", settings.sideBackAction.label, keyColor = TvGreen)
                KeyComboRow("Side Forward", settings.sideForwardAction.label, keyColor = TvGreen)
                KeyComboRow(
                    "Ctrl + Scroll",
                    when (settings.scrollModifierAction) {
                        ScrollModifierAction.VOLUME -> "Volume Up / Down"
                        ScrollModifierAction.ZOOM_HINT -> "Zoom Hint"
                        ScrollModifierAction.NONE -> "Normal Scroll"
                    },
                    keyColor = TvGreen
                )
            }
        }
    }
}

@Composable
private fun KeyComboRow(
    combo: String,
    action: String,
    keyColor: Color = TvCyan
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurfaceElevated)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(TvBg)
                .border(1.dp, keyColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = combo,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = keyColor
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = action,
            style = MaterialTheme.typography.bodyMedium,
            color = TvTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = TvCyan,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val borderColor = if (isFocused || isHovered) accent else TvBorder

    Surface(
        modifier = modifier
            .border(
                width = if (isFocused || isHovered) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .focusable(interactionSource = interactionSource),
        color = TvSurface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (trailing != null) {
                    trailing()
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ServiceStatusCard(
    modifier: Modifier,
    isActive: Boolean,
    serviceConnected: Boolean,
    accessibilityEnabled: Boolean,
    settings: AppSettings,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleTextGuard: (Boolean) -> Unit,
    onToggleOsdToasts: (Boolean) -> Unit,
    onToggleGestureDispatch: (Boolean) -> Unit
) {
    TvCard(
        title = "Accessibility Service & Guards",
        icon = Icons.Default.SettingsAccessibility,
        modifier = modifier,
        accent = if (isActive) TvGreen else TvAmber
    ) {
        val statusText = when {
            serviceConnected -> "Connected and intercepting events system-wide"
            accessibilityEnabled -> "Enabled in Settings (waiting for service bind)"
            else -> "Disabled — enable Master KBM for TV in Accessibility Settings"
        }
        Text(text = statusText, style = MaterialTheme.typography.bodyMedium, color = if (isActive) TvGreen else TvAmber)
        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onOpenAccessibilitySettings,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) TvSurfaceElevated else TvCyan,
                contentColor = if (isActive) TvTextPrimary else Color(0xFF042F2E)
            )
        ) {
            Text(if (isActive) "Open Accessibility Settings" else "Enable Accessibility Service")
        }

        Spacer(modifier = Modifier.height(12.dp))

        ToggleRow(
            label = "Text Input Guard (skip Backspace while typing)",
            checked = settings.textInputGuardEnabled,
            onCheckedChange = onToggleTextGuard
        )
        ToggleRow(
            label = "On-Screen Toast feedback (HDMI / Clear All)",
            checked = settings.showOsdToasts,
            onCheckedChange = onToggleOsdToasts
        )
        ToggleRow(
            label = "Gesture Dispatch fallback (kill-switch OFF = safe D-pad)",
            checked = settings.gestureDispatchEnabled,
            onCheckedChange = onToggleGestureDispatch
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TvTextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF042F2E),
                checkedTrackColor = TvCyan
            )
        )
    }
}

@Composable
private fun ConnectionHelperCard(
    modifier: Modifier,
    localIp: String?,
    lastKnownIp: String,
    adbEnabled: Boolean,
    lastStatusMessage: String
) {
    val displayIp = localIp ?: lastKnownIp.ifBlank { "Unavailable" }
    TvCard(
        title = "TV Connection Helper (Read-Only)",
        icon = Icons.Default.Wifi,
        modifier = modifier,
        accent = TvCyan
    ) {
        DiagnosticLine("Detected TV IP", localIp ?: "Not detected")
        DiagnosticLine("Last-Used IP", lastKnownIp.ifBlank { "—" })
        DiagnosticLine(
            "ADB Debugging",
            if (adbEnabled) "Enabled (port 5555 or Wireless Pairing)" else "Disabled in Developer Options",
            valueColor = if (adbEnabled) TvGreen else TvAmber
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(TvBg)
                .border(1.dp, TvBorder, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "adb connect $displayIp:5555\nTV_IP=$displayIp ./scripts/deploy_and_push.sh",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = TvCyan,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Last action: $lastStatusMessage",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String, valueColor: Color = TvTextPrimary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun HdmiRemapperCard(
    modifier: Modifier,
    hdmiInputs: List<HdmiInputInfo>,
    hdmiSlotMap: Map<Int, String>,
    onCycleSlot: (Int) -> Unit,
    onTestSlot: (Int) -> Unit,
    onResetMap: () -> Unit
) {
    TvCard(
        title = "HDMI Detector & Ctrl+1..9 Remapper",
        icon = Icons.Default.Cable,
        modifier = modifier,
        accent = TvAmber,
        trailing = {
            OutlinedButton(
                onClick = onResetMap,
                border = BorderStroke(1.dp, TvBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TvTextSecondary)
            ) {
                Text("Reset", fontSize = 11.sp)
            }
        }
    ) {
        if (hdmiInputs.isEmpty()) {
            Text(
                text = "No hardware HDMI ports reported by TvInputManager on this device (expected on emulators or streaming sticks without HDMI-in). Ctrl+1..9 will safely notify if triggered.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Text(
                text = "Detected ${hdmiInputs.size} HDMI input(s). Click a slot to cycle its port assignment:",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (slot in 1..4) {
                val mappedId = hdmiSlotMap[slot]
                val resolved = hdmiInputs.firstOrNull { it.id == mappedId }
                    ?: hdmiInputs.getOrNull(slot - 1)
                val label = when {
                    mappedId != null && resolved != null -> "${resolved.displayName} (pinned)"
                    resolved != null -> "${resolved.displayName} (auto)"
                    else -> "Unassigned"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(TvSurfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ctrl + $slot",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TvAmber
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onCycleSlot(slot) },
                            enabled = hdmiInputs.isNotEmpty(),
                            border = BorderStroke(1.dp, TvBorder)
                        ) {
                            Text("Map", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onTestSlot(slot) },
                            border = BorderStroke(1.dp, TvCyan.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TvCyan)
                        ) {
                            Text("Test", fontSize = 11.sp)
                        }
                    }
                }
            }
            Text(
                text = "Slots Ctrl+5..9 automatically map to additional HDMI ports if present.",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun MouseMappingCard(
    modifier: Modifier,
    settings: AppSettings,
    onCycleMouseButton: (MouseButtonType) -> Unit,
    onCycleScrollModifier: () -> Unit
) {
    TvCard(
        title = "Mouse Button Remapping",
        icon = Icons.Default.Mouse,
        modifier = modifier,
        accent = TvCyan
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MouseButtonType.entries.forEach { button ->
                val action = settings.actionForMouseButton(button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(TvSurfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = button.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(
                        onClick = { onCycleMouseButton(button) },
                        border = BorderStroke(1.dp, TvCyan.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TvCyan)
                    ) {
                        Text(action.label, fontSize = 11.sp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(TvSurfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Scroll Wheel Chord",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextPrimary,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = onCycleScrollModifier,
                    border = BorderStroke(1.dp, TvAmber.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TvAmber)
                ) {
                    Text(settings.scrollModifierAction.label, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun LiveTesterCard(
    events: List<InputEventRecord>,
    onClear: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    TvCard(
        title = "Live Key & Mouse Tester",
        icon = Icons.Default.Keyboard,
        accent = TvCyan,
        trailing = {
            OutlinedButton(
                onClick = onClear,
                border = BorderStroke(1.dp, TvBorder)
            ) {
                Text("Clear", fontSize = 11.sp)
            }
        }
    ) {
        if (events.isEmpty()) {
            Text(
                text = "Press any keyboard shortcut, click a mouse button, or scroll the wheel to inspect live keycodes, modifiers, deltas, and consume status.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                events.take(8).forEach { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(TvBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatter.format(Date(ev.timestampMs)),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TvTextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val detail = buildString {
                            append("[${ev.deviceType}] ")
                            append(ev.eventName)
                            if (ev.keyCode != null) append(" (${ev.keyCode})")
                            if (ev.modifiers.isNotBlank()) append(" • ${ev.modifiers}")
                            if (ev.mouseButton.isNotBlank()) append(" • ${ev.mouseButton}")
                            if (ev.scrollDeltaX != 0f || ev.scrollDeltaY != 0f) {
                                append(" • Δ(${"%.1f".format(ev.scrollDeltaX)}, ${"%.1f".format(ev.scrollDeltaY)})")
                            }
                        }
                        Text(
                            text = detail,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TvTextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (ev.consumed) "CONSUMED • ${ev.actionLabel}" else "PASS • ${ev.actionLabel}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (ev.consumed) TvGreen else TvTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutsAndLimitationsCard() {
    TvCard(
        title = "Android TV OS Notes & Limitations",
        icon = Icons.Default.Keyboard,
        accent = TvAmber
    ) {
        Text(
            text = "• Text Input Guard: Backspace is never hijacked while an editable text box is actively accepting input.\n" +
                "• Mouse OS Notes: Android TV controls system cursor visibility and auto-hide timeout globally; third-party apps (e.g., streaming or games) may ignore hover focus or request relative pointer capture, which AccessibilityService cannot override. Keep Gesture Dispatch OFF if you prefer pure D-pad safety.",
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 19.sp
        )
    }
}

private fun nextHdmiIdForSlot(inputs: List<HdmiInputInfo>, currentId: String?): String? {
    if (inputs.isEmpty()) return null
    val idx = inputs.indexOfFirst { it.id == currentId }
    return when {
        idx == -1 -> inputs.first().id
        idx == inputs.lastIndex -> null
        else -> inputs[idx + 1].id
    }
}
