/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TaskFlowType
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.version.installed.cleanup.GameAssetCleaner
import com.movtery.zalithlauncher.nslauncher.InstanceStorageInfo
import com.movtery.zalithlauncher.nslauncher.NsStorageEngine
import com.movtery.zalithlauncher.nslauncher.NsWorldBackup
import com.movtery.zalithlauncher.nslauncher.RuntimeUsageInfo
import com.movtery.zalithlauncher.nslauncher.StorageDashboardSnapshot
import com.movtery.zalithlauncher.nslauncher.WorldBackupEntry
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.theme.NsPalette
import com.movtery.zalithlauncher.utils.toastIfConflictingFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StorageManagerScreen(
    onOpenFileManager: (String) -> Unit,
    onOpenJavaManager: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versions by VersionsManager.versions.collectAsState()

    var snapshot by remember { mutableStateOf<StorageDashboardSnapshot?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var assetCleanResult by remember { mutableStateOf<String?>(null) }
    var backupTargetInstance by remember { mutableStateOf<InstanceStorageInfo?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var autoCleanLow by remember { mutableStateOf(LauncherSettings.autoCleanStorage.getValue()) }
    var autoCleanStartup by remember { mutableStateOf(LauncherSettings.autoCleanOnStartup.getValue()) }

    LaunchedEffect(refreshTick, versions) {
        if (snapshot == null) delay(180L)
        isScanning = true
        val result = withContext(Dispatchers.IO) {
            val runtimes = RuntimesManager.getRuntimes()
            val globalJava = GameSettings.javaRuntime.getValue()
            NsStorageEngine.buildDashboardSnapshot(
                context = context,
                versions = versions,
                runtimes = runtimes,
                globalDefaultRuntime = globalJava
            )
        }
        snapshot = result
        isScanning = false
    }

    val runSafeClean: () -> Unit = {
        if (!isCleaning) {
            isCleaning = true
            scope.launch {
                val freed = withContext(Dispatchers.IO) {
                    val retentionDays = LauncherSettings.launcherLogRetentionDays.getValue()
                    NsStorageEngine.safeClearCachesAndOldLogs(
                        cacheDirs = NsStorageEngine.launcherCacheDirs(),
                        logDirs = NsStorageEngine.allLogDirs(context, versions),
                        maxLogAgeDays = retentionDays
                    )
                }
                statusBanner = if (freed > 0L) {
                    "Safe clean freed ${NsStorageEngine.formatStorageBytes(freed)} (worlds & mods untouched)."
                } else {
                    "Already clean — no stale caches or old logs found."
                }
                isCleaning = false
                refreshTick++
            }
        }
    }

    val runCrashClean: () -> Unit = {
        if (!isCleaning) {
            isCleaning = true
            scope.launch {
                val freed = withContext(Dispatchers.IO) {
                    NsStorageEngine.clearCrashLogs(NsStorageEngine.allCrashDirs(context, versions))
                }
                statusBanner = if (freed > 0L) {
                    "Removed crash reports (${NsStorageEngine.formatStorageBytes(freed)} freed)."
                } else {
                    "No crash reports found."
                }
                isCleaning = false
                refreshTick++
            }
        }
    }

    val runUnusedAssetsClean: () -> Unit = {
        if (!TaskSystem.toastIfConflictingFlow(context, TaskFlowType.ASSET_CLEANUP)) {
            GameAssetCleaner(scope = TaskSystem.applicationScope).start(
                onEnd = { count, size ->
                    scope.launch(Dispatchers.Main) {
                        statusBanner = null
                        assetCleanResult = if (count > 0) {
                            "Removed $count unused Minecraft asset files ($size freed)."
                        } else {
                            "No redundant Minecraft asset files found."
                        }
                        refreshTick++
                    }
                },
                onThrowable = { th ->
                    scope.launch(Dispatchers.Main) {
                        statusBanner = null
                        assetCleanResult = "Asset cleanup failed: ${th.message ?: th.javaClass.simpleName}"
                    }
                }
            )
            statusBanner = "Scanning unused Minecraft assets — check task bar below."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Header + Refresh
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SMART STORAGE",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = NsPalette.TextPrimary
                    )
                    Text(
                        text = "Safe cleanup protects worlds, mods, configs & accounts",
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextMuted
                    )
                }
                IconButton(
                    onClick = { refreshTick++ },
                    enabled = !isScanning && !isCleaning
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = NsPalette.Accent
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            tint = NsPalette.TextPrimary
                        )
                    }
                }
            }
        }

        // Status Feedback Banner
        statusBanner?.let { message ->
            item(key = "status") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NsPalette.Elevated,
                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = NsPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { statusBanner = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Dismiss",
                                tint = NsPalette.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        val data = snapshot
        if (data == null) {
            item(key = "loading") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Card,
                    border = BorderStroke(1.dp, NsPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = NsPalette.Accent
                        )
                        Text(
                            text = "Analyzing device storage, instances, and Java runtimes…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NsPalette.TextSecondary
                        )
                    }
                }
            }
        } else {
            // Device Free Space + Low Storage Warning
            item(key = "device") {
                val usedBytes = (data.device.totalBytes - data.device.freeBytes).coerceAtLeast(0L)
                val usedFraction = if (data.device.totalBytes > 0L) {
                    (usedBytes.toFloat() / data.device.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val barColor = when {
                    data.device.isCriticalStorage -> NsPalette.Error
                    data.device.isLowStorage -> NsPalette.Warning
                    else -> NsPalette.Accent
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Card,
                    border = BorderStroke(1.dp, if (data.device.isLowStorage) barColor.copy(alpha = 0.6f) else NsPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Device Storage",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NsPalette.TextPrimary
                                )
                                Text(
                                    text = "${NsStorageEngine.formatStorageBytes(usedBytes)} used of ${NsStorageEngine.formatStorageBytes(data.device.totalBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NsPalette.TextSecondary
                                )
                            }
                            Text(
                                text = "${NsStorageEngine.formatStorageBytes(data.device.freeBytes)} free",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (data.device.isLowStorage) barColor else NsPalette.Ready
                            )
                        }

                        LinearProgressIndicator(
                            progress = { usedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor,
                            trackColor = NsPalette.Pill
                        )

                        if (data.device.isLowStorage) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_warning_filled),
                                    contentDescription = null,
                                    tint = barColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (data.device.isCriticalStorage) {
                                        "Critical storage (< 500 MB free). Clean space before launching or downloading."
                                    } else {
                                        "Low storage (< 1.5 GB free). Run 1-Tap Safe Clean or remove unused runtimes."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor
                                )
                            }
                        }

                        // Quick Cleaner Buttons (compact padding prevents clipping on narrow landscape widths)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = runSafeClean,
                                enabled = !isCleaning,
                                modifier = Modifier.weight(1.25f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NsPalette.Accent,
                                    contentColor = NsPalette.OnAccent
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_auto_delete_outlined),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isCleaning) "Cleaning…" else "1-Tap Safe Clean",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = runUnusedAssetsClean,
                                enabled = !isCleaning,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextPrimary)
                            ) {
                                Text("Clean Assets", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = runCrashClean,
                                enabled = !isCleaning,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextSecondary)
                            ) {
                                Text("Crash Logs", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Breakdown + Auto-Clean side-by-side in landscape
            item(key = "breakdown_and_rules") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bd = data.breakdown
                    val total = bd.totalBytes.coerceAtLeast(1L)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Launcher Breakdown",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NsPalette.TextPrimary
                                )
                                Text(
                                    text = NsStorageEngine.formatStorageBytes(bd.totalBytes),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = NsPalette.TextSecondary
                                )
                            }
                            BreakdownRow("Instances (core)", bd.instancesBytes, total, NsPalette.Accent)
                            BreakdownRow("Mods & Worlds", bd.modsAndWorldsBytes, total, NsPalette.Ready)
                            BreakdownRow("Java Runtimes", bd.runtimesBytes, total, NsPalette.TextMuted)
                            BreakdownRow("Caches (safe)", bd.cacheBytes, total, NsPalette.Warning)
                            BreakdownRow("Logs & Crashes", bd.logsBytes, total, NsPalette.Error)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Auto-Clean Rules",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = NsPalette.TextPrimary
                            )
                            AutoCleanSwitchRow(
                                title = "Low-storage auto-clean",
                                subtitle = "Clear temp caches & old logs when < 1.5 GB free",
                                checked = autoCleanLow,
                                onCheckedChange = {
                                    autoCleanLow = it
                                    LauncherSettings.autoCleanStorage.save(it)
                                }
                            )
                            HorizontalDivider(color = NsPalette.Border)
                            AutoCleanSwitchRow(
                                title = "Clean caches on startup",
                                subtitle = "Trim temp download caches when opening app",
                                checked = autoCleanStartup,
                                onCheckedChange = {
                                    autoCleanStartup = it
                                    LauncherSettings.autoCleanOnStartup.save(it)
                                }
                            )
                        }
                    }
                }
            }

            // Per-Instance Sizes
            item(key = "instances_header") {
                Text(
                    text = "INSTANCES (${data.instances.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (data.instances.isEmpty()) {
                item(key = "instances_empty") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No instances installed yet.",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = NsPalette.TextSecondary
                        )
                    }
                }
            } else {
                items(data.instances, key = { "inst_${it.name}" }) { inst ->
                    InstanceStorageCard(
                        info = inst,
                        onOpenFolder = { onOpenFileManager(inst.gameDir.absolutePath) },
                        onOpenBackups = { backupTargetInstance = inst },
                        onClearLogs = {
                            if (!isCleaning) {
                                isCleaning = true
                                scope.launch {
                                    val freed = withContext(Dispatchers.IO) {
                                        NsStorageEngine.clearInstanceLogs(inst.gameDir)
                                    }
                                    statusBanner = if (freed > 0L) {
                                        "Cleared logs for ${inst.name} (${NsStorageEngine.formatStorageBytes(freed)} freed)."
                                    } else {
                                        "${inst.name} has no logs to clear."
                                    }
                                    isCleaning = false
                                    refreshTick++
                                }
                            }
                        }
                    )
                }
            }

            // Java Runtimes Usage & Unused Detection
            item(key = "runtimes_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JAVA RUNTIMES (${data.runtimes.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = NsPalette.TextMuted
                    )
                    TextButton(onClick = onOpenJavaManager) {
                        Text("Manage Runtimes", color = NsPalette.TextPrimary)
                    }
                }
            }

            items(data.runtimes, key = { "rt_${it.name}" }) { rt ->
                RuntimeUsageCard(info = rt)
            }
        }
    }

    backupTargetInstance?.let { target ->
        WorldBackupsDialog(
            instance = target,
            onDismiss = { backupTargetInstance = null },
            onMessage = { msg ->
                statusBanner = msg
                refreshTick++
            }
        )
    }

    assetCleanResult?.let { msg ->
        AlertDialog(
            onDismissRequest = { assetCleanResult = null },
            containerColor = NsPalette.Card,
            titleContentColor = NsPalette.TextPrimary,
            textContentColor = NsPalette.TextSecondary,
            title = { Text("Asset Cleanup") },
            text = { Text(msg) },
            confirmButton = {
                Button(
                    onClick = { assetCleanResult = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NsPalette.Accent,
                        contentColor = NsPalette.OnAccent
                    )
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    bytes: Long,
    totalBytes: Long,
    color: Color
) {
    val fraction = (bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NsPalette.TextSecondary
            )
            Text(
                text = NsStorageEngine.formatStorageBytes(bytes),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = NsPalette.TextPrimary
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = color,
            trackColor = NsPalette.Pill
        )
    }
}

@Composable
private fun AutoCleanSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = NsPalette.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = NsPalette.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NsPalette.OnAccent,
                checkedTrackColor = NsPalette.Accent,
                uncheckedThumbColor = NsPalette.TextSecondary,
                uncheckedTrackColor = NsPalette.Pill,
                uncheckedBorderColor = NsPalette.BorderStrong
            )
        )
    }
}

