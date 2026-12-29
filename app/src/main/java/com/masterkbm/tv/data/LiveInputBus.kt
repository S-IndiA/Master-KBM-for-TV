package com.masterkbm.tv.data

import com.masterkbm.tv.model.InputEventRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

class LiveInputBus {
    private val idCounter = AtomicLong(1L)

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _recentEvents = MutableStateFlow<List<InputEventRecord>>(emptyList())
    val recentEvents: StateFlow<List<InputEventRecord>> = _recentEvents.asStateFlow()

    private val _lastStatusMessage = MutableStateFlow("Waiting for keyboard or mouse input...")
    val lastStatusMessage: StateFlow<String> = _lastStatusMessage.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun setLastStatusMessage(message: String) {
        _lastStatusMessage.value = message
    }

    fun publish(
        deviceType: String,
        eventName: String,
        keyCode: Int? = null,
        modifiers: String = "",
        mouseButton: String = "",
        scrollDeltaX: Float = 0f,
        scrollDeltaY: Float = 0f,
        actionLabel: String = "",
        consumed: Boolean = false
    ) {
        val record = InputEventRecord(
            id = idCounter.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            deviceType = deviceType,
            eventName = eventName,
            keyCode = keyCode,
            modifiers = modifiers,
            mouseButton = mouseButton,
            scrollDeltaX = scrollDeltaX,
            scrollDeltaY = scrollDeltaY,
            actionLabel = actionLabel,
            consumed = consumed
        )
        _recentEvents.update { existing ->
            (listOf(record) + existing).take(MAX_EVENTS)
        }
    }

    fun clearEvents() {
        _recentEvents.value = emptyList()
    }

    companion object {
        private const val MAX_EVENTS = 25
    }
}
