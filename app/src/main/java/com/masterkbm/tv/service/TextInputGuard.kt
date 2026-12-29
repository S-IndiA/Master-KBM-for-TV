package com.masterkbm.tv.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Best-effort guard that prevents hijacking Backspace while an editable text field
 * or input box is actively focused on screen.
 */
object TextInputGuard {

    private val editableClassHints = listOf(
        "EditText",
        "AutoCompleteTextView",
        "MultiAutoCompleteTextView",
        "SearchAutoComplete",
        "TextInputEditText",
        "WebView"
    )

    fun isEditableFieldFocused(service: AccessibilityService): Boolean {
        return try {
            val root = service.rootInActiveWindow ?: return false
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                ?: findFocusedNode(root)
                ?: return false
            isEditableNode(focused)
        } catch (_: Exception) {
            false
        }
    }

    private fun isEditableNode(node: AccessibilityNodeInfo): Boolean {
        if (node.isEditable) return true
        val className = node.className?.toString().orEmpty()
        if (editableClassHints.any { className.contains(it, ignoreCase = true) }) {
            return true
        }
        return node.inputType != 0
    }

    private fun findFocusedNode(root: AccessibilityNodeInfo, depth: Int = 0): AccessibilityNodeInfo? {
        if (depth > 8) return null
        if (root.isFocused && isEditableNode(root)) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val match = findFocusedNode(child, depth + 1)
            if (match != null) return match
        }
        return null
    }
}
