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
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformReleaseType
import com.movtery.zalithlauncher.game.download.addon.platform.modrinth.ModrinthSearcher
import com.movtery.zalithlauncher.game.download.addon.platform.modrinth.models.getPrimary
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.utils.network.downloadFile
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException

data class PresetInstallResult(
    val installed: List<String>,
    val skipped: List<String>,
    val unavailable: List<String>,
    val failed: List<String>
)

/**
 * 1-tap performance mod pack preset via public Modrinth v2 API (no key required).
 * Installs Sodium + Lithium + FerriteCore + EntityCulling for Fabric/Quilt instances.
 */
object NsModpackPreset {
    val FPS_MOD_SLUGS: List<String> = listOf(
        "sodium",
        "lithium",
        "ferrite-core",
        "entityculling"
    )

    private val SLUG_DISPLAY_NAMES = mapOf(
        "sodium" to "Sodium",
        "lithium" to "Lithium",
        "ferrite-core" to "FerriteCore",
        "entityculling" to "EntityCulling"
    )

    fun displayNameForSlug(slug: String): String =
        SLUG_DISPLAY_NAMES[slug] ?: slug

    fun resolveLoaderSlug(loader: ModLoader?): String? = when (loader) {
        ModLoader.FABRIC -> "fabric"
        ModLoader.QUILT -> "quilt"
        else -> null
    }

    fun isModSlugAlreadyInstalled(existingFileNames: List<String>, slug: String): Boolean {
        val compactSlug = slug.lowercase(Locale.US).replace("-", "").replace("_", "")
        // Require a version/loader boundary after slug so add-ons like `sodium-extra` don't match `sodium`
        val boundaryRegex = Regex(
            "^${Regex.escape(compactSlug)}(?:(?:fabric|quilt|neoforge|forge|mc|v)*\\d.*)?$"
        )
        return existingFileNames.any { raw ->
            val lower = raw.lowercase(Locale.US)
            if (!lower.endsWith(".jar") && !lower.endsWith(".jar.disabled")) return@any false
            val base = lower.removeSuffix(".disabled").removeSuffix(".jar")
            val compactBase = base.replace("-", "").replace("_", "")
            boundaryRegex.matches(compactBase)
        }
    }

    suspend fun installFabricFpsPreset(
        version: Version,
        searcher: ModrinthSearcher = ModrinthSearcher(),
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): PresetInstallResult = installModSlugs(
        version = version,
        slugs = FPS_MOD_SLUGS,
        searcher = searcher,
        onProgress = onProgress
    )

    suspend fun installModSlugs(
        version: Version,
        slugs: List<String>,
        searcher: ModrinthSearcher = ModrinthSearcher(),
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): PresetInstallResult {
        val targetSlugs = slugs.map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }.distinct()
        if (targetSlugs.isEmpty()) {
            return PresetInstallResult(emptyList(), emptyList(), emptyList(), emptyList())
        }
        val mcVer = version.getVersionInfo()?.minecraftVersion?.takeIf { it.isNotBlank() }
            ?: return PresetInstallResult(
                installed = emptyList(),
                skipped = emptyList(),
                unavailable = targetSlugs.map(::displayNameForSlug),
                failed = emptyList()
            )
        val loaderSlug = resolveLoaderSlug(version.getVersionInfo()?.primaryLoader?.loader)
            ?: return PresetInstallResult(
                installed = emptyList(),
                skipped = emptyList(),
                unavailable = targetSlugs.map(::displayNameForSlug),
                failed = emptyList()
            )

        val modsDir = VersionFolders.MOD.getDir(version.getGameDir())
        if (!modsDir.exists()) modsDir.mkdirs()

        val existingFiles = modsDir.list()?.toList().orEmpty()
        val installed = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        val unavailable = mutableListOf<String>()
        val failed = mutableListOf<String>()

        val total = targetSlugs.size.toFloat()
        targetSlugs.forEachIndexed { index, slug ->
            val label = displayNameForSlug(slug)
            onProgress(index / total, "Checking $label ($mcVer $loaderSlug)...")

            if (isModSlugAlreadyInstalled(existingFiles, slug)) {
                skipped.add(label)
                return@forEachIndexed
            }

            try {
                val candidates = searcher.getProjectVersions(
                    projectID = slug,
                    loaders = listOf(loaderSlug),
                    gameVersions = listOf(mcVer)
                )
                val chosen = candidates.firstOrNull { it.versionType == PlatformReleaseType.RELEASE }
                    ?: candidates.firstOrNull()
                val primaryFile = chosen?.files?.getPrimary()
                if (primaryFile == null) {
                    unavailable.add(label)
                    return@forEachIndexed
                }

                val safeFileName = File(primaryFile.fileName).name
                val destFile = File(modsDir, safeFileName)
                onProgress((index + 0.35f) / total, "Downloading $label...")
                downloadFile(
                    url = primaryFile.url,
                    outputFile = destFile,
                    sha1 = primaryFile.hashes.sha1
                )
                installed.add(label)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                failed.add(label)
            }
        }
        onProgress(1f, "FPS preset finished")
        return PresetInstallResult(
            installed = installed,
            skipped = skipped,
            unavailable = unavailable,
            failed = failed
        )
    }
}
