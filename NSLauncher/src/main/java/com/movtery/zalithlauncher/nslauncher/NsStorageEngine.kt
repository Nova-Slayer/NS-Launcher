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

import android.content.Context
import android.os.StatFs
import com.movtery.zalithlauncher.game.multirt.Runtime
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.path.PathManager
import java.io.File
import java.nio.file.Files
import java.util.Locale

data class DeviceStorageInfo(
    val totalBytes: Long,
    val freeBytes: Long,
    val isLowStorage: Boolean,
    val isCriticalStorage: Boolean
)

data class StorageCategoryBreakdown(
    val instancesBytes: Long,
    val modsAndWorldsBytes: Long,
    val runtimesBytes: Long,
    val cacheBytes: Long,
    val logsBytes: Long
) {
    val totalBytes: Long
        get() = instancesBytes + modsAndWorldsBytes + runtimesBytes + cacheBytes + logsBytes
}

data class InstanceStorageInfo(
    val name: String,
    val versionInfo: String,
    val totalBytes: Long,
    val modsBytes: Long,
    val savesBytes: Long,
    val logsBytes: Long,
    val gameDir: File,
    val isIsolated: Boolean
)

data class RuntimeUsageInfo(
    val name: String,
    val javaMajor: Int,
    val sizeBytes: Long,
    val isBundled: Boolean,
    val isUsed: Boolean
)

data class StorageDashboardSnapshot(
    val device: DeviceStorageInfo,
    val breakdown: StorageCategoryBreakdown,
    val instances: List<InstanceStorageInfo>,
    val runtimes: List<RuntimeUsageInfo>
)

/**
 * Safe storage analyzer & cleaner for NS Launcher.
 * Strictly limits automatic/1-tap cleanup to launcher cache dirs and old log/crash files;
 * never deletes worlds (`saves/`), mods (`mods/`), configs, or account databases.
 */
object NsStorageEngine {
    const val LOW_STORAGE_THRESHOLD_BYTES: Long = 1_536L * 1024L * 1024L // 1.5 GB
    const val CRITICAL_STORAGE_BYTES: Long = 500L * 1024L * 1024L // 500 MB
    const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L

    val BUNDLED_RUNTIME_NAMES: Set<String> = setOf("Internal-8", "Internal-17", "Internal-21")

    private val LOG_FILE_EXTENSIONS = setOf("log", "txt", "gz", "zip", "tmp")
    private val MOD_AND_WORLD_FOLDERS = setOf(
        VersionFolders.MOD.folderName,
        VersionFolders.SAVES.folderName,
        VersionFolders.RESOURCE_PACK.folderName,
        VersionFolders.SHADERS.folderName
    )
    private val LOG_SUBFOLDERS = setOf("logs", "crash-reports")

