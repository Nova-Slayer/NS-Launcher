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

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

data class ServerPingResult(
    val online: Boolean,
    val latencyMs: Long = -1L
)

/**
 * Lightweight zero-dependency Minecraft Server List Ping (SLP 1.7+) client.
 * Parses `host` or `host:port` (defaults to 25565) with a strict 2.5s timeout.
 */
object NsServerPing {
    const val DEFAULT_PORT = 25565
    private const val TIMEOUT_MS = 2500

    fun parseHostPort(address: String): Pair<String, Int>? {
        val clean = address.trim()
        if (clean.isEmpty()) return null
        return if (clean.startsWith("[")) {
            val endBracket = clean.indexOf(']')
            if (endBracket <= 1) return null
            val host = clean.substring(1, endBracket)
            val portPart = clean.substring(endBracket + 1)
            val port = if (portPart.startsWith(":")) {
                portPart.removePrefix(":").toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            } else DEFAULT_PORT
            host to port
        } else {
            val lastColon = clean.lastIndexOf(':')
            if (lastColon > 0 && clean.indexOf(':') == lastColon) {
                val host = clean.substring(0, lastColon).trim()
                val port = clean.substring(lastColon + 1).trim().toIntOrNull()
                    ?.takeIf { it in 1..65535 } ?: return null
                if (host.isEmpty()) return null
                host to port
            } else {
                clean to DEFAULT_PORT
            }
        }
    }

    fun ping(address: String, timeoutMs: Int = TIMEOUT_MS): ServerPingResult {
        val (host, port) = parseHostPort(address) ?: return ServerPingResult(online = false)
        return runCatching {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.soTimeout = timeoutMs
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val out = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())

                // Build Handshake packet (packet id 0x00, proto 765, host, port, next state = 1 status)
                val handshake = ByteArrayOutputStream()
                val hsOut = DataOutputStream(handshake)
                writeVarInt(hsOut, 0x00)
                writeVarInt(hsOut, 765)
                val hostBytes = host.toByteArray(StandardCharsets.UTF_8)
                writeVarInt(hsOut, hostBytes.size)
                hsOut.write(hostBytes)
                hsOut.writeShort(port)
                writeVarInt(hsOut, 1)

                val hsBytes = handshake.toByteArray()
                writeVarInt(out, hsBytes.size)
                out.write(hsBytes)

                // Status Request packet (length 1, packet id 0x00)
                writeVarInt(out, 1)
                writeVarInt(out, 0x00)
                out.flush()

                // Read Status Response length + packet id (0x00)
                val packetLen = readVarInt(input)
                val packetId = readVarInt(input)
                if (packetLen <= 0 || packetId != 0x00) {
                    return@use ServerPingResult(online = false)
                }
                val jsonLen = readVarInt(input)
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                if (jsonLen >= 0) ServerPingResult(online = true, latencyMs = latency)
                else ServerPingResult(online = false)
            }
        }.getOrDefault(ServerPingResult(online = false))
    }

    internal fun writeVarInt(out: DataOutputStream, value: Int) {
        var v = value
        while (true) {
            if ((v and -0x80) == 0) {
                out.writeByte(v)
                return
            }
            out.writeByte((v and 0x7F) or 0x80)
            v = v ushr 7
        }
    }

    internal fun readVarInt(input: DataInputStream): Int {
        var numRead = 0
        var result = 0
        while (true) {
            val read = input.readByte().toInt()
            val value = read and 0x7F
            result = result or (value shl (7 * numRead))
            numRead++
            if (numRead > 5) throw IllegalArgumentException("VarInt too big")
            if ((read and 0x80) == 0) return result
        }
    }
}