@Composable
private fun InstanceStorageCard(
    info: InstanceStorageInfo,
    onOpenFolder: () -> Unit,
    onOpenBackups: () -> Unit,
    onClearLogs: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = info.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NsPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StorageBadge(
                        text = NsStorageEngine.formatStorageBytes(info.totalBytes),
                        textColor = NsPalette.TextPrimary,
                        bgColor = NsPalette.Elevated
                    )
                }
                Text(
                    text = "${info.versionInfo} · ${if (info.isIsolated) "Isolated" else "Shared dir"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Mods ${NsStorageEngine.formatStorageBytes(info.modsBytes)} · Saves ${NsStorageEngine.formatStorageBytes(info.savesBytes)} · Logs ${NsStorageEngine.formatStorageBytes(info.logsBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextSecondary
                )
            }
            OutlinedButton(
                onClick = onOpenBackups,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextPrimary)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_save_filled),
                    contentDescription = "Backups",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Backup", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onOpenFolder,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextPrimary)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder_outlined),
                    contentDescription = "Folder",
                    modifier = Modifier.size(14.dp)
                )
            }
            OutlinedButton(
                onClick = onClearLogs,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextSecondary)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_outlined),
                    contentDescription = "Clear Logs",
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun RuntimeUsageCard(info: RuntimeUsageInfo) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = info.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = NsPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Java ${if (info.javaMajor > 0) info.javaMajor else "?"} · ${NsStorageEngine.formatStorageBytes(info.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (info.isBundled) {
                    StorageBadge("Bundled", NsPalette.TextSecondary, NsPalette.Pill)
                }
                StorageBadge(
                    text = if (info.isUsed) "In Use" else "Unused",
                    textColor = if (info.isUsed) NsPalette.Ready else NsPalette.Warning,
                    bgColor = NsPalette.Pill
                )
            }
        }
    }
}

