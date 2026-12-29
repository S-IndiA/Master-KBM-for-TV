package com.masterkbm.tv.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * Handles Long-Backspace -> Clear All Apps:
 * 1) Opens Recents (GLOBAL_ACTION_RECENTS).
 * 2) Attempts to find & click a "Clear all" / "Close all" button in the Recents UI.
 * 3) Falls back gracefully to Recents + safe background process cleanup with an OSD toast
 *    where Android TV OS restricts silent task removal.
 */
object ClearAllAppsHelper {

    private val clearLabels = listOf(
        "clear all",
        "close all",
        "dismiss all",
        "kill all"
    )

    fun trigger(service: AccessibilityService, showToast: Boolean, onResult: (String) -> Unit) {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({
            val clicked = tryClickClearAllButton(service)
            if (clicked) {
                val msg = "Clear All Apps triggered"
                if (showToast) {
                    Toast.makeText(service, msg, Toast.LENGTH_SHORT).show()
                }
                onResult(msg)
            } else {
                val cleaned = runSafeBackgroundCleanup(service)
                val msg = if (cleaned > 0) {
                    "Opened Recents (OS blocked Clear All; trimmed $cleaned bg app(s))"
                } else {
                    "Opened Recents (press Clear All manually — blocked by Android TV OS)"
                }
                if (showToast) {
                    Toast.makeText(service, msg, Toast.LENGTH_LONG).show()
                }
                onResult(msg)
            }
        }, 450L)
    }

    private fun tryClickClearAllButton(service: AccessibilityService): Boolean {
        val root = service.rootInActiveWindow ?: return false
        val target = findClearAllNode(root) ?: return false
        return target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun findClearAllNode(node: AccessibilityNodeInfo, depth: Int = 0): AccessibilityNodeInfo? {
        if (depth > 10) return null
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()

        val matchesLabel = clearLabels.any { label ->
            text.contains(label) || desc.contains(label)
        } || viewId.contains("clear_all") || viewId.contains("dismiss_all")

        if (matchesLabel && node.isClickable) {
            return node
        }
        if (matchesLabel && node.parent?.isClickable == true) {
            return node.parent
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findClearAllNode(child, depth + 1)
            if (found != null) return found
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun runSafeBackgroundCleanup(context: Context): Int {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return 0
            val ownPkg = context.packageName
            val running = am.runningAppProcesses ?: return 0
            var count = 0
            for (proc in running) {
                if (proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND) {
                    for (pkg in proc.pkgList) {
                        if (pkg != ownPkg && !pkg.startsWith("com.android.systemui")) {
                            am.killBackgroundProcesses(pkg)
                            count++
                        }
                    }
                }
            }
            count
        } catch (_: Exception) {
            0
        }
    }
}
