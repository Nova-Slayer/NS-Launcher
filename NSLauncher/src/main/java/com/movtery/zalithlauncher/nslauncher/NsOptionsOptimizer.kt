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

import java.io.File

/**
 * Safely tunes Minecraft's `options.txt` graphics/simulation values to match
 * the active PowerProfile, preserving all unrelated keybinds and audio settings.
 * Creates a single backup (`options.txt.ns_backup`) before the first edit so users
 * can restore their original settings in 1 tap.
 */
object NsOptionsOptimizer {
    const val OPTIONS_FILE_NAME = "options.txt"
    const val BACKUP_FILE_NAME = "options.txt.ns_backup"

    fun presetValues(profile: PowerProfile): Map<String, String> = when (profile) {
        PowerProfile.VERY_LOW -> linkedMapOf(
            "renderDistance" to "4",
            "simulationDistance" to "4",
            "entityDistanceScaling" to "0.5",
            "maxFps" to "30",
            "enableVsync" to "true",
            "particles" to "2",
            "renderClouds" to "false",
            "entityShadows" to "false",
            "ao" to "false",
            "graphicsMode" to "0",
            "fancyGraphics" to "false",
            "mipmapLevels" to "0",
            "biomeBlendRadius" to "0"
        )
        PowerProfile.SAVER -> linkedMapOf(
            "renderDistance" to "6",
            "simulationDistance" to "5",
            "entityDistanceScaling" to "0.75",
            "maxFps" to "40",
            "enableVsync" to "true",
            "particles" to "2",
            "renderClouds" to "false",
            "entityShadows" to "false",
            "ao" to "false",
            "graphicsMode" to "0",
            "fancyGraphics" to "false",
            "mipmapLevels" to "0",
            "biomeBlendRadius" to "0"
        )
        PowerProfile.BALANCED -> linkedMapOf(
            "renderDistance" to "8",
            "simulationDistance" to "6",
            "entityDistanceScaling" to "0.85",
            "maxFps" to "60",
            "enableVsync" to "true",
            "particles" to "1",
            "renderClouds" to "fast",
            "entityShadows" to "false",
            "ao" to "true",
            "graphicsMode" to "0",
            "fancyGraphics" to "false",
            "mipmapLevels" to "2",
            "biomeBlendRadius" to "1"
        )
        PowerProfile.PERFORMANCE -> linkedMapOf(
            "renderDistance" to "10",
            "simulationDistance" to "8",
            "entityDistanceScaling" to "1.0",
            "maxFps" to "90",
            "enableVsync" to "false",
            "particles" to "0",
            "renderClouds" to "true",
            "entityShadows" to "true",
            "ao" to "true",
            "graphicsMode" to "1",
            "fancyGraphics" to "true",
            "mipmapLevels" to "4",
            "biomeBlendRadius" to "2"
        )
    }

    fun applyOptionsPreset(existingContent: String, profile: PowerProfile): String {
        val updates = presetValues(profile)
        val seen = mutableSetOf<String>()
        val output = mutableListOf<String>()

        if (existingContent.isNotEmpty()) {
            existingContent.lineSequence().forEach { line ->
                val sep = line.indexOf(':')
                if (sep > 0) {
                    val key = line.substring(0, sep)
                    val replacement = updates[key]
                    if (replacement != null) {
                        output.add("$key:$replacement")
                        seen.add(key)
                        return@forEach
                    }
                }
                output.add(line)
            }
        }

        // Drop trailing blank lines before appending missing keys cleanly
        while (output.isNotEmpty() && output.last().isEmpty()) {
            output.removeAt(output.lastIndex)
        }
        updates.forEach { (key, value) ->
            if (key !in seen) output.add("$key:$value")
        }
        return output.joinToString("\n") + "\n"
    }

    fun hasBackup(gameDir: File): Boolean = File(gameDir, BACKUP_FILE_NAME).isFile

    fun applyToGameDir(gameDir: File, profile: PowerProfile): Boolean = runCatching {
        if (!gameDir.exists()) gameDir.mkdirs()
        val optionsFile = File(gameDir, OPTIONS_FILE_NAME)
        val backupFile = File(gameDir, BACKUP_FILE_NAME)
        val existing = if (optionsFile.isFile) optionsFile.readText() else ""
        if (optionsFile.isFile && !backupFile.exists()) {
            backupFile.writeText(existing)
        }
        optionsFile.writeText(applyOptionsPreset(existing, profile))
        true
    }.getOrDefault(false)

    fun restoreBackup(gameDir: File): Boolean = runCatching {
        val optionsFile = File(gameDir, OPTIONS_FILE_NAME)
        val backupFile = File(gameDir, BACKUP_FILE_NAME)
        if (!backupFile.isFile) return@runCatching false
        optionsFile.writeText(backupFile.readText())
        true
    }.getOrDefault(false)
}
