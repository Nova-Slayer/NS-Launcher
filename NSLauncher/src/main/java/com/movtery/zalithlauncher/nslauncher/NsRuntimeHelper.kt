/*
 * NS Launcher
 * Copyright (C) 2027 Nova-Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.nslauncher

/**
 * Pure helper utilities for NS Launcher lightweight runtime & API key guards.
 */
object NsRuntimeHelper {
    private val BUNDLED_MAJORS = setOf(8, 17, 21)

    /**
     * Returns user-facing import guidance when a Minecraft version requires a Java major
     * runtime that is not installed (for example unbundled Java 8 or Java 25), or null when
     * an exact or compatible runtime is already available.
     */
    fun missingJreGuidance(majorVersion: Int, availableRuntimes: List<Int>): String? {
        if (availableRuntimes.any { it == majorVersion }) return null
        val note = if (majorVersion !in BUNDLED_MAJORS) {
            "Java $majorVersion is not bundled in NS Launcher to keep the app lightweight."
        } else {
            "Java $majorVersion is currently missing."
        }
        return "$note Import a Java $majorVersion arm64 runtime in Settings → Java Runtime to launch this version."
    }

    /**
     * Returns true when a build-time API key / client ID is genuinely configured.
     */
    fun isApiKeyConfigured(key: String?): Boolean {
        val trimmed = key?.trim().orEmpty()
        return trimmed.isNotEmpty() && !trimmed.equals("DUMMY", ignoreCase = true)
    }

    /**
     * Friendly error message shown when Microsoft login is triggered without OAUTH_CLIENT_ID.
     */
    fun missingOAuthMessage(): String =
        "Microsoft login is not configured in this build. Add OAUTH_CLIENT_ID to GitHub Actions secrets and rebuild, or use an Offline account."

    /**
     * Friendly error message shown when official CurseForge API is called without CURSEFORGE_API_KEY.
     */
    fun missingCurseForgeMessage(): String =
        "CurseForge API key is not configured in this build. Add CURSEFORGE_API_KEY to GitHub Actions secrets and rebuild, or switch to Modrinth."

    /**
     * Unified pre-launch check for both custom per-version runtime overrides and required manifest
     * Java major versions (including unbundled Java 8 and Java 25).
     * Returns an actionable user message when launch should be blocked, or null when runnable.
     */
    fun resolveMissingRuntimeForLaunch(
        versionRuntimeOverride: String,
        manifestJavaMajor: Int,
        isBabric: Boolean,
        availableRuntimes: Map<String, Int>
    ): String? {
        val overrideTrimmed = versionRuntimeOverride.trim()
        if (overrideTrimmed.isNotEmpty()) {
            return if (overrideTrimmed in availableRuntimes) null
            else "Selected Java runtime '$overrideTrimmed' is missing. Import or choose another runtime in Settings → Java Runtime."
        }
        val targetMajor = if (isBabric) 17 else manifestJavaMajor
        val majors = availableRuntimes.values.toList()
        if (requiresStrictJava8(targetMajor)) {
            return missingJreGuidance(majorVersion = 8, availableRuntimes = majors)
        }
        if (majors.none { it >= targetMajor }) {
            return missingJreGuidance(majorVersion = targetMajor, availableRuntimes = majors)
        }
        return null
    }

    /**
     * Returns true if Java runtime auto-selection should stay strict rather than substituting a
     * newer runtime that would crash legacy Minecraft (Java 8 is required for MC <= 1.16.5).
     */
    fun requiresStrictJava8(targetMajorVersion: Int): Boolean = targetMajorVersion == 8

    /**
     * Picks the right runtime major when auto-selecting: enforces exact Java 8 for legacy MC
     * (never leaving a newer default like Java 17/21 selected), and upgrades when the current
     * runtime is older than the manifest requirement.
     */
    fun pickAutoRuntimeName(
        currentRuntimeName: String,
        currentMajorVersion: Int,
        targetMajorVersion: Int,
        exactJava8Name: String?,
        nearestTargetName: String?
    ): String {
        if (requiresStrictJava8(targetMajorVersion) && currentMajorVersion != 8) {
            return exactJava8Name ?: currentRuntimeName
        }
        if (currentMajorVersion == 0 || currentMajorVersion < targetMajorVersion) {
            return nearestTargetName ?: currentRuntimeName
        }
        return currentRuntimeName
    }

    /**
     * Formats RAM allocation cleanly without noisy floats (e.g., 4096 -> "4 GB", 1000 -> "1000 MB").
     */
    fun formatRamMb(mb: Int): String = when {
        mb % 1024 == 0 -> "${mb / 1024} GB"
        mb % 256 == 0 -> String.format(java.util.Locale.US, "%.2f", mb / 1024f)
            .trimEnd('0').trimEnd('.') + " GB"
        else -> "$mb MB"
    }
}
