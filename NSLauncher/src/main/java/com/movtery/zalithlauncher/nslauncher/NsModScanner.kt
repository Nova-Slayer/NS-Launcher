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
import java.io.File
import java.util.Locale

enum class ModIssueSeverity {
    WARNING,
    INFO
}

data class ModHealthIssue(
    val title: String,
    val detail: String,
    val severity: ModIssueSeverity
)

data class ModHealthReport(
    val enabledModCount: Int,
    val issues: List<ModHealthIssue>
) {
    val isHealthy: Boolean get() = issues.isEmpty()
}

/**
 * Fast local mod/shader health scanner — detects duplicate JARs, known conflicts,
 * missing Fabric API, and heavy shaderpacks enabled in Battery Saver mode.
 */
object NsModScanner {
    private val MOD_STEM_REGEX = Regex(
        "^([a-z][a-z0-9_.-]*?)(?:[-_]+(?:fabric|quilt|neoforge|forge|mc|v))*[-_]+(?:mc|v)?\\d.*$"
    )

    fun extractModStem(fileName: String): String {
        val clean = fileName.lowercase(Locale.US)
            .removeSuffix(".disabled")
            .removeSuffix(".jar")
            .trim()
        val match = MOD_STEM_REGEX.find(clean)
        return (match?.groupValues?.getOrNull(1) ?: clean)
            .trimEnd('-', '_', '.')
    }

    fun scanMods(
        modFileNames: List<String>,
        shaderFileNames: List<String>,
        loader: ModLoader?,
        powerProfile: PowerProfile
    ): ModHealthReport {
        val enabledJars = modFileNames.filter {
            it.lowercase(Locale.US).endsWith(".jar")
        }
        val issues = mutableListOf<ModHealthIssue>()

        // 1. Duplicate mod JAR detection
        val grouped = enabledJars.groupBy(::extractModStem)
        grouped.filterValues { it.size >= 2 }.forEach { (stem, files) ->
            if (stem.length >= 3) {
                issues.add(
                    ModHealthIssue(
                        title = "Duplicate mod: $stem",
                        detail = "${files.size} versions found (${files.joinToString(", ")})",
                        severity = ModIssueSeverity.WARNING
                    )
                )
            }
        }

        // 2. Known conflicting pairs
        val stems = grouped.keys
        val hasOptiFine = stems.any { "optifine" in it || "optifabric" in it }
        val hasSodium = stems.any { it == "sodium" || it == "embeddium" || it == "rubidium" }
        if (hasOptiFine && hasSodium) {
            issues.add(
                ModHealthIssue(
                    title = "OptiFine conflicts with Sodium",
                    detail = "Remove either OptiFine or Sodium/Embeddium to prevent startup crashes.",
                    severity = ModIssueSeverity.WARNING
                )
            )
        }

        // 3. Missing Fabric API check (supports both modern `fabric-api` and legacy `fabric` jar names)
        val hasFabricApi = stems.any {
            it == "fabric-api" || it == "fabricapi" || it == "fabric" || it.startsWith("fabric-api")
        }
        val nonApiCount = enabledJars.count { name ->
            val l = name.lowercase(Locale.US)
            !l.startsWith("sodium") && !l.startsWith("lithium") &&
                !l.startsWith("ferrite") && !l.startsWith("entityculling")
        }
        if (loader == ModLoader.FABRIC && !hasFabricApi && nonApiCount >= 2) {
            issues.add(
                ModHealthIssue(
                    title = "Fabric API may be missing",
                    detail = "Most Fabric mods require Fabric API to launch properly.",
                    severity = ModIssueSeverity.INFO
                )
            )
        }

        // 4. Heavy shaders warning in Battery Saver / Very Low mode
        val enabledShaders = shaderFileNames.filter { it.lowercase(Locale.US).endsWith(".zip") }
        if ((powerProfile == PowerProfile.SAVER || powerProfile == PowerProfile.VERY_LOW) && enabledShaders.isNotEmpty()) {
            issues.add(
                ModHealthIssue(
                    title = "Shaders present in ${powerProfile.displayName}",
                    detail = "${enabledShaders.size} shaderpack(s) found — shaders significantly raise heat and battery drain.",
                    severity = ModIssueSeverity.INFO
                )
            )
        }

        return ModHealthReport(enabledModCount = enabledJars.size, issues = issues)
    }

    fun scanGameDir(
        gameDir: File,
        loader: ModLoader?,
        powerProfile: PowerProfile
    ): ModHealthReport {
        val modFiles = File(gameDir, "mods").list()?.toList().orEmpty()
        val shaderFiles = File(gameDir, "shaderpacks").list()?.toList().orEmpty()
        return scanMods(modFiles, shaderFiles, loader, powerProfile)
    }
}
