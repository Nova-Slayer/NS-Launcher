/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.nslauncher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.movtery.zalithlauncher.path.PathManager

data class DeviceSnapshot(
    val batteryPct: Int,
    val isCharging: Boolean,
    val tempCelsius: Float,
    val freeRamMb: Int,
    val totalRamMb: Int,
    val freeStorageBytes: Long,
    val totalStorageBytes: Long
)

/**
 * Lightweight, permission-free device telemetry reader for the Play Hub monitor strip.
 * Uses sticky ACTION_BATTERY_CHANGED broadcast (no receiver leak), ActivityManager.MemoryInfo,
 * and StatFs.
 */
object NsDeviceMonitor {
    const val CRITICAL_TEMP_CELSIUS = 42.0f
    const val WARM_TEMP_CELSIUS = 39.0f
    const val COOL_TEMP_CELSIUS = 36.0f
    const val CRITICAL_BATTERY_PCT = 15
    const val LOW_BATTERY_PCT = 25
    const val HIGH_BATTERY_PCT = 80

    fun recommendPowerProfile(
        batteryPct: Int,
        isCharging: Boolean,
        tempCelsius: Float
    ): PowerProfile {
        if (tempCelsius >= CRITICAL_TEMP_CELSIUS) return PowerProfile.VERY_LOW
        if (!isCharging && batteryPct in 1..CRITICAL_BATTERY_PCT) return PowerProfile.VERY_LOW
        if (tempCelsius >= WARM_TEMP_CELSIUS) return PowerProfile.SAVER
        if (!isCharging && batteryPct in 1..LOW_BATTERY_PCT) return PowerProfile.SAVER
        return PowerProfile.BALANCED
    }

    fun suggestProfileSwitch(
        batteryPct: Int,
        isCharging: Boolean,
        tempCelsius: Float,
        currentProfile: PowerProfile
    ): PowerProfile? {
        val recommended = recommendPowerProfile(batteryPct, isCharging, tempCelsius)
        return when {
            recommended == PowerProfile.VERY_LOW && currentProfile != PowerProfile.VERY_LOW -> PowerProfile.VERY_LOW
            recommended == PowerProfile.SAVER &&
                currentProfile != PowerProfile.SAVER &&
                currentProfile != PowerProfile.VERY_LOW -> PowerProfile.SAVER
            isCharging && tempCelsius < COOL_TEMP_CELSIUS &&
                batteryPct >= HIGH_BATTERY_PCT &&
                (currentProfile == PowerProfile.SAVER || currentProfile == PowerProfile.VERY_LOW) -> PowerProfile.BALANCED
            else -> null
        }
    }

    fun readDeviceSnapshot(context: Context): DeviceSnapshot {
        val appContext = context.applicationContext
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempCelsius = if (rawTemp > 0) rawTemp / 10f else 0f

        val memInfo = ActivityManager.MemoryInfo()
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        activityManager?.getMemoryInfo(memInfo)
        val freeRamMb = (memInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(0)

        val storageTarget = runCatching { PathManager.DIR_FILES_EXTERNAL }.getOrElse { appContext.filesDir }
        val storage = NsStorageEngine.readDeviceStorage(storageTarget)

        return DeviceSnapshot(
            batteryPct = batteryPct,
            isCharging = isCharging,
            tempCelsius = tempCelsius,
            freeRamMb = freeRamMb,
            totalRamMb = totalRamMb,
            freeStorageBytes = storage.freeBytes,
            totalStorageBytes = storage.totalBytes
        )
    }
}
