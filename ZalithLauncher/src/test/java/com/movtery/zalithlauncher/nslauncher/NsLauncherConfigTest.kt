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
    fun missingJreGuidance_returnsMessageForUnbundledJava8WhenAbsent() {
        val msg = NsRuntimeHelper.missingJreGuidance(majorVersion = 8, availableRuntimes = listOf(17, 21))
        assertNotNull(msg)
        assertTrue(msg!!.contains("Java 8"))
        assertTrue(msg.contains("not bundled"))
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
}
