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

import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class NsSetupPreset(
    val name: String,
    val mcVersion: String,
    val loader: String = "vanilla",
    val powerProfile: String = PowerProfile.BALANCED.name,
    val rendererName: String = "",
    val ramMb: Int = 2048,
    val modSlugs: List<String> = emptyList(),
    val author: String = "Nova Slayer"
)

/**
 * Compact, pasteable setup recipe (`NS1:<base64url>`) for sharing lag-free Nova Slayer
 * configurations across Discord and YouTube with zero giant ZIP exports.
 */
object NsSetupCode {
    const val PREFIX = "NS1:"
    const val MAX_MOD_SLUGS = 64

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeSetupCode(preset: NsSetupPreset): String {
        val clean = preset.copy(
            name = preset.name.trim().ifEmpty { "NS Setup" }.take(48),
            mcVersion = preset.mcVersion.trim().take(24),
            loader = preset.loader.trim().lowercase().take(24),
            rendererName = preset.rendererName.trim().take(48),
            ramMb = preset.ramMb.coerceIn(512, 16384),
            modSlugs = preset.modSlugs.map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_MOD_SLUGS),
            author = preset.author.trim().ifEmpty { "Nova Slayer" }.take(32)
        )
        val payload = json.encodeToString(NsSetupPreset.serializer(), clean)
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payload.toByteArray(StandardCharsets.UTF_8))
        return "$PREFIX$encoded"
    }

    fun decodeSetupCode(raw: String): NsSetupPreset? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        val b64 = trimmed.removePrefix(PREFIX).trim()
        if (b64.isEmpty() || b64.length > 16_384) return null
        return runCatching {
            val decodedBytes = Base64.getUrlDecoder().decode(b64)
            val decodedJson = String(decodedBytes, StandardCharsets.UTF_8)
            val preset = json.decodeFromString(NsSetupPreset.serializer(), decodedJson)
            if (preset.mcVersion.isBlank()) return@runCatching null
            preset.copy(
                name = preset.name.trim().ifEmpty { "Imported Setup" }.take(48),
                ramMb = preset.ramMb.coerceIn(512, 16384),
                modSlugs = preset.modSlugs.map { it.trim().lowercase() }
                    .filter { it.matches(Regex("^[a-z0-9][a-z0-9_-]{1,63}$")) }
                    .distinct()
                    .take(MAX_MOD_SLUGS)
            )
        }.getOrNull()
    }
}