@Composable
private fun WorldBackupsDialog(
    instance: InstanceStorageInfo,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var worlds by remember { mutableStateOf<List<String>>(emptyList()) }
    var backups by remember { mutableStateOf<List<WorldBackupEntry>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var dialogFeedback by remember { mutableStateOf<String?>(null) }
    var localTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(instance.gameDir, localTick) {
        val loaded = withContext(Dispatchers.IO) {
            NsWorldBackup.listWorldNames(instance.gameDir) to NsWorldBackup.listBackups(instance.gameDir)
        }
        worlds = loaded.first
        backups = loaded.second
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = NsPalette.Card,
        titleContentColor = NsPalette.TextPrimary,
        textContentColor = NsPalette.TextSecondary,
        title = { Text("World Backups · ${instance.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Auto-rotates to keep the newest 2 ZIP snapshots per world.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted
                )
                dialogFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = NsPalette.TextPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (worlds.isEmpty()) {
                        Text("No worlds found in saves/.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        worlds.forEach { world ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = world,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NsPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val zip = withContext(Dispatchers.IO) {
                                                NsWorldBackup.createBackup(instance.gameDir, world)
                                            }
                                            val msg = if (zip != null) {
                                                "Backed up '$world' (${NsStorageEngine.formatStorageBytes(zip.length())})."
                                            } else {
                                                "Failed to back up '$world'."
                                            }
                                            busy = false
                                            dialogFeedback = msg
                                            localTick++
                                            onMessage(msg)
                                        }
                                    }
                                ) {
                                    Text("Backup", color = NsPalette.TextPrimary)
                                }
                            }
                        }
                    }
                    if (backups.isNotEmpty()) {
                        HorizontalDivider(color = NsPalette.Border)
                        backups.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${entry.worldName} (${NsStorageEngine.formatStorageBytes(entry.sizeBytes)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NsPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    enabled = !busy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                NsWorldBackup.restoreBackup(instance.gameDir, entry.file)
                                            }
                                            val msg = if (ok) "Restored '${entry.worldName}'." else "Restore failed."
                                            busy = false
                                            dialogFeedback = msg
                                            onMessage(msg)
                                        }
                                    }
                                ) {
                                    Text("Restore", color = NsPalette.Ready)
                                }
                                IconButton(
                                    enabled = !busy,
                                    modifier = Modifier.size(28.dp),
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val deleted = withContext(Dispatchers.IO) {
                                                entry.file.delete()
                                            }
                                            val msg = if (deleted) {
                                                "Deleted backup for '${entry.worldName}'."
                                            } else {
                                                "Could not delete backup."
                                            }
                                            busy = false
                                            dialogFeedback = msg
                                            localTick++
                                            onMessage(msg)
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_delete_outlined),
                                        contentDescription = "Delete backup",
                                        tint = NsPalette.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun StorageBadge(
    text: String,
    textColor: Color,
    bgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(1.dp, NsPalette.Border)
    ) {
        Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = textColor,
                maxLines = 1
            )
        }
    }
}
