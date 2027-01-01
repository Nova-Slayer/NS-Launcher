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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NsLauncherConfigTest {
    @Test
    fun missingJreGuidance_returnsMessageForJava8WhenDeletedByUser() {
        val msg = NsRuntimeHelper.missingJreGuidance(majorVersion = 8, availableRuntimes = listOf(17, 21))
        assertNotNull(msg)
        assertTrue(msg!!.contains("Java 8"))
        assertTrue(msg.contains("currently missing"))
    }

    @Test
    fun missingJreGuidance_returnsNullWhenJava17Present() {
        assertNull(NsRuntimeHelper.missingJreGuidance(majorVersion = 17, availableRuntimes = listOf(17, 21)))
    }

    @Test
    fun missingJreGuidance_returnsMessageForJava25WhenAbsent() {
        val msg = NsRuntimeHelper.missingJreGuidance(majorVersion = 25, availableRuntimes = listOf(17, 21))
        assertNotNull(msg)
        assertTrue(msg!!.contains("Java 25"))
        assertTrue(msg.contains("not bundled"))
    }

    @Test
    fun missingJreGuidance_returnsNullOnceUserImportsJava8() {
        assertNull(NsRuntimeHelper.missingJreGuidance(majorVersion = 8, availableRuntimes = listOf(8, 17, 21)))
    }

    @Test
    fun isApiKeyConfigured_rejectsBlankNullAndDummy() {
        assertFalse(NsRuntimeHelper.isApiKeyConfigured(null))
        assertFalse(NsRuntimeHelper.isApiKeyConfigured(""))
        assertFalse(NsRuntimeHelper.isApiKeyConfigured("   "))
        assertFalse(NsRuntimeHelper.isApiKeyConfigured("DUMMY"))
        assertFalse(NsRuntimeHelper.isApiKeyConfigured("dummy"))
    }

    @Test
    fun isApiKeyConfigured_acceptsValidKey() {
        assertTrue(NsRuntimeHelper.isApiKeyConfigured("12345678-abcd-ef00-1234-567890abcdef"))
    }

    @Test
    fun requiresStrictJava8_onlyTrueFor8() {
        assertTrue(NsRuntimeHelper.requiresStrictJava8(8))
        assertFalse(NsRuntimeHelper.requiresStrictJava8(17))
        assertFalse(NsRuntimeHelper.requiresStrictJava8(21))
    }

    @Test
    fun resolvePlayAction_routesEmptyAccountFirst() {
        assertEquals(
            PlayAction.NeedsAccount,
            NsPlayHubState.resolvePlayAction(hasAccount = false, hasVersion = false, missingJreMajor = null)
        )
    }

    @Test
    fun resolvePlayAction_routesEmptyVersionSecond() {
        assertEquals(
            PlayAction.NeedsInstance,
            NsPlayHubState.resolvePlayAction(hasAccount = true, hasVersion = false, missingJreMajor = null)
        )
    }

    @Test
    fun resolvePlayAction_routesMissingJreBeforeLaunch() {
        assertEquals(
            PlayAction.MissingJre(8),
            NsPlayHubState.resolvePlayAction(hasAccount = true, hasVersion = true, missingJreMajor = 8)
        )
    }

    @Test
    fun resolvePlayAction_launchesWhenReady() {
        assertEquals(
            PlayAction.Launch,
            NsPlayHubState.resolvePlayAction(hasAccount = true, hasVersion = true, missingJreMajor = null)
        )
    }

    @Test
    fun resolveEffectiveValue_distinguishesOverrideFromGlobal() {
        val inherited = NsPlayHubState.resolveEffectiveValue(overrideValue = null, globalDefault = 4096)
        assertEquals(4096, inherited.value)
        assertFalse(inherited.isOverridden)

        val overridden = NsPlayHubState.resolveEffectiveValue(overrideValue = 6144, globalDefault = 4096)
        assertEquals(6144, overridden.value)
        assertTrue(overridden.isOverridden)
    }

    @Test
    fun resolveEffectiveString_treatsBlankAsInherited() {
        val inherited = NsPlayHubState.resolveEffectiveString(overrideValue = "   ", globalDefault = "Internal-21")
        assertEquals("Internal-21", inherited.value)
        assertFalse(inherited.isOverridden)

        val overridden = NsPlayHubState.resolveEffectiveString(overrideValue = "Internal-17", globalDefault = "Internal-21")
        assertEquals("Internal-17", overridden.value)
        assertTrue(overridden.isOverridden)
    }

    @Test
    fun resolveMissingRuntimeForLaunch_rejectsMissingCustomOverride() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "Internal-8",
            manifestJavaMajor = 21,
            isBabric = false,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNotNull(msg)
        assertTrue(msg!!.contains("Internal-8"))
    }

    @Test
    fun resolveMissingRuntimeForLaunch_allowsPresentCustomOverride() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "Internal-17",
            manifestJavaMajor = 8,
            isBabric = false,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNull(msg)
    }

    @Test
    fun resolveMissingRuntimeForLaunch_rejectsMissingJava25Snapshot() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "",
            manifestJavaMajor = 25,
            isBabric = false,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNotNull(msg)
        assertTrue(msg!!.contains("Java 25"))
    }

    @Test
    fun resolveMissingRuntimeForLaunch_allowsJava21For121() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "",
            manifestJavaMajor = 21,
            isBabric = false,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNull(msg)
    }

    @Test
    fun resolveMissingRuntimeForLaunch_requiresJava8WhenAbsent() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "",
            manifestJavaMajor = 8,
            isBabric = false,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNotNull(msg)
        assertTrue(msg!!.contains("Java 8"))
    }

    @Test
    fun resolveMissingRuntimeForLaunch_babricUsesJava17() {
        val msg = NsRuntimeHelper.resolveMissingRuntimeForLaunch(
            versionRuntimeOverride = "",
            manifestJavaMajor = 8,
            isBabric = true,
            availableRuntimes = mapOf("Internal-17" to 17, "Internal-21" to 21)
        )
        assertNull(msg)
    }

    @Test
    fun missingCurseForgeMessage_mentionsKeyAndModrinth() {
        val msg = NsRuntimeHelper.missingCurseForgeMessage()
        assertTrue(msg.contains("CURSEFORGE_API_KEY"))
        assertTrue(msg.contains("Modrinth"))
    }

    @Test
    fun powerProfile_resolveJvmArgsUsesCustomArgsWhenProvided() {
        val custom = "-XX:+UseZGC -DsomeFlag=1"
        assertEquals(custom, PowerProfile.resolveJvmArgs(custom, PowerProfile.SAVER))
    }

    @Test
    fun powerProfile_resolveJvmArgsUsesProfileFlagsWhenBlank() {
        val flags = PowerProfile.resolveJvmArgs("   ", PowerProfile.BALANCED)
        assertTrue(flags.contains("-XX:+UseG1GC"))
        assertTrue(flags.contains("-XX:MaxGCPauseMillis=50"))
    }

    @Test
    fun powerProfile_defaultsFavorBatteryAndCoolThermals() {
        assertTrue(PowerProfile.SAVER.sustainedPerformance)
        assertFalse(PowerProfile.SAVER.requestMaxRefreshRate)
        assertEquals(75, PowerProfile.SAVER.resolutionRatio)

        assertTrue(PowerProfile.BALANCED.sustainedPerformance)
        assertFalse(PowerProfile.BALANCED.requestMaxRefreshRate)
        assertEquals(85, PowerProfile.BALANCED.resolutionRatio)

        assertFalse(PowerProfile.PERFORMANCE.sustainedPerformance)
        assertTrue(PowerProfile.PERFORMANCE.requestMaxRefreshRate)
        assertEquals(100, PowerProfile.PERFORMANCE.resolutionRatio)
    }

    @Test
    fun pickAutoRuntimeName_enforcesJava8OverNewerGlobalDefault() {
        assertEquals(
            "Internal-8",
            NsRuntimeHelper.pickAutoRuntimeName(
                currentRuntimeName = "Internal-17",
                currentMajorVersion = 17,
                targetMajorVersion = 8,
                exactJava8Name = "Internal-8",
                nearestTargetName = "Internal-8"
            )
        )
    }

    @Test
    fun pickAutoRuntimeName_upgradesFromJava8ToJava21ForModernMc() {
        assertEquals(
            "Internal-21",
            NsRuntimeHelper.pickAutoRuntimeName(
                currentRuntimeName = "Internal-8",
                currentMajorVersion = 8,
                targetMajorVersion = 21,
                exactJava8Name = "Internal-8",
                nearestTargetName = "Internal-21"
            )
        )
    }

    @Test
    fun formatRamMb_formatsCleanlyWithoutNoisyDecimals() {
        assertEquals("4 GB", NsRuntimeHelper.formatRamMb(4096))
        assertEquals("2.5 GB", NsRuntimeHelper.formatRamMb(2560))
        assertEquals("1000 MB", NsRuntimeHelper.formatRamMb(1000))
    }

    @Test
    fun storageEngine_formatStorageBytes_formatsUnitsCleanly() {
        assertEquals("0 B", NsStorageEngine.formatStorageBytes(0L))
        assertEquals("512 B", NsStorageEngine.formatStorageBytes(512L))
        assertEquals("2 KB", NsStorageEngine.formatStorageBytes(2048L))
        assertEquals("1.5 MB", NsStorageEngine.formatStorageBytes(1536L * 1024L))
        assertEquals("2.00 GB", NsStorageEngine.formatStorageBytes(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun storageEngine_shouldAutoClean_respectsThresholdAndToggles() {
        val belowThreshold = NsStorageEngine.LOW_STORAGE_THRESHOLD_BYTES - 1L
        val aboveThreshold = NsStorageEngine.LOW_STORAGE_THRESHOLD_BYTES + 1L
        assertTrue(NsStorageEngine.shouldAutoClean(belowThreshold, autoCleanEnabled = true, autoCleanOnStartup = false))
        assertFalse(NsStorageEngine.shouldAutoClean(belowThreshold, autoCleanEnabled = false, autoCleanOnStartup = false))
        assertFalse(NsStorageEngine.shouldAutoClean(aboveThreshold, autoCleanEnabled = true, autoCleanOnStartup = false))
        assertTrue(NsStorageEngine.shouldAutoClean(aboveThreshold, autoCleanEnabled = false, autoCleanOnStartup = true))
    }

    @Test
    fun storageEngine_safeClearCachesAndOldLogs_preservesWorldsModsAndFreshLogs() {
        val tempRoot = java.nio.file.Files.createTempDirectory("ns_storage_test").toFile()
        try {
            val cacheDir = java.io.File(tempRoot, "cache").apply { mkdirs() }
            val logDir = java.io.File(tempRoot, "logs").apply { mkdirs() }
            val savesDir = java.io.File(tempRoot, "saves/world1").apply { mkdirs() }
            val modsDir = java.io.File(tempRoot, "mods").apply { mkdirs() }

            val now = 1_700_000_000_000L
            val staleCache = java.io.File(cacheDir, "tmp.bin").apply { writeBytes(ByteArray(128)) }
            val oldLog = java.io.File(logDir, "old.log").apply {
                writeBytes(ByteArray(64))
                setLastModified(now - 10L * NsStorageEngine.MILLIS_PER_DAY)
            }
            val freshLog = java.io.File(logDir, "latest.log").apply {
                writeBytes(ByteArray(32))
                setLastModified(now - 1L * NsStorageEngine.MILLIS_PER_DAY)
            }
            val worldFile = java.io.File(savesDir, "level.dat").apply { writeBytes(ByteArray(256)) }
            val modFile = java.io.File(modsDir, "sodium.jar").apply { writeBytes(ByteArray(512)) }

            val freed = NsStorageEngine.safeClearCachesAndOldLogs(
                cacheDirs = listOf(cacheDir),
                logDirs = listOf(logDir),
                maxLogAgeDays = 7,
                nowMillis = now
            )

            assertEquals(192L, freed)
            assertFalse(staleCache.exists())
            assertFalse(oldLog.exists())
            assertTrue(cacheDir.exists())
            assertTrue(freshLog.exists())
            assertTrue(worldFile.exists())
            assertTrue(modFile.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun storageEngine_computeUnusedRuntimes_flagsUnusedCorrectly() {
        val result = NsStorageEngine.computeUnusedRuntimes(
            installed = listOf("Internal-8" to 8, "Internal-17" to 17, "Internal-21" to 21, "Custom-25" to 25),
            versionOverrides = listOf("Internal-17"),
            requiredMajors = listOf(21),
            globalDefaultRuntime = "",
            sizeProvider = { 100L }
        )
        val byName = result.associateBy { it.name }
        assertTrue(byName["Internal-17"]!!.isUsed)
        assertTrue(byName["Internal-21"]!!.isUsed)
        assertFalse(byName["Internal-8"]!!.isUsed)
        assertTrue(byName["Internal-8"]!!.isBundled)
        assertFalse(byName["Custom-25"]!!.isUsed)
        assertFalse(byName["Custom-25"]!!.isBundled)
    }

    @Test
    fun deviceMonitor_recommendsSaverAndVeryLowWhenWarmOrLowBattery() {
        assertEquals(PowerProfile.VERY_LOW, NsDeviceMonitor.recommendPowerProfile(80, isCharging = true, tempCelsius = 42.5f))
        assertEquals(PowerProfile.VERY_LOW, NsDeviceMonitor.recommendPowerProfile(15, isCharging = false, tempCelsius = 33.0f))
        assertEquals(PowerProfile.SAVER, NsDeviceMonitor.recommendPowerProfile(80, isCharging = true, tempCelsius = 40.0f))
        assertEquals(PowerProfile.SAVER, NsDeviceMonitor.recommendPowerProfile(20, isCharging = false, tempCelsius = 33.0f))
        assertEquals(PowerProfile.BALANCED, NsDeviceMonitor.recommendPowerProfile(20, isCharging = true, tempCelsius = 33.0f))
        assertEquals(PowerProfile.BALANCED, NsDeviceMonitor.recommendPowerProfile(75, isCharging = false, tempCelsius = 34.0f))
        assertEquals(PowerProfile.VERY_LOW, NsDeviceMonitor.suggestProfileSwitch(15, isCharging = false, tempCelsius = 32f, currentProfile = PowerProfile.BALANCED))
        assertNull(NsDeviceMonitor.suggestProfileSwitch(20, isCharging = false, tempCelsius = 32f, currentProfile = PowerProfile.VERY_LOW))
        assertNull(NsDeviceMonitor.suggestProfileSwitch(20, isCharging = false, tempCelsius = 32f, currentProfile = PowerProfile.SAVER))
        assertEquals(PowerProfile.BALANCED, NsDeviceMonitor.suggestProfileSwitch(90, isCharging = true, tempCelsius = 32f, currentProfile = PowerProfile.VERY_LOW))
        assertEquals(PowerProfile.BALANCED, NsDeviceMonitor.suggestProfileSwitch(90, isCharging = true, tempCelsius = 32f, currentProfile = PowerProfile.SAVER))
    }

    @Test
    fun favoriteServers_addParseDedupeAndRemove() {
        val added = NsFavoriteServers.addServer(emptyList(), "Hypixel", "mc.hypixel.net")
        val deduped = NsFavoriteServers.addServer(added, "Dup", "MC.HYPIXEL.NET")
        val withDefaultName = NsFavoriteServers.addServer(deduped, "  ", "play.example.com:25565")
        val encoded = NsFavoriteServers.encodeServers(withDefaultName)
        val parsed = NsFavoriteServers.parseServers(encoded)
        assertEquals(2, parsed.size)
        assertEquals("Hypixel", parsed[0].name)
        assertEquals("play.example.com:25565", parsed[1].name)
        assertTrue(NsFavoriteServers.parseServers("{bad json").isEmpty())
        val removed = NsFavoriteServers.removeServer(parsed, "mc.hypixel.net")
        assertEquals(1, removed.size)
        assertEquals("play.example.com:25565", removed[0].address)
    }

    @Test
    fun modpackPreset_resolvesLoadersAndDetectsInstalledSlugs() {
        assertEquals("fabric", NsModpackPreset.resolveLoaderSlug(com.movtery.zalithlauncher.game.addons.modloader.ModLoader.FABRIC))
        assertEquals("quilt", NsModpackPreset.resolveLoaderSlug(com.movtery.zalithlauncher.game.addons.modloader.ModLoader.QUILT))
        assertNull(NsModpackPreset.resolveLoaderSlug(com.movtery.zalithlauncher.game.addons.modloader.ModLoader.FORGE))
        assertTrue(NsModpackPreset.isModSlugAlreadyInstalled(listOf("ferritecore-7.0.0-fabric.jar"), "ferrite-core"))
        assertTrue(NsModpackPreset.isModSlugAlreadyInstalled(listOf("Sodium-fabric-0.6.0.jar.disabled"), "sodium"))
        assertTrue(NsModpackPreset.isModSlugAlreadyInstalled(listOf("lithium-fabric-mc1.21.1-0.13.0.jar"), "lithium"))
        assertFalse(NsModpackPreset.isModSlugAlreadyInstalled(listOf("sodium-extra-0.6.0.jar"), "sodium"))
        assertFalse(NsModpackPreset.isModSlugAlreadyInstalled(listOf("sodium-options-api-1.0.0.jar"), "sodium"))
        assertFalse(NsModpackPreset.isModSlugAlreadyInstalled(listOf("iris-1.8.0.jar"), "sodium"))
    }

    @Test
    fun ltwRenderer_exposesOpenGles3ContractForBridges() {
        val ltw = com.movtery.zalithlauncher.game.renderer.renderers.LTWRenderer
        assertTrue(ltw.getRendererId().startsWith("opengles"))
        assertEquals("libltw.so", ltw.getRendererLibrary())
        assertEquals("libltw.so", ltw.getRendererEGL())
        assertTrue(ltw.supportsSfpewByDefault())
        assertEquals("3", ltw.getRendererEnv().value["LIBGL_ES"])
    }

    @Test
    fun driverPluginManager_hasDistinctSystemAndTurnipIds() {
        val sysId = com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager.SYSTEM_DRIVER_ID
        val turnipId = com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager.TURNIP_DRIVER_ID
        assertTrue(sysId.isNotBlank() && turnipId.isNotBlank())
        assertFalse(sysId == turnipId)
    }

    @Test
    fun nsMotion_computesDirectionalTabGlides() {
        val motion = com.movtery.zalithlauncher.ui.screens.NsMotion
        assertEquals(1, motion.tabDirection(0, 2))
        assertEquals(-1, motion.tabDirection(3, 1))
        assertEquals(0, motion.tabDirection(1, 1))
        assertEquals(0, motion.tabDirection(null, 2))
    }

    @Test
    fun communityUrls_matchNovaSlayerLinks() {
        assertEquals("https://discord.gg/VTU9XYJeqR", com.movtery.zalithlauncher.path.URL_DISCORD)
        assertEquals("https://youtube.com/@novaslayeryt", com.movtery.zalithlauncher.path.URL_YOUTUBE)
        assertEquals("https://github.com/Nova-Slayer/NS-Launcher", com.movtery.zalithlauncher.path.URL_PROJECT)
    }

    @Test
    fun crashDoctor_diagnosesCommonFailures() {
        val javaErr = NsCrashDoctor.diagnoseCrash("java.lang.UnsupportedClassVersionError: compiled by class file version 65.0")
        assertNotNull(javaErr)
        assertEquals(CrashFixAction.SwitchJava(21), javaErr!!.action)

        val oomErr = NsCrashDoctor.diagnoseCrash("java.lang.OutOfMemoryError: Java heap space")
        assertEquals(CrashCategory.OUT_OF_MEMORY, oomErr!!.category)

        val enospc = NsCrashDoctor.diagnoseCrash("IOException: No space left on device")
        assertEquals(CrashFixAction.OpenStorage, enospc!!.action)

        val depErr = NsCrashDoctor.diagnoseCrash("Mod resolution failed: requires fabric-api")
        assertEquals(CrashFixAction.OpenMods("fabric-api"), depErr!!.action)

        val glErr = NsCrashDoctor.diagnoseCrash("GLFW error 65542: Failed to create OpenGL context")
        assertEquals(CrashFixAction.SwitchRenderer, glErr!!.action)
    }

    @Test
    fun autoTuner_computesSafeRamJavaAndRenderer() {
        val recLegacy = NsAutoTuner.computeOptimalConfig(
            AutoTuneInput(totalRamMb = 4096, gpuFamily = GpuFamily.MALI, mcVersion = "1.12.2", loader = null)
        )
        assertEquals(8, recLegacy.javaMajor)
        assertTrue(recLegacy.ramMb in 1024..2560)
        assertEquals("GL4ES", recLegacy.preferredRendererNames.first())

        val recModernAdreno = NsAutoTuner.computeOptimalConfig(
            AutoTuneInput(
                totalRamMb = 8192,
                gpuFamily = GpuFamily.ADRENO,
                mcVersion = "1.21.4",
                loader = com.movtery.zalithlauncher.game.addons.modloader.ModLoader.FABRIC,
                batteryPct = 18,
                isCharging = false,
                tempCelsius = 40.5f
            )
        )
        assertEquals(21, recModernAdreno.javaMajor)
        assertEquals(PowerProfile.SAVER, recModernAdreno.powerProfile)
        assertEquals("LTW (Lightweight)", recModernAdreno.preferredRendererNames.first())
    }

    @Test
    fun optionsOptimizer_updatesOnlyGraphicsKeysAndPreservesOthers() {
        val original = "fov:0.5\nkey_key.forward:key.keyboard.w\nrenderDistance:16\nmaxFps:120\n"
        val tuned = NsOptionsOptimizer.applyOptionsPreset(original, PowerProfile.SAVER)
        assertTrue(tuned.contains("fov:0.5"))
        assertTrue(tuned.contains("key_key.forward:key.keyboard.w"))
        assertTrue(tuned.contains("renderDistance:6"))
        assertTrue(tuned.contains("maxFps:40"))
        assertTrue(tuned.contains("particles:2"))
        assertTrue(tuned.contains("renderClouds:false"))

        val veryLow = NsOptionsOptimizer.applyOptionsPreset(original, PowerProfile.VERY_LOW)
        assertTrue(veryLow.contains("renderDistance:4"))
        assertTrue(veryLow.contains("simulationDistance:4"))
        assertTrue(veryLow.contains("maxFps:30"))
        assertTrue(veryLow.contains("entityDistanceScaling:0.5"))
        assertTrue(veryLow.contains("renderClouds:false"))
        assertTrue(veryLow.contains("entityShadows:false"))
        assertTrue(veryLow.contains("ao:false"))
        assertEquals(50, PowerProfile.VERY_LOW.resolutionRatio)
        assertTrue(PowerProfile.VERY_LOW.sustainedPerformance)
        assertFalse(PowerProfile.VERY_LOW.requestMaxRefreshRate)
    }

    @Test
    fun autoTuner_excludesRemovedKryptonRenderer() {
        val recLegacy = NsAutoTuner.computeOptimalConfig(
            AutoTuneInput(totalRamMb = 4096, gpuFamily = GpuFamily.MALI, mcVersion = "1.12.2", loader = null)
        )
        val recModern = NsAutoTuner.computeOptimalConfig(
            AutoTuneInput(totalRamMb = 8192, gpuFamily = GpuFamily.MALI, mcVersion = "1.21.4", loader = null)
        )
        assertFalse(recLegacy.preferredRendererNames.any { it.contains("Krypton", ignoreCase = true) })
        assertFalse(recModern.preferredRendererNames.any { it.contains("Krypton", ignoreCase = true) })
    }

    @Test
    fun modScanner_warnsShadersInVeryLowMode() {
        val report = NsModScanner.scanMods(
            modFileNames = emptyList(),
            shaderFileNames = listOf("Complementary.zip"),
            loader = null,
            powerProfile = PowerProfile.VERY_LOW
        )
        assertTrue(report.issues.any { it.title.contains("Shaders present") })
    }

    @Test
    fun modScanner_detectsDuplicatesConflictsAndMissingFabricApi() {
        val report = NsModScanner.scanMods(
            modFileNames = listOf(
                "sodium-fabric-0.5.8.jar",
                "sodium-fabric-0.6.0.jar",
                "OptiFine_1.20.1.jar",
                "iris-mc1.20.1.jar",
                "journeymap-1.20.1.jar"
            ),
            shaderFileNames = listOf("BSL_v8.zip"),
            loader = com.movtery.zalithlauncher.game.addons.modloader.ModLoader.FABRIC,
            powerProfile = PowerProfile.SAVER
        )
        assertTrue(report.issues.any { it.title.contains("Duplicate mod: sodium") })
        assertTrue(report.issues.any { it.title.contains("OptiFine conflicts") })
        assertTrue(report.issues.any { it.title.contains("Fabric API") })
        assertTrue(report.issues.any { it.title.contains("Shaders present") })
    }

    @Test
    fun setupCode_roundTripsAndRejectsGarbage() {
        val preset = NsSetupPreset(
            name = "Nova FPS Pack",
            mcVersion = "1.21.4",
            loader = "fabric",
            powerProfile = PowerProfile.BALANCED.name,
            rendererName = "LTW (Lightweight)",
            ramMb = 3072,
            modSlugs = listOf("sodium", "lithium", "ferrite-core", "entityculling")
        )
        val code = NsSetupCode.encodeSetupCode(preset)
        assertTrue(code.startsWith("NS1:"))
        val decoded = NsSetupCode.decodeSetupCode(code)
        assertNotNull(decoded)
        assertEquals("Nova FPS Pack", decoded!!.name)
        assertEquals(3072, decoded.ramMb)
        assertEquals(4, decoded.modSlugs.size)
        assertNull(NsSetupCode.decodeSetupCode("BAD:123"))
        assertNull(NsSetupCode.decodeSetupCode("NS1:%%%invalid%%%"))
    }

    @Test
    fun serverPing_parsesHostPortAndIpv6() {
        assertEquals("mc.hypixel.net" to 25565, NsServerPing.parseHostPort("mc.hypixel.net"))
        assertEquals("play.example.com" to 19132, NsServerPing.parseHostPort("play.example.com:19132"))
        assertEquals("::1" to 25565, NsServerPing.parseHostPort("[::1]"))
        assertEquals("::1" to 25570, NsServerPing.parseHostPort("[::1]:25570"))
        assertNull(NsServerPing.parseHostPort("bad:99999"))
        assertNull(NsServerPing.parseHostPort("   "))
    }

    @Test
    fun worldBackup_createsRotatesAndRestores() {
        val tempRoot = java.nio.file.Files.createTempDirectory("ns_backup_test").toFile()
        try {
            val worldDir = java.io.File(tempRoot, "saves/MyWorld").apply { mkdirs() }
            java.io.File(worldDir, "level.dat").writeText("world-data-v1")
            java.io.File(worldDir, "session.lock").writeText("lock")

            val b1 = NsWorldBackup.createBackup(tempRoot, "MyWorld", maxKeep = 2, nowMillis = 1_700_000_000_000L)
            val b2 = NsWorldBackup.createBackup(tempRoot, "MyWorld", maxKeep = 2, nowMillis = 1_700_000_010_000L)
            val b3 = NsWorldBackup.createBackup(tempRoot, "MyWorld", maxKeep = 2, nowMillis = 1_700_000_020_000L)
            assertNotNull(b1)
            assertNotNull(b2)
            assertNotNull(b3)
            val remaining = NsWorldBackup.listBackups(tempRoot)
            assertEquals(2, remaining.size)

            java.io.File(worldDir, "level.dat").writeText("corrupted")
            assertTrue(NsWorldBackup.restoreBackup(tempRoot, b3!!))
            assertEquals("world-data-v1", java.io.File(worldDir, "level.dat").readText())
            java.util.zip.ZipFile(b3).use { zf ->
                assertNull(zf.getEntry("session.lock"))
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun crashDoctor_parsesVersionedDependencyAndLargeBoundedLog() {
        val depErr = NsCrashDoctor.diagnoseCrash(
            "Mod resolution failed: mod foo requires version 0.100.0 or later of fabric-api"
        )
        assertNotNull(depErr)
        assertEquals(CrashFixAction.OpenMods("fabric-api"), depErr!!.action)

        val tempRoot = java.nio.file.Files.createTempDirectory("ns_crash_test").toFile()
        try {
            val logsDir = java.io.File(tempRoot, "logs").apply { mkdirs() }
            val filler = "INFO [main/INFO] tick filler line for bounded scan test\n".repeat(4000)
            java.io.File(logsDir, "latest.log").writeText(
                filler + "\njava.lang.OutOfMemoryError: Java heap space\n"
            )
            val diag = NsCrashDoctor.scanLatestCrash(gameDir = tempRoot, launcherCrashFile = null)
            assertNotNull(diag)
            assertEquals(CrashCategory.OUT_OF_MEMORY, diag!!.category)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun worldBackup_sameTimestampUniqueAndCorruptRestoreSafe() {
        val tempRoot = java.nio.file.Files.createTempDirectory("ns_backup_edge_test").toFile()
        try {
            val worldDir = java.io.File(tempRoot, "saves/EdgeWorld").apply { mkdirs() }
            val levelDat = java.io.File(worldDir, "level.dat").apply { writeText("good-world") }

            val fixedNow = 1_700_000_000_000L
            val b1 = NsWorldBackup.createBackup(tempRoot, "EdgeWorld", maxKeep = 5, nowMillis = fixedNow)
            val b2 = NsWorldBackup.createBackup(tempRoot, "EdgeWorld", maxKeep = 5, nowMillis = fixedNow)
            assertNotNull(b1)
            assertNotNull(b2)
            assertFalse(b1!!.absolutePath == b2!!.absolutePath)
            assertEquals(2, NsWorldBackup.listBackups(tempRoot).size)

            val corruptZip = java.io.File(tempRoot, "${NsWorldBackup.BACKUPS_FOLDER}/EdgeWorld__corrupt.zip")
            corruptZip.writeText("not-a-zip")
            assertFalse(NsWorldBackup.restoreBackup(tempRoot, corruptZip))
            assertEquals("good-world", levelDat.readText())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun modScanner_acceptsLegacyFabricApiJarName() {
        val report = NsModScanner.scanMods(
            modFileNames = listOf(
                "fabric-0.92.0+1.20.1.jar",
                "sodium-fabric-0.5.8.jar",
                "journeymap-1.20.1.jar"
            ),
            shaderFileNames = emptyList(),
            loader = com.movtery.zalithlauncher.game.addons.modloader.ModLoader.FABRIC,
            powerProfile = PowerProfile.BALANCED
        )
        assertFalse(report.issues.any { it.title.contains("Fabric API") })
    }
}
