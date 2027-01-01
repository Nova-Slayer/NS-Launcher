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

/**
 * Battery-to-performance tuning profiles controlling render resolution scale,
 * Android sustained-performance throttling, max refresh-rate requests, and
 * low-pause G1GC defaults (used only when the user has not set custom JVM args).
 */
enum class PowerProfile(
    val shortLabel: String,
    val displayName: String,
    val summary: String,
    val resolutionRatio: Int,
    val sustainedPerformance: Boolean,
    val requestMaxRefreshRate: Boolean,
    val jvmFlags: String,
) {
    VERY_LOW(
        shortLabel = "Very Low",
        displayName = "Very Low",
        summary = "50% res · 30 FPS · 4 chunks · Coolest possible & lowest battery",
        resolutionRatio = 50,
        sustainedPerformance = true,
        requestMaxRefreshRate = false,
        jvmFlags = "-XX:+UseG1GC -XX:MaxGCPauseMillis=80 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1HeapRegionSize=4M -XX:ConcGCThreads=1 -XX:ParallelGCThreads=1 -XX:G1ReservePercent=10"
    ),
    SAVER(
        shortLabel = "Saver",
        displayName = "Battery Saver",
        summary = "75% res · Coolest thermals · Cap refresh · Low-heat GC",
        resolutionRatio = 75,
        sustainedPerformance = true,
        requestMaxRefreshRate = false,
        jvmFlags = "-XX:+UseG1GC -XX:MaxGCPauseMillis=60 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1HeapRegionSize=4M -XX:ConcGCThreads=1 -XX:ParallelGCThreads=2"
    ),
    BALANCED(
        shortLabel = "Balanced",
        displayName = "Balanced",
        summary = "85% res · Sustained perf · Smooth G1GC (Recommended)",
        resolutionRatio = 85,
        sustainedPerformance = true,
        requestMaxRefreshRate = false,
        jvmFlags = "-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=50 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1HeapRegionSize=8M -XX:ConcGCThreads=1"
    ),
    PERFORMANCE(
        shortLabel = "Perf",
        displayName = "Performance",
        summary = "100% res · High refresh · Peak frame pacing (uses more battery)",
        resolutionRatio = 100,
        sustainedPerformance = false,
        requestMaxRefreshRate = true,
        jvmFlags = "-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=30 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1HeapRegionSize=8M"
    );

    companion object {
        /**
         * Returns the effective JVM arguments: user custom arguments take precedence,
         * otherwise applies the active power profile's low-heat G1GC flags.
         */
        fun resolveJvmArgs(customArgs: String, profile: PowerProfile): String =
            customArgs.trim().ifEmpty { profile.jvmFlags }
    }
}
