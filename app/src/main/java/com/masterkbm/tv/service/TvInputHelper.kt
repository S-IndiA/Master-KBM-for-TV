package com.masterkbm.tv.service

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.widget.Toast
import com.masterkbm.tv.model.HdmiInputInfo

/**
 * Queries hardware HDMI inputs via TvInputManager and launches passthrough URIs.
 * Handles devices with missing TvInputManager or zero HDMI ports gracefully.
 */
object TvInputHelper {

    fun getHdmiInputs(context: Context): List<HdmiInputInfo> {
        val tvInputManager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
            ?: return emptyList()

        return try {
            tvInputManager.tvInputList
                .filter { it.type == TvInputInfo.TYPE_HDMI && !it.isHidden(context) }
                .map { info ->
                    val label = info.loadLabel(context)?.toString()?.trim().orEmpty()
                    val customLabel = info.loadCustomLabel(context)?.toString()?.trim().orEmpty()
                    val port = extractPortNumber(info.id, label, customLabel)
                    val display = when {
                        customLabel.isNotEmpty() -> customLabel
                        label.isNotEmpty() -> label
                        port != null -> "HDMI $port"
                        else -> info.id
                    }
                    HdmiInputInfo(
                        id = info.id,
                        displayName = display,
                        portNumber = port,
                        isPassthrough = info.isPassthroughInput
                    )
                }
                .sortedWith(compareBy<HdmiInputInfo> { it.portNumber ?: Int.MAX_VALUE }.thenBy { it.displayName })
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Resolves the HDMI input for Ctrl+<slot> (1..9).
     * Prefers explicit user remapping in [slotMap]; otherwise falls back to sorted port order.
     */
    fun resolveSlot(
        context: Context,
        slot: Int,
        slotMap: Map<Int, String>
    ): HdmiInputInfo? {
        val inputs = getHdmiInputs(context)
        if (inputs.isEmpty()) return null

        val mappedId = slotMap[slot]
        if (!mappedId.isNullOrBlank()) {
            inputs.firstOrNull { it.id == mappedId }?.let { return it }
        }
        return inputs.getOrNull(slot - 1)
    }

    fun switchToHdmi(
        context: Context,
        slot: Int,
        slotMap: Map<Int, String>,
        showToast: Boolean
    ): Pair<Boolean, String> {
        val target = resolveSlot(context, slot, slotMap)
        if (target == null) {
            val msg = "HDMI slot $slot unavailable (no matching HDMI port detected)"
            if (showToast) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            return false to msg
        }

        return try {
            val uri = TvContract.buildChannelUriForPassthroughInput(target.id)
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
            val msg = "Switched to ${target.displayName} (Ctrl+$slot)"
            if (showToast) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            true to msg
        } catch (e: Exception) {
            val msg = "Cannot switch to ${target.displayName}: ${e.localizedMessage ?: "unsupported by TV"}"
            if (showToast) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            false to msg
        }
    }

    private fun extractPortNumber(id: String, label: String, customLabel: String): Int? {
        val regex = Regex("""HDMI\s*[-_]?\s*(\d+)""", RegexOption.IGNORE_CASE)
        for (candidate in listOf(customLabel, label, id)) {
            val match = regex.find(candidate)
            if (match != null) {
                return match.groupValues[1].toIntOrNull()
            }
        }
        val trailingDigit = Regex("""/(\d+)$""").find(id)
        return trailingDigit?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
}
