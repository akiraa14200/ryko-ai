package com.ryko.ai.ai.model

import android.app.ActivityManager
import android.content.Context

data class DeviceMemoryProfile(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val isLowMemoryDevice: Boolean,
    val appMemoryClassMb: Int
) {
    companion object {
        fun read(context: Context): DeviceMemoryProfile {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
            return DeviceMemoryProfile(
                totalRamBytes = memoryInfo.totalMem,
                availableRamBytes = memoryInfo.availMem,
                isLowMemoryDevice = activityManager.isLowRamDevice,
                appMemoryClassMb = activityManager.memoryClass
            )
        }
    }
}
