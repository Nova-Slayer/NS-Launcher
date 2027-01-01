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
}
