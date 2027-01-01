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

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class FavoriteServer(
    val name: String,
    val address: String
)

/**
 * Pure persistence helpers for Quick Server Join favorites on the Play Hub.
 */
object NsFavoriteServers {
    const val MAX_SERVERS = 12

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val serializer = ListSerializer(FavoriteServer.serializer())

    fun parseServers(rawJson: String): List<FavoriteServer> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(serializer, rawJson)
                .filter { it.address.isNotBlank() }
                .take(MAX_SERVERS)
        }.getOrDefault(emptyList())
    }

    fun encodeServers(servers: List<FavoriteServer>): String =
        json.encodeToString(serializer, servers.take(MAX_SERVERS))

    fun addServer(
        current: List<FavoriteServer>,
        name: String,
        address: String
    ): List<FavoriteServer> {
        val cleanAddress = address.trim()
        if (cleanAddress.isEmpty()) return current
        if (current.any { it.address.equals(cleanAddress, ignoreCase = true) }) return current
        val cleanName = name.trim().ifEmpty { cleanAddress }
        return (current + FavoriteServer(name = cleanName, address = cleanAddress)).take(MAX_SERVERS)
    }

    fun removeServer(
        current: List<FavoriteServer>,
        address: String
    ): List<FavoriteServer> = current.filterNot { it.address.equals(address.trim(), ignoreCase = true) }
}
