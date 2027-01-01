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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class WorldBackupEntry(
    val file: File,
    val worldName: String,
    val sizeBytes: Long,
    val createdAtMillis: Long
)

/**
 * Lightweight auto-rotating ZIP backup & restore for Minecraft worlds (`saves/<world>`).
 * Stores snapshots under `<gameDir>/ns_backups/` and keeps only the latest N per world
 * so phone storage stays lean. Guards against zip-slip path traversal and skips `session.lock`.
 */
object NsWorldBackup {
    const val BACKUPS_FOLDER = "ns_backups"
    const val DEFAULT_MAX_KEEP = 2

    fun listWorldNames(gameDir: File): List<String> =
        File(gameDir, "saves").listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

    fun listBackups(gameDir: File): List<WorldBackupEntry> {
        val dir = File(gameDir, BACKUPS_FOLDER)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }
            ?.map { file ->
                val stem = file.nameWithoutExtension
                val world = stem.substringBeforeLast("__", missingDelimiterValue = stem)
                WorldBackupEntry(
                    file = file,
                    worldName = world,
                    sizeBytes = file.length().coerceAtLeast(0L),
                    createdAtMillis = file.lastModified()
                )
            }
            ?.sortedWith(
                compareByDescending<WorldBackupEntry> { it.createdAtMillis }
                    .thenByDescending { it.file.name }
            )
            .orEmpty()
    }

    fun createBackup(
        gameDir: File,
        worldName: String,
        maxKeep: Int = DEFAULT_MAX_KEEP,
        nowMillis: Long = System.currentTimeMillis()
    ): File? {
        val safeWorld = sanitizeSegment(worldName) ?: return null
        val worldDir = File(File(gameDir, "saves"), worldName)
        if (!worldDir.isDirectory) return null

        val backupDir = File(gameDir, BACKUPS_FOLDER)
        if (!backupDir.exists() && !backupDir.mkdirs()) return null

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(nowMillis))
        var targetZip = File(backupDir, "${safeWorld}__${stamp}.zip")
        var suffix = 1
        while (targetZip.exists()) {
            targetZip = File(backupDir, "${safeWorld}__${stamp}_${suffix}.zip")
            suffix++
        }

        runCatching {
            ZipOutputStream(FileOutputStream(targetZip)).use { zos ->
                val rootPath = worldDir.canonicalFile
                zipDirRecursive(rootPath, worldDir, zos)
            }
        }.onFailure {
            targetZip.delete()
            return null
        }

        // Auto-rotate: keep only newest `maxKeep` backups per world
        targetZip.setLastModified(nowMillis)
        val keepCount = maxKeep.coerceAtLeast(1)
        val sameWorld = backupDir.listFiles()
            ?.filter {
                it.isFile && it.extension.equals("zip", ignoreCase = true) &&
                    it.nameWithoutExtension.startsWith("${safeWorld}__")
            }
            ?.sortedWith(
                compareByDescending<File> { it.lastModified() }
                    .thenByDescending { it.name }
            )
            .orEmpty()
        sameWorld.drop(keepCount).forEach { it.delete() }

        return targetZip
    }

    fun restoreBackup(gameDir: File, backupFile: File): Boolean {
        if (!backupFile.isFile) return false
        val worldName = backupFile.nameWithoutExtension
            .substringBeforeLast("__", missingDelimiterValue = backupFile.nameWithoutExtension)
        val safeWorld = sanitizeSegment(worldName) ?: return false
        val targetDir = File(File(gameDir, "saves"), safeWorld)
        val backupDir = File(gameDir, BACKUPS_FOLDER)
        if (!backupDir.exists() && !backupDir.mkdirs()) return false
        val restoreStamp = System.currentTimeMillis()
        var stagingDir = File(backupDir, ".restore_$restoreStamp")
        var stagingSuffix = 1
        while (stagingDir.exists()) {
            stagingDir = File(backupDir, ".restore_${restoreStamp}_$stagingSuffix")
            stagingSuffix++
        }
        if (!stagingDir.mkdirs()) return false
        val stagingCanonical = stagingDir.canonicalPath + File.separator

        return try {
            var extractedFiles = 0
            ZipInputStream(FileInputStream(backupFile)).use { zis ->
                val buffer = ByteArray(8192)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val outFile = File(stagingDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(stagingCanonical)) {
                        throw SecurityException("Blocked zip-slip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                fos.write(buffer, 0, read)
                            }
                        }
                        extractedFiles++
                    }
                    zis.closeEntry()
                }
            }
            if (extractedFiles == 0) return false
            if (!targetDir.exists() && !targetDir.mkdirs()) return false
            stagingDir.copyRecursively(targetDir, overwrite = true)
            true
        } catch (_: Throwable) {
            false
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun zipDirRecursive(root: File, current: File, zos: ZipOutputStream) {
        val children = current.listFiles() ?: return
        val buffer = ByteArray(8192)
        for (child in children) {
            if (runCatching { Files.isSymbolicLink(child.toPath()) }.getOrDefault(false)) continue
            if (child.name == "session.lock") continue
            val relPath = child.canonicalFile.relativeTo(root).invariantSeparatorsPath
            if (child.isDirectory) {
                zos.putNextEntry(ZipEntry("$relPath/"))
                zos.closeEntry()
                zipDirRecursive(root, child, zos)
            } else if (child.isFile) {
                zos.putNextEntry(ZipEntry(relPath))
                FileInputStream(child).use { fis ->
                    while (true) {
                        val read = fis.read(buffer)
                        if (read <= 0) break
                        zos.write(buffer, 0, read)
                    }
                }
                zos.closeEntry()
            }
        }
    }

    private fun sanitizeSegment(name: String): String? {
        val cleaned = name.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim('.')
        return cleaned.takeIf { it.isNotEmpty() && it != "." && it != ".." }
    }
}
