package com.masterkbm.tv.model

enum class MouseButtonAction(val label: String) {
    PASS_THROUGH("Pass through"),
    BACK("Back"),
    HOME("Home"),
    RECENTS("Recents"),
    MENU("Menu"),
    PLAY_PAUSE("Play / Pause"),
    MUTE("Mute"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    DISABLED("Ignore");

    companion object {
        fun fromName(name: String?, default: MouseButtonAction): MouseButtonAction {
            return entries.firstOrNull { it.name == name } ?: default
        }
    }
}

enum class ScrollModifierAction(val label: String) {
    NONE("Normal scroll"),
    VOLUME("Ctrl + Scroll = Volume"),
    ZOOM_HINT("Ctrl + Scroll = Zoom notice");

    companion object {
        fun fromName(name: String?, default: ScrollModifierAction): ScrollModifierAction {
            return entries.firstOrNull { it.name == name } ?: default
        }
    }
}

enum class MouseButtonType(val label: String) {
    LEFT("Left Click"),
    RIGHT("Right Click"),
    MIDDLE("Middle Click"),
    BACK_SIDE("Side Back"),
    FORWARD_SIDE("Side Forward")
}

data class HdmiInputInfo(
    val id: String,
    val displayName: String,
    val portNumber: Int?,
    val isPassthrough: Boolean = true
)

data class AppSettings(
    /** Maps Ctrl+1..9 slot index (1..9) to TvInputInfo.id. */
    val hdmiSlotMap: Map<Int, String> = emptyMap(),
    val leftClickAction: MouseButtonAction = MouseButtonAction.PASS_THROUGH,
    val rightClickAction: MouseButtonAction = MouseButtonAction.BACK,
    val middleClickAction: MouseButtonAction = MouseButtonAction.HOME,
    val sideBackAction: MouseButtonAction = MouseButtonAction.BACK,
    val sideForwardAction: MouseButtonAction = MouseButtonAction.RECENTS,
    val scrollModifierAction: ScrollModifierAction = ScrollModifierAction.VOLUME,
    /** Kill-switch toggle for dispatchGesture fallback so D-pad users are never trapped. */
    val gestureDispatchEnabled: Boolean = false,
    /** When true, Backspace is not hijacked if an editable text field is actively focused. */
    val textInputGuardEnabled: Boolean = true,
    /** Show on-screen toast feedback for HDMI switches, Clear All, and intercepted shortcuts. */
    val showOsdToasts: Boolean = true,
    /** Long-press threshold for Backspace -> Clear All Apps. */
    val longPressBackspaceMs: Long = 600L,
    /** Optional last-used TV IP remembered for the Connection Helper card. */
    val lastKnownTvIp: String = ""
) {
    fun actionForMouseButton(button: MouseButtonType): MouseButtonAction = when (button) {
        MouseButtonType.LEFT -> leftClickAction
        MouseButtonType.RIGHT -> rightClickAction
        MouseButtonType.MIDDLE -> middleClickAction
        MouseButtonType.BACK_SIDE -> sideBackAction
        MouseButtonType.FORWARD_SIDE -> sideForwardAction
    }
}

data class InputEventRecord(
    val id: Long,
    val timestampMs: Long,
    val deviceType: String,
    val eventName: String,
    val keyCode: Int? = null,
    val modifiers: String = "",
    val mouseButton: String = "",
    val scrollDeltaX: Float = 0f,
    val scrollDeltaY: Float = 0f,
    val actionLabel: String = "",
    val consumed: Boolean = false
)
