package com.masterkbm.tv.util

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.masterkbm.tv.service.KeyInterceptorService
import java.net.Inet4Address
import java.net.NetworkInterface

object TvDiagnostics {

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, KeyInterceptorService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return enabledServices
            .split(':')
            .any { entry ->
                val component = ComponentName.unflattenFromString(entry)
                component == expectedComponent ||
                    entry.equals(expectedComponent.flattenToString(), ignoreCase = true)
            }
    }

    fun getLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<String>()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (!host.startsWith("169.254.")) {
                            candidates.add(host)
                        }
                    }
                }
            }
            candidates.firstOrNull { it.startsWith("192.168.") || it.startsWith("10.") }
                ?: candidates.firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    fun isAdbWirelessEnabled(context: Context): Boolean {
        return try {
            val adbEnabled = Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.ADB_ENABLED,
                0
            ) == 1
            adbEnabled
        } catch (_: Exception) {
            false
        }
    }
}