    fun formatStorageBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            safe >= gb -> String.format(Locale.US, "%.2f GB", safe / gb)
            safe >= mb -> String.format(Locale.US, "%.1f MB", safe / mb)
            safe >= kb -> String.format(Locale.US, "%.0f KB", safe / kb)
            else -> "$safe B"
        }
    }

    fun shouldAutoClean(
        freeBytes: Long,
        autoCleanEnabled: Boolean,
        autoCleanOnStartup: Boolean = false
    ): Boolean {
        if (autoCleanOnStartup) return true
        return autoCleanEnabled && freeBytes in 0L until LOW_STORAGE_THRESHOLD_BYTES
    }

    fun buildDeviceStorageInfo(totalBytes: Long, freeBytes: Long): DeviceStorageInfo {
        val safeTotal = totalBytes.coerceAtLeast(0L)
        val safeFree = freeBytes.coerceAtLeast(0L)
        return DeviceStorageInfo(
            totalBytes = safeTotal,
            freeBytes = safeFree,
            isLowStorage = safeTotal > 0L && safeFree < LOW_STORAGE_THRESHOLD_BYTES,
            isCriticalStorage = safeTotal > 0L && safeFree < CRITICAL_STORAGE_BYTES
        )
    }

    fun readDeviceStorage(targetDir: File): DeviceStorageInfo {
        val existing = generateSequence(targetDir) { it.parentFile }.firstOrNull { it.exists() }
            ?: return buildDeviceStorageInfo(totalBytes = 0L, freeBytes = 0L)
        return runCatching {
            val stat = StatFs(existing.absolutePath)
            buildDeviceStorageInfo(
                totalBytes = stat.totalBytes,
                freeBytes = stat.availableBytes
            )
        }.getOrElse {
            buildDeviceStorageInfo(totalBytes = 0L, freeBytes = 0L)
        }
    }

    fun calculateDirBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        if (isSymbolicLinkSafe(dir)) return 0L
        if (dir.isFile) return dir.length().coerceAtLeast(0L)

        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (isSymbolicLinkSafe(child)) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile) {
                    total += child.length().coerceAtLeast(0L)
                }
            }
        }
        return total
    }

    fun computeUnusedRuntimes(
        installed: List<Pair<String, Int>>,
        versionOverrides: List<String>,
        requiredMajors: List<Int>,
        globalDefaultRuntime: String,
        sizeProvider: (String) -> Long = { 0L }
    ): List<RuntimeUsageInfo> {
        val usedNames = mutableSetOf<String>()
        versionOverrides.map { it.trim() }.filter { it.isNotEmpty() }.forEach(usedNames::add)
        globalDefaultRuntime.trim().takeIf { it.isNotEmpty() }?.let(usedNames::add)

        requiredMajors.distinct().forEach { required ->
            val match = if (required == 8) {
                installed.firstOrNull { it.second == 8 }?.first
            } else {
                installed.firstOrNull { it.second == required }?.first
                    ?: installed.filter { it.second > required }.minByOrNull { it.second }?.first
            }
            if (match != null) usedNames.add(match)
        }

        return installed.map { (name, major) ->
            RuntimeUsageInfo(
                name = name,
                javaMajor = major,
                sizeBytes = sizeProvider(name).coerceAtLeast(0L),
                isBundled = name in BUNDLED_RUNTIME_NAMES,
                isUsed = name in usedNames
            )
        }.sortedWith(compareByDescending<RuntimeUsageInfo> { it.isUsed }.thenBy { it.javaMajor }.thenBy { it.name })
    }

    /**
     * Deletes files inside cache directories and removes old log/temp files from log directories.
     * Directories themselves are preserved so runtime writers keep working without error.
     */
    fun safeClearCachesAndOldLogs(
        cacheDirs: List<File>,
        logDirs: List<File>,
        maxLogAgeDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        var freed = 0L
        cacheDirs.distinctBy { it.absolutePath }.forEach { dir ->
            freed += deleteDirectoryContents(dir)
        }

        val cutoff = nowMillis - maxLogAgeDays.coerceAtLeast(0) * MILLIS_PER_DAY
        logDirs.distinctBy { it.absolutePath }.forEach { dir ->
            freed += deleteMatchingFiles(dir) { file ->
                val ext = file.extension.lowercase(Locale.US)
                val looksLikeLog = ext in LOG_FILE_EXTENSIONS || file.name.startsWith("hs_err_")
                val modified = file.lastModified()
                looksLikeLog && modified > 0L && modified <= cutoff
            }
        }
        return freed
    }

    fun clearCrashLogs(logDirs: List<File>): Long {
        var freed = 0L
        logDirs.distinctBy { it.absolutePath }.forEach { dir ->
            if (!dir.exists() || isSymbolicLinkSafe(dir)) return@forEach
            if (dir.name.equals("crash-reports", ignoreCase = true)) {
                freed += deleteDirectoryContents(dir)
            } else {
                freed += deleteMatchingFiles(dir) { file ->
                    val name = file.name.lowercase(Locale.US)
                    name.startsWith("crash") || name.startsWith("hs_err_") || name == "launcher_crash.log"
                }
            }
        }
        return freed
    }

    fun clearInstanceLogs(gameDir: File): Long {
        var freed = 0L
        freed += deleteDirectoryContents(File(gameDir, "logs"))
        freed += deleteDirectoryContents(File(gameDir, "crash-reports"))
        return freed
    }

    fun launcherCacheDirs(): List<File> = runCatching {
        buildList {
            add(PathManager.DIR_CACHE_GAME_DOWNLOADER)
            add(PathManager.DIR_CACHE_MODPACK_DOWNLOADER)
            add(PathManager.DIR_CACHE_MODPACK_EXPORTER)
            add(PathManager.DIR_CACHE_SAVE_EXPORTER)
            add(PathManager.DIR_CACHE_MOD_UPDATER)
            add(PathManager.DIR_CACHE_APP_ICON)
            add(PathManager.DIR_CACHE_HOME_PAGE)
            add(PathManager.DIR_IMAGE_CACHE)
        }
    }.getOrDefault(emptyList())

    fun allLogDirs(context: Context, versions: List<Version>): List<File> = buildList {
        // getLauncherLogsDir() already contains DIR_NATIVE_LOGS (logs/native) — avoid double-counting
        add(File(runCatching { PathManager.DIR_FILES_EXTERNAL }.getOrElse { context.filesDir }, "logs"))
        versions.map { it.getGameDir() }.distinctBy { it.absolutePath }.forEach { gameDir ->
            add(File(gameDir, "logs"))
            add(File(gameDir, "crash-reports"))
        }
    }.distinctBy { it.absolutePath }

    fun allCrashDirs(context: Context, versions: List<Version>): List<File> = buildList {
        add(File(runCatching { PathManager.DIR_FILES_EXTERNAL }.getOrElse { context.filesDir }, "logs"))
        versions.map { it.getGameDir() }.distinctBy { it.absolutePath }.forEach { gameDir ->
            add(File(gameDir, "crash-reports"))
        }
    }.distinctBy { it.absolutePath }

    fun buildDashboardSnapshot(
        context: Context,
        versions: List<Version>,
        runtimes: List<Runtime>,
        globalDefaultRuntime: String
    ): StorageDashboardSnapshot {
        val externalDir = runCatching { PathManager.DIR_FILES_EXTERNAL }.getOrElse { context.filesDir }
        val device = readDeviceStorage(externalDir)
        val validVersions = versions.filter { it.isValid() }

        val instanceInfos = validVersions.map { version ->
            val gameDir = version.getGameDir()
            val totalVersionBytes = calculateDirBytes(version.getVersionPath())
            val modsBytes = calculateDirBytes(VersionFolders.MOD.getDir(gameDir))
            val savesBytes = calculateDirBytes(VersionFolders.SAVES.getDir(gameDir))
            val logsBytes = calculateDirBytes(File(gameDir, "logs")) +
                calculateDirBytes(File(gameDir, "crash-reports"))
            InstanceStorageInfo(
                name = version.getVersionName(),
                versionInfo = version.getVersionInfo()?.getInfoString() ?: "Minecraft Java",
                totalBytes = if (version.isIsolation()) {
                    totalVersionBytes
                } else {
                    totalVersionBytes + modsBytes + savesBytes + logsBytes
                },
                modsBytes = modsBytes,
                savesBytes = savesBytes,
                logsBytes = logsBytes,
                gameDir = gameDir,
                isIsolated = version.isIsolation()
            )
        }.sortedByDescending { it.totalBytes }

        // Deduplicate paths and subtract isolated overlaps so categories sum cleanly without double-counting
        val uniqueVersionPaths = validVersions.map { it.getVersionPath() }.distinctBy { it.absolutePath }
        val uniqueGameDirs = validVersions.map { it.getGameDir() }.distinctBy { it.absolutePath }

        val modsAndWorldsBytes = uniqueGameDirs.sumOf { gameDir ->
            MOD_AND_WORLD_FOLDERS.sumOf { folder -> calculateDirBytes(File(gameDir, folder)) }
        }
        val rawInstancesBytes = uniqueVersionPaths.sumOf { versionPath ->
            calculateDirBytes(versionPath)
        }
        val isolatedOverlapBytes = validVersions
            .filter { it.isIsolation() }
            .map { it.getVersionPath() }
            .distinctBy { it.absolutePath }
            .sumOf { isolatedDir ->
                (MOD_AND_WORLD_FOLDERS + LOG_SUBFOLDERS).sumOf { folder ->
                    calculateDirBytes(File(isolatedDir, folder))
                }
            }
        val coreInstancesBytes = (rawInstancesBytes - isolatedOverlapBytes).coerceAtLeast(0L)

        val runtimesDir = runCatching { PathManager.DIR_MULTIRT }.getOrNull()
        val runtimesBytes = if (runtimesDir != null) calculateDirBytes(runtimesDir) else 0L
        val cacheBytes = launcherCacheDirs().distinctBy { it.absolutePath }.sumOf(::calculateDirBytes)
        val logsBytes = allLogDirs(context, validVersions).sumOf(::calculateDirBytes)

        val runtimeUsage = computeUnusedRuntimes(
            installed = runtimes.map { it.name to it.javaVersion },
            versionOverrides = validVersions.map { it.getJavaRuntime() },
            requiredMajors = validVersions.mapNotNull { inferRequiredJavaMajor(it) },
            globalDefaultRuntime = globalDefaultRuntime,
            sizeProvider = { name ->
                if (runtimesDir != null) calculateDirBytes(File(runtimesDir, name)) else 0L
            }
        )

        return StorageDashboardSnapshot(
            device = device,
            breakdown = StorageCategoryBreakdown(
                instancesBytes = coreInstancesBytes,
                modsAndWorldsBytes = modsAndWorldsBytes,
                runtimesBytes = runtimesBytes,
                cacheBytes = cacheBytes,
                logsBytes = logsBytes
            ),
            instances = instanceInfos,
            runtimes = runtimeUsage
        )
    }

    private fun inferRequiredJavaMajor(version: Version): Int? {
        val info = version.getVersionInfo() ?: return null
        if (info.primaryLoader?.loader == com.movtery.zalithlauncher.game.addons.modloader.ModLoader.BABRIC) {
            return 17
        }
        val mcVer = info.minecraftVersion
        val parts = mcVer.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val minor = parts.getOrNull(1) ?: return null
        val patch = parts.getOrNull(2) ?: 0
        return when {
            minor <= 16 -> 8
            minor < 20 || (minor == 20 && patch <= 4) -> 17
            else -> 21
        }
    }

    private fun deleteDirectoryContents(dir: File): Long {
        if (!dir.exists() || !dir.isDirectory || isSymbolicLinkSafe(dir)) return 0L
        var freed = 0L
        val children = dir.listFiles() ?: return 0L
        for (child in children) {
            if (isSymbolicLinkSafe(child)) continue
            if (child.isDirectory) {
                freed += deleteDirectoryContents(child)
                child.delete()
            } else if (child.isFile) {
                val len = child.length().coerceAtLeast(0L)
                if (child.delete()) freed += len
            }
        }
        return freed
    }

    private fun deleteMatchingFiles(dir: File, predicate: (File) -> Boolean): Long {
        if (!dir.exists() || !dir.isDirectory || isSymbolicLinkSafe(dir)) return 0L
        var freed = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (isSymbolicLinkSafe(child)) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile && predicate(child)) {
                    val len = child.length().coerceAtLeast(0L)
                    if (child.delete()) freed += len
                }
            }
        }
        return freed
    }

    private fun isSymbolicLinkSafe(file: File): Boolean =
        runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(false)
}
