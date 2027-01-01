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
import java.io.RandomAccessFile
import java.util.Locale

enum class CrashCategory {
    WRONG_JAVA,
    OUT_OF_MEMORY,
    MISSING_DEPENDENCY,
    MOD_CONFLICT,
    GL_RENDERER,
    LOW_STORAGE
}

sealed interface CrashFixAction {
    data class SwitchJava(val majorVersion: Int) : CrashFixAction
    data class BumpRam(val deltaMb: Int) : CrashFixAction
    data class OpenMods(val modHint: String?) : CrashFixAction
    data object SwitchRenderer : CrashFixAction
    data object OpenStorage : CrashFixAction
}

data class CrashDiagnosis(
    val category: CrashCategory,
    val headline: String,
    val detail: String,
    val action: CrashFixAction,
    val sourceFileName: String
)

/**
 * Offline, zero-dependency crash log analyzer that translates common Minecraft/JVM crashes
 * into 1 plain-English sentence paired with a 1-tap fix action.
 */
object NsCrashDoctor {
    private val CLASS_VERSION_REGEX = Regex("class file version (\\d+)", RegexOption.IGNORE_CASE)
    private val REQUIRES_MOD_REGEX = Regex(
        "(?:requires|missing dependency)[:\\s]+(?:(?:any version of|version [^\\n]{1,64} of)\\s+)?['\"]?([a-z][a-z0-9_-]{2,40})['\"]?",
        RegexOption.IGNORE_CASE
    )
    private val GENERIC_MOD_WORDS = setOf("the", "mod", "mods", "and", "for", "with", "version", "java", "above", "below", "later")

    fun classVersionToJavaMajor(classVersion: Int): Int = when {
        classVersion >= 69 -> 25
        classVersion >= 65 -> 21
        classVersion >= 61 -> 17
        classVersion >= 55 -> 11
        else -> 8
    }

    fun diagnoseCrash(logText: String, sourceFileName: String = "latest.log"): CrashDiagnosis? {
        if (logText.isBlank()) return null
        val lower = logText.lowercase(Locale.US)

        if ("unsupportedclassversionerror" in lower || "has been compiled by a more recent version of the java runtime" in lower) {
            val major = CLASS_VERSION_REGEX.find(logText)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?.let(::classVersionToJavaMajor) ?: 21
            return CrashDiagnosis(
                category = CrashCategory.WRONG_JAVA,
                headline = "Wrong Java runtime version",
                detail = "This instance needs Java $major to run. Switch Java runtime in 1 tap.",
                action = CrashFixAction.SwitchJava(major),
                sourceFileName = sourceFileName
            )
        }

        if ("no space left on device" in lower || "enospc" in lower) {
            return CrashDiagnosis(
                category = CrashCategory.LOW_STORAGE,
                headline = "Device storage ran out",
                detail = "Minecraft couldn't write world or cache files. Free space in Storage Manager.",
                action = CrashFixAction.OpenStorage,
                sourceFileName = sourceFileName
            )
        }

        if ("outofmemoryerror" in lower || "java heap space" in lower || "gc overhead limit exceeded" in lower) {
            return CrashDiagnosis(
                category = CrashCategory.OUT_OF_MEMORY,
                headline = "Minecraft ran out of RAM",
                detail = "Allocated heap memory hit its limit. Add +512 MB or install FerriteCore.",
                action = CrashFixAction.BumpRam(deltaMb = 512),
                sourceFileName = sourceFileName
            )
        }

        if ("duplicate mod" in lower || "incompatible mod set" in lower ||
            ("optifine" in lower && "sodium" in lower && "conflict" in lower)
        ) {
            return CrashDiagnosis(
                category = CrashCategory.MOD_CONFLICT,
                headline = "Conflicting or duplicate mods",
                detail = "Two mods clash or appear twice in your mods folder. Open Mods to remove one.",
                action = CrashFixAction.OpenMods(null),
                sourceFileName = sourceFileName
            )
        }

        if ("missing dependency" in lower || "unmet dependencies" in lower ||
            "requires fabric api" in lower || "requires fabric-api" in lower ||
            ("mod resolution failed" in lower && "requires" in lower)
        ) {
            val hint = REQUIRES_MOD_REGEX.findAll(logText)
                .map { it.groupValues[1].lowercase(Locale.US) }
                .firstOrNull { it !in GENERIC_MOD_WORDS }
                ?: if ("fabric api" in lower || "fabric-api" in lower) "fabric-api" else null
            return CrashDiagnosis(
                category = CrashCategory.MISSING_DEPENDENCY,
                headline = if (hint != null) "Missing required mod: $hint" else "Missing required dependency",
                detail = if (hint != null) {
                    "Install '$hint' for this Minecraft version or disable the dependent mod."
                } else {
                    "One of your mods needs another library mod to start."
                },
                action = CrashFixAction.OpenMods(hint),
                sourceFileName = sourceFileName
            )
        }

        if ("glfw error" in lower || "pixel format not accelerated" in lower ||
            "egl_bad_" in lower || "failed to create opengl context" in lower ||
            "shader compilation" in lower || "gl_invalid_operation" in lower && "exception" in lower
        ) {
            return CrashDiagnosis(
                category = CrashCategory.GL_RENDERER,
                headline = "Graphics / renderer crash",
                detail = "The selected OpenGL renderer failed on this GPU or shader. Try switching renderer.",
                action = CrashFixAction.SwitchRenderer,
                sourceFileName = sourceFileName
            )
        }

        return null
    }

    /**
     * Scans the newest crash report or latest log in the instance (or launcher crash log).
     * Reads only up to the last/first 128 KB so scanning stays instant and low-RAM.
     */
    fun scanLatestCrash(gameDir: File?, launcherCrashFile: File? = null): CrashDiagnosis? {
        val candidates = buildList {
            if (gameDir != null) {
                File(gameDir, "crash-reports").listFiles()
                    ?.filter { it.isFile && it.extension.lowercase(Locale.US) in setOf("txt", "log") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.take(2)
                    ?.forEach(::add)
                File(gameDir, "logs/latest.log").takeIf { it.isFile }?.let(::add)
            }
            launcherCrashFile?.takeIf { it.isFile }?.let(::add)
        }

        for (file in candidates) {
            val snippet = readBoundedText(file, maxBytes = 128 * 1024)
            val diagnosis = diagnoseCrash(snippet, file.name)
            if (diagnosis != null) return diagnosis
        }
        return null
    }

    private fun readBoundedText(file: File, maxBytes: Int): String = runCatching {
        val len = file.length()
        if (len <= 0L) return@runCatching ""
        if (len <= maxBytes) return@runCatching file.readText()
        val half = maxBytes / 2
        RandomAccessFile(file, "r").use { raf ->
            val head = ByteArray(half)
            raf.seek(0L)
            val headRead = raf.read(head).coerceAtLeast(0)

            val tailLen = (len - headRead).coerceIn(0L, half.toLong()).toInt()
            val tail = ByteArray(tailLen)
            if (tailLen > 0) {
                raf.seek((len - tailLen).coerceAtLeast(0L))
                raf.readFully(tail)
            }
            String(head, 0, headRead) + "\n" + String(tail)
        }
    }.getOrDefault("")
}
