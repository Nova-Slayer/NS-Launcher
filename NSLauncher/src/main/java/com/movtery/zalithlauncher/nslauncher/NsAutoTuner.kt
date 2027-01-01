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

import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import java.util.Locale

enum class GpuFamily(val label: String) {
    ADRENO("Adreno"),
    MALI("Mali"),
    OTHER("Other GPU")
}

data class AutoTuneInput(
    val totalRamMb: Int,
    val gpuFamily: GpuFamily,
    val mcVersion: String,
    val loader: ModLoader?,
    val batteryPct: Int = 80,
    val isCharging: Boolean = false,
    val tempCelsius: Float = 32f
)

data class AutoTuneRecommendation(
    val ramMb: Int,
    val javaMajor: Int,
    val preferredRendererNames: List<String>,
    val powerProfile: PowerProfile,
    val reason: String
)

/**
 * Hardware-aware zero-guesswork setup tuner optimizing RAM headroom, Java runtime,
 * renderer choice, and battery/thermal profile.
 */
object NsAutoTuner {
    fun detectGpuFamily(hardwareHint: String): GpuFamily {
        val h = hardwareHint.lowercase(Locale.US)
        return when {
            "qcom" in h || "qualcomm" in h || "adreno" in h || "snapdragon" in h || h.startsWith("sm") -> GpuFamily.ADRENO
            "mali" in h || "exynos" in h || "tensor" in h || "dimensity" in h ||
                "mediatek" in h || h.startsWith("mt") || "kirin" in h -> GpuFamily.MALI
            else -> GpuFamily.OTHER
        }
    }

    fun inferJavaMajor(mcVersion: String, loader: ModLoader?): Int {
        if (loader == ModLoader.BABRIC) return 17
        val parts = mcVersion.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val minor = parts.getOrNull(1) ?: return 21
        val patch = parts.getOrNull(2) ?: 0
        return when {
            minor <= 16 -> 8
            minor < 20 || (minor == 20 && patch <= 4) -> 17
            else -> 21
        }
    }

    fun isLegacyMc(mcVersion: String): Boolean {
        val parts = mcVersion.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val minor = parts.getOrNull(1) ?: return false
        return minor <= 16
    }

    fun computeSafeRamMb(totalRamMb: Int, isModded: Boolean): Int {
        val bonus = if (isModded) 512 else 0
        val raw = when {
            totalRamMb <= 3500 -> 1024 + (if (isModded) 256 else 0)
            totalRamMb <= 4800 -> 1792 + (if (isModded) 256 else 0)
            totalRamMb <= 6800 -> 2560 + bonus
            totalRamMb <= 9200 -> 3584 + bonus
            else -> 4096 + (if (isModded) 1024 else 512)
        }
        // Always leave at least ~1.5 GB for Android OS so the system never OOM-kills Minecraft
        val ceiling = (totalRamMb - 1536).coerceAtLeast(1024)
        return raw.coerceAtMost(ceiling).coerceIn(768, 5120)
    }

    fun computeOptimalConfig(input: AutoTuneInput): AutoTuneRecommendation {
        val isModded = input.loader != null && input.loader != ModLoader.UNKNOWN
        val javaMajor = inferJavaMajor(input.mcVersion, input.loader)
        val ramMb = computeSafeRamMb(input.totalRamMb, isModded)
        val legacy = isLegacyMc(input.mcVersion)

        val preferredRenderers = when {
            legacy -> listOf("GL4ES", "Krypton Wrapper", "LTW (Lightweight)", "MobileGlues")
            input.gpuFamily == GpuFamily.ADRENO -> listOf("LTW (Lightweight)", "MobileGlues", "Krypton Wrapper", "GL4ES")
            else -> listOf("Krypton Wrapper", "MobileGlues", "LTW (Lightweight)", "GL4ES")
        }

        val powerProfile = NsDeviceMonitor.recommendPowerProfile(
            batteryPct = input.batteryPct,
            isCharging = input.isCharging,
            tempCelsius = input.tempCelsius
        )

        val reason = buildString {
            append("${input.gpuFamily.label} · ${NsRuntimeHelper.formatRamMb(input.totalRamMb)} phone")
            append(" → safe ${NsRuntimeHelper.formatRamMb(ramMb)} heap, Java $javaMajor, ")
            append(powerProfile.shortLabel)
            append(" mode")
        }

        return AutoTuneRecommendation(
            ramMb = ramMb,
            javaMajor = javaMajor,
            preferredRendererNames = preferredRenderers,
            powerProfile = powerProfile,
            reason = reason
        )
    }
}
