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

sealed interface PlayAction {
    data object NeedsAccount : PlayAction
    data object NeedsInstance : PlayAction
    data class MissingJre(val majorVersion: Int) : PlayAction
    data object Launch : PlayAction
}

data class EffectiveValue<T>(
    val value: T,
    val isOverridden: Boolean
)

/**
 * Pure state helpers for the NS Launcher Minimal Gaming Hub Play screen.
 */
object NsPlayHubState {
    fun resolvePlayAction(
        hasAccount: Boolean,
        hasVersion: Boolean,
        missingJreMajor: Int?
    ): PlayAction = when {
        !hasAccount -> PlayAction.NeedsAccount
        !hasVersion -> PlayAction.NeedsInstance
        missingJreMajor != null -> PlayAction.MissingJre(missingJreMajor)
        else -> PlayAction.Launch
    }

    fun <T> resolveEffectiveValue(overrideValue: T?, globalDefault: T): EffectiveValue<T> =
        if (overrideValue != null) {
            EffectiveValue(value = overrideValue, isOverridden = true)
        } else {
            EffectiveValue(value = globalDefault, isOverridden = false)
        }

    fun resolveEffectiveString(overrideValue: String?, globalDefault: String): EffectiveValue<String> {
        val trimmed = overrideValue?.trim()
        return if (!trimmed.isNullOrEmpty()) {
            EffectiveValue(value = trimmed, isOverridden = true)
        } else {
            EffectiveValue(value = globalDefault, isOverridden = false)
        }
    }
}
