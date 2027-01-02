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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.Task
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.novaslayer.nslauncher.DeviceSnapshot
import com.novaslayer.nslauncher.FavoriteServer
import com.novaslayer.nslauncher.ModHealthReport
import com.novaslayer.nslauncher.ModIssueSeverity
import com.novaslayer.nslauncher.NsDeviceMonitor
import com.novaslayer.nslauncher.NsFavoriteServers
import com.novaslayer.nslauncher.NsModScanner
import com.novaslayer.nslauncher.NsModpackPreset
import com.novaslayer.nslauncher.NsOptionsOptimizer
import com.novaslayer.nslauncher.NsPlayHubState
import com.novaslayer.nslauncher.NsRuntimeHelper
import com.novaslayer.nslauncher.NsServerPing
import com.novaslayer.nslauncher.NsStorageEngine
import com.novaslayer.nslauncher.PlayAction
import com.novaslayer.nslauncher.PowerProfile
import com.novaslayer.nslauncher.PresetInstallResult
import com.novaslayer.nslauncher.ServerPingResult
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import com.movtery.zalithlauncher.setting.unit.getOrMin
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.components.NsMorphPlayPauseIcon
import com.movtery.zalithlauncher.ui.components.NsMorphPlusCloseIcon
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.clearWith
import com.movtery.zalithlauncher.ui.screens.content.home.JavaRuntimePickerSheet
import com.movtery.zalithlauncher.ui.screens.content.home.PowerProfilePickerSheet
import com.movtery.zalithlauncher.ui.screens.content.home.RamPickerSheet
import com.movtery.zalithlauncher.ui.screens.content.home.RendererPickerSheet
import com.movtery.zalithlauncher.ui.screens.navigateTo
import com.movtery.zalithlauncher.ui.theme.NsPalette
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface QuickSheet {
    data object None : QuickSheet
    data object Power : QuickSheet
    data object Ram : QuickSheet
    data object Renderer : QuickSheet
    data object Java : QuickSheet
}

private data class LaunchGuardPrompt(
    val version: Version,
    val shouldCool: Boolean,
    val recommendedProfile: PowerProfile,
    val tempCelsius: Float,
    val batteryPct: Int,
    val modReport: ModHealthReport
)

@Composable
fun LauncherScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
    onExportVersion: (Version) -> Unit = {},
    onOpenFileManager: (String) -> Unit = {},
    onOpenJavaManager: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onOpenVersionMods: (Version) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val currentAccount by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val allVersions by VersionsManager.versions.collectAsStateWithLifecycle()
    val activeTasks by TaskSystem.tasksFlow.collectAsStateWithLifecycle()
    val activeFlows by TaskSystem.taskFlowsFlow.collectAsStateWithLifecycle()
    val runningCount = activeTasks.size + activeFlows.size

    var configRefreshTick by remember { mutableIntStateOf(0) }
    var serverRefreshTick by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<QuickSheet>(QuickSheet.None) }
    var missingJreMessage by remember { mutableStateOf<String?>(null) }
    var deviceSnapshot by remember { mutableStateOf<DeviceSnapshot?>(null) }
    var showAddServerDialog by remember { mutableStateOf(false) }
    var fpsInstallResult by remember { mutableStateOf<PresetInstallResult?>(null) }
    var serverPings by remember { mutableStateOf<Map<String, ServerPingResult>>(emptyMap()) }
    var launchGuardPrompt by remember { mutableStateOf<LaunchGuardPrompt?>(null) }

    // Poll telemetry only while resumed every 30s (lightweight, zero background drain)
    DisposableEffect(lifecycleOwner, context) {
        var pollJob: Job? = null
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    pollJob?.cancel()
                    pollJob = scope.launch {
                        if (deviceSnapshot == null) delay(160L)
                        while (isActive) {
                            deviceSnapshot = withContext(Dispatchers.IO) {
                                NsDeviceMonitor.readDeviceSnapshot(context)
                            }
                            delay(30_000L)
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    pollJob?.cancel()
                    pollJob = null
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            pollJob?.cancel()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeVersion = currentVersion?.takeIf { it.isValid() }
    val fpsTaskId = activeVersion?.let { "ns_fps_preset_${it.getVersionName()}" }
    val isInstallingFps = fpsTaskId != null && activeTasks.any { it.id == fpsTaskId }
    val recentVersions = remember(allVersions, activeVersion) {
        allVersions.filter { it.isValid() && it.getVersionName() != activeVersion?.getVersionName() }.take(3)
    }
    val favoriteServers = remember(serverRefreshTick) {
        NsFavoriteServers.parseServers(LauncherSettings.favoriteServers.getValue())
    }
    androidx.compose.runtime.LaunchedEffect(favoriteServers) {
        if (favoriteServers.isEmpty()) {
            serverPings = emptyMap()
        } else {
            delay(220L)
            val results = withContext(Dispatchers.IO) {
                coroutineScope {
                    favoriteServers.take(6).map { server ->
                        async { server.address to NsServerPing.ping(server.address) }
                    }.awaitAll().toMap()
                }
            }
            serverPings = results
        }
    }
    val powerProfile = remember(configRefreshTick) {
        LauncherSettings.powerProfile.getValue()
    }
    val canInstallFpsPreset = remember(activeVersion) {
        activeVersion?.let {
            NsModpackPreset.resolveLoaderSlug(it.getVersionInfo()?.primaryLoader?.loader) != null
        } == true
    }

    val toAccounts: () -> Unit = {
        backStackViewModel.mainScreen.navigateTo(
            screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
            useClassEquality = true
        )
    }
    val toInstances: () -> Unit = {
        backStackViewModel.mainScreen.clearWith(NormalNavKey.VersionsManager)
    }
    val toDownload: () -> Unit = {
        backStackViewModel.navigateToDownload()
    }
    val applyPowerProfile: (PowerProfile) -> Unit = { profile ->
        LauncherSettings.powerProfile.save(profile)
        RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
        RendererSettings.resolutionRatio.save(profile.resolutionRatio)
        RendererSettings.sustainedPerformance.save(profile.sustainedPerformance)
        RendererSettings.requestMaxRefreshRate.save(profile.requestMaxRefreshRate)
        configRefreshTick++
    }
    val launchFpsPreset: (Version) -> Unit = { version ->
        val taskId = "ns_fps_preset_${version.getVersionName()}"
        if (!TaskSystem.containsTask(taskId)) {
            TaskSystem.submitTask(
                Task.runTask(
                    id = taskId,
                    dispatcher = Dispatchers.IO,
                    task = { task ->
                        val result = NsModpackPreset.installFabricFpsPreset(version) { progress, msg ->
                            task.updateProgress(progress)
                            task.updateMessage(androidText(msg))
                        }
                        withContext(Dispatchers.Main) {
                            fpsInstallResult = result
                        }
                    }
                )
            )
        }
    }

    // No redundant .background(NsPalette.Canvas) — root Surface in MainScreen already draws it once
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Ultra-compact Header (fits cleanly on narrow landscape phones)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "NS LAUNCHER",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextPrimary,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = NsPalette.Pill,
                    border = BorderStroke(1.dp, NsPalette.Border)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = "by Nova Slayer",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Compact Account Chip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NsPalette.Card,
                border = BorderStroke(1.dp, NsPalette.Border),
                modifier = Modifier.clickable(onClick = toAccounts)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (currentAccount != null) NsPalette.Elevated else NsPalette.Pill,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = currentAccount?.username?.firstOrNull()?.uppercase() ?: "+",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NsPalette.TextPrimary
                            )
                        }
                    }
                    Text(
                        text = currentAccount?.username ?: "Add Profile",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = NsPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentAccount?.let { getAccountTypeName(it) } ?: "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextMuted,
                        maxLines = 1
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right_rounded),
                        contentDescription = null,
                        tint = NsPalette.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Compact single-line Battery / Temp / RAM / Storage strip
        deviceSnapshot?.let { snap ->
            DeviceMonitorStrip(
                snapshot = snap,
                currentProfile = powerProfile,
                onOpenStorage = onOpenStorage,
                onApplySuggestedProfile = applyPowerProfile
            )
        }

        // Main 2-column sensorLandscape Play Hub sized to fit 360dp phone height with zero overflow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT COLUMN: Active Instance + Recent Instances + Quick Servers
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "ACTIVE INSTANCE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = NsPalette.TextMuted
                )

                if (activeVersion != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = toInstances)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = NsPalette.Elevated,
                                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = activeVersion.getVersionName().take(2).uppercase(),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = NsPalette.TextPrimary
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = activeVersion.getVersionName(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NsPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val infoLine = buildString {
                                        append(activeVersion.getVersionInfo()?.getInfoString() ?: "Minecraft Java")
                                        append(if (activeVersion.isIsolation()) " · Isolated" else " · Shared")
                                    }
                                    Text(
                                        text = infoLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NsPalette.Ready,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InstanceActionChip(
                                    label = "Settings",
                                    icon = R.drawable.ic_settings_filled,
                                    onClick = { navigateToVersions(activeVersion) }
                                )
                                InstanceActionChip(
                                    label = "Folder",
                                    icon = R.drawable.ic_folder_outlined,
                                    onClick = { onOpenFileManager(activeVersion.getGameDir().absolutePath) }
                                )
                                InstanceActionChip(
                                    label = "Export",
                                    icon = R.drawable.ic_share_filled,
                                    onClick = { onExportVersion(activeVersion) }
                                )
                                if (canInstallFpsPreset) {
                                    InstanceActionChip(
                                        label = if (isInstallingFps) "Installing…" else "FPS Mods",
                                        icon = R.drawable.ic_rocket_launch_filled,
                                        enabled = !isInstallingFps,
                                        onClick = { launchFpsPreset(activeVersion) }
                                    )
                                }
                                InstanceActionChip(
                                    label = "Tools",
                                    icon = R.drawable.ic_build_outlined,
                                    onClick = onOpenTools
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = toDownload)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download_2_outlined),
                                contentDescription = null,
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No instance installed yet",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = NsPalette.TextPrimary
                                )
                                Text(
                                    text = "Tap to download Minecraft 1.8–1.21+ or a modpack",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NsPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (recentVersions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        recentVersions.forEach { version ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NsPalette.Pill,
                                border = BorderStroke(1.dp, NsPalette.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { VersionsManager.saveCurrentVersion(version.getVersionName()) }
                            ) {
                                Text(
                                    text = version.getVersionName(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NsPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NsPalette.Pill,
                            border = BorderStroke(1.dp, NsPalette.Border),
                            modifier = Modifier.clickable(onClick = toInstances)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = "All Instances",
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }

                // Quick Server Join row (single scrollable line prevents vertical overflow)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUICK SERVERS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 10.sp
                        ),
                        color = NsPalette.TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = NsPalette.Pill,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier.clickable { showAddServerDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NsMorphPlusCloseIcon(
                                isOpen = showAddServerDialog,
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = NsPalette.TextPrimary
                            )
                        }
                    }
                }

                if (favoriteServers.isEmpty()) {
                    Text(
                        text = "Pin favorite servers for 1-tap launch.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextMuted,
                        maxLines = 1
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        favoriteServers.forEach { server ->
                            QuickServerChip(
                                server = server,
                                ping = serverPings[server.address],
                                onClick = {
                                    when {
                                        currentAccount == null -> toAccounts()
                                        activeVersion == null -> toDownload()
                                        else -> onQuickPlayServer(activeVersion, server.address)
                                    }
                                },
                                onRemove = {
                                    val updated = NsFavoriteServers.removeServer(favoriteServers, server.address)
                                    LauncherSettings.favoriteServers.save(NsFavoriteServers.encodeServers(updated))
                                    serverRefreshTick++
                                }
                            )
                        }
                    }
                }
            }

            // RIGHT COLUMN: Compact 2x2 Quick Setup + Chalk PLAY CTA
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "QUICK SETUP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = NsPalette.TextMuted
                )

                val ramEffective = remember(activeVersion, configRefreshTick) {
                    val globalMb = GameSettings.ramAllocation.getOrMin()
                    val overrideMb = activeVersion?.getVersionConfig()?.ramAllocation?.takeIf { it >= 256 }
                    NsPlayHubState.resolveEffectiveValue(overrideMb, globalMb)
                }
                val rendererEffective = remember(activeVersion, configRefreshTick) {
                    val globalId = RendererSettings.renderer.getValue()
                    val overrideId = activeVersion?.getVersionConfig()?.renderer
                    val eff = NsPlayHubState.resolveEffectiveString(overrideId, globalId)
                    val label = Renderers.getRenderers()
                        .firstOrNull { it.getUniqueIdentifier() == eff.value }
                        ?.getRendererName() ?: "Default"
                    eff.copy(value = label)
                }
                val javaEffective = remember(activeVersion, configRefreshTick) {
                    val globalJava = GameSettings.javaRuntime.getValue().ifBlank { "Auto" }
                    val overrideJava = activeVersion?.getJavaRuntime()
                    NsPlayHubState.resolveEffectiveString(overrideJava, globalJava)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "Power",
                        value = "${powerProfile.shortLabel} · ${powerProfile.resolutionRatio}%",
                        overridden = false,
                        enabled = true,
                        onClick = { activeSheet = QuickSheet.Power }
                    )
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "RAM",
                        value = NsRuntimeHelper.formatRamMb(ramEffective.value),
                        overridden = ramEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Ram }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "Renderer",
                        value = rendererEffective.value,
                        overridden = rendererEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Renderer }
                    )
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "Java",
                        value = javaEffective.value.replace("Internal-", "Java "),
                        overridden = javaEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Java }
                    )
                }

                val playLabel = when {
                    currentAccount == null -> "ADD PROFILE"
                    activeVersion == null -> "INSTALL MINECRAFT"
                    else -> "PLAY"
                }
                val playSubtitle = when {
                    currentAccount == null -> "Create a local offline profile"
                    activeVersion == null -> "Browse versions & modpacks"
                    runningCount > 0 -> if (runningCount == 1) "1 task running" else "$runningCount tasks running"
                    else -> activeVersion.getVersionName()
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NsPalette.Accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable {
                            when (val action = NsPlayHubState.resolvePlayAction(
                                hasAccount = currentAccount != null,
                                hasVersion = activeVersion != null,
                                missingJreMajor = null
                            )) {
                                PlayAction.NeedsAccount -> toAccounts()
                                PlayAction.NeedsInstance -> toDownload()
                                is PlayAction.MissingJre -> {
                                    missingJreMessage = NsRuntimeHelper.missingJreGuidance(
                                        majorVersion = action.majorVersion,
                                        availableRuntimes = RuntimesManager.getRuntimes().map { it.javaVersion }
                                    )
                                }
                                PlayAction.Launch -> {
                                    val ver = activeVersion
                                    if (ver == null) {
                                        onLaunchGame(null)
                                    } else {
                                        scope.launch {
                                            val guard = withContext(Dispatchers.IO) {
                                                val snap = NsDeviceMonitor.readDeviceSnapshot(context)
                                                val recommended = NsDeviceMonitor.recommendPowerProfile(
                                                    batteryPct = snap.batteryPct,
                                                    isCharging = snap.isCharging,
                                                    tempCelsius = snap.tempCelsius
                                                )
                                                val shouldCool = when (recommended) {
                                                    PowerProfile.VERY_LOW -> powerProfile != PowerProfile.VERY_LOW
                                                    PowerProfile.SAVER -> powerProfile != PowerProfile.SAVER && powerProfile != PowerProfile.VERY_LOW
                                                    else -> false
                                                }
                                                val modReport = NsModScanner.scanGameDir(
                                                    gameDir = ver.getGameDir(),
                                                    loader = ver.getVersionInfo()?.primaryLoader?.loader,
                                                    powerProfile = powerProfile
                                                )
                                                if (shouldCool || modReport.issues.any { it.severity == ModIssueSeverity.WARNING }) {
                                                    LaunchGuardPrompt(
                                                        version = ver,
                                                        shouldCool = shouldCool,
                                                        recommendedProfile = recommended,
                                                        tempCelsius = snap.tempCelsius,
                                                        batteryPct = snap.batteryPct,
                                                        modReport = modReport
                                                    )
                                                } else null
                                            }
                                            if (guard != null) launchGuardPrompt = guard
                                            else onLaunchGame(ver)
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (currentAccount != null && activeVersion != null) {
                                NsMorphPlayPauseIcon(
                                    showPause = runningCount > 0,
                                    tint = NsPalette.OnAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_right_rounded),
                                    contentDescription = playLabel,
                                    tint = NsPalette.OnAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = playLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = NsPalette.OnAccent,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = playSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = NsPalette.OnAccent.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (runningCount > 0) {
                            Spacer(modifier = Modifier.height(5.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = NsPalette.OnAccent,
                                trackColor = NsPalette.OnAccent.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        }
    }

    when (activeSheet) {
        QuickSheet.None -> {}
        QuickSheet.Power -> PowerProfilePickerSheet(
            onDismiss = { activeSheet = QuickSheet.None },
            onSaved = { configRefreshTick++ }
        )
        QuickSheet.Ram -> activeVersion?.let {
            RamPickerSheet(
                version = it,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
        }
        QuickSheet.Renderer -> activeVersion?.let {
            RendererPickerSheet(
                version = it,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
        }
        QuickSheet.Java -> activeVersion?.let {
            JavaRuntimePickerSheet(
                version = it,
                onOpenJavaManager = onOpenJavaManager,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
        }
    }

    if (showAddServerDialog) {
        AddFavoriteServerDialog(
            onDismiss = { showAddServerDialog = false },
            onAdd = { name, address ->
                val updated = NsFavoriteServers.addServer(favoriteServers, name, address)
                LauncherSettings.favoriteServers.save(NsFavoriteServers.encodeServers(updated))
                serverRefreshTick++
                showAddServerDialog = false
            }
        )
    }

    fpsInstallResult?.let { result ->
        val summary = buildString {
            if (result.installed.isNotEmpty()) appendLine("Installed: ${result.installed.joinToString(", ")}")
            if (result.skipped.isNotEmpty()) appendLine("Already present: ${result.skipped.joinToString(", ")}")
            if (result.unavailable.isNotEmpty()) appendLine("Unavailable for this MC version: ${result.unavailable.joinToString(", ")}")
            if (result.failed.isNotEmpty()) appendLine("Failed: ${result.failed.joinToString(", ")}")
        }.trim().ifEmpty { "No changes made." }
        AlertDialog(
            onDismissRequest = { fpsInstallResult = null },
            containerColor = NsPalette.Card,
            titleContentColor = NsPalette.TextPrimary,
            textContentColor = NsPalette.TextSecondary,
            title = { Text("FPS Mods Preset") },
            text = { Text(summary) },
            confirmButton = {
                Button(
                    onClick = { fpsInstallResult = null },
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

    launchGuardPrompt?.let { guard ->
        AlertDialog(
            onDismissRequest = { launchGuardPrompt = null },
            containerColor = NsPalette.Card,
            titleContentColor = NsPalette.TextPrimary,
            textContentColor = NsPalette.TextSecondary,
            title = { Text("Pre-Launch Check") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (guard.shouldCool) {
                        val reason = buildString {
                            if (guard.tempCelsius >= NsDeviceMonitor.WARM_TEMP_CELSIUS) {
                                append(String.format(Locale.US, "Phone is warm (%.1f°C). ", guard.tempCelsius))
                            }
                            if (guard.batteryPct in 1..NsDeviceMonitor.LOW_BATTERY_PCT) {
                                append("Battery is low (${guard.batteryPct}%). ")
                            }
                            append("Switch to ${guard.recommendedProfile.displayName} + tuned options.txt?")
                        }
                        Text(reason, color = NsPalette.Warning, style = MaterialTheme.typography.bodySmall)
                    }
                    guard.modReport.issues.filter { it.severity == ModIssueSeverity.WARNING }.forEach { issue ->
                        Text("• ${issue.title}: ${issue.detail}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ver = guard.version
                        launchGuardPrompt = null
                        if (guard.shouldCool) {
                            applyPowerProfile(guard.recommendedProfile)
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    NsOptionsOptimizer.applyToGameDir(ver.getGameDir(), guard.recommendedProfile)
                                }
                                onLaunchGame(ver)
                            }
                        } else {
                            onLaunchGame(ver)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NsPalette.Accent,
                        contentColor = NsPalette.OnAccent
                    )
                ) {
                    Text(if (guard.shouldCool) "Cool & Launch" else "Launch Anyway")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (guard.modReport.issues.any { it.severity == ModIssueSeverity.WARNING }) {
                        TextButton(onClick = {
                            val ver = guard.version
                            launchGuardPrompt = null
                            onOpenVersionMods(ver)
                        }) {
                            Text("Mods", color = NsPalette.TextPrimary)
                        }
                    }
                    TextButton(onClick = { launchGuardPrompt = null }) {
                        Text("Cancel", color = NsPalette.TextSecondary)
                    }
                }
            }
        )
    }

    missingJreMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { missingJreMessage = null },
            containerColor = NsPalette.Card,
            titleContentColor = NsPalette.TextPrimary,
            textContentColor = NsPalette.TextSecondary,
            title = { Text("Java Runtime Required") },
            text = { Text(msg) },
            confirmButton = {
                Button(
                    onClick = {
                        missingJreMessage = null
                        onOpenJavaManager()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NsPalette.Accent,
                        contentColor = NsPalette.OnAccent
                    )
                ) {
                    Text("Open Runtime Manager")
                }
            },
            dismissButton = {
                TextButton(onClick = { missingJreMessage = null }) {
                    Text("Cancel", color = NsPalette.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DeviceMonitorStrip(
    snapshot: DeviceSnapshot,
    currentProfile: PowerProfile,
    onOpenStorage: () -> Unit,
    onApplySuggestedProfile: (PowerProfile) -> Unit
) {
    val isLowBat = !snapshot.isCharging && snapshot.batteryPct in 1..NsDeviceMonitor.LOW_BATTERY_PCT
    val isWarm = snapshot.tempCelsius >= NsDeviceMonitor.WARM_TEMP_CELSIUS
    val isLowStorage = snapshot.totalStorageBytes > 0L &&
        snapshot.freeStorageBytes < NsStorageEngine.LOW_STORAGE_THRESHOLD_BYTES
    val suggested = NsDeviceMonitor.suggestProfileSwitch(
        batteryPct = snapshot.batteryPct,
        isCharging = snapshot.isCharging,
        tempCelsius = snapshot.tempCelsius,
        currentProfile = currentProfile
    )

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NsPalette.NavBar,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val batText = if (snapshot.batteryPct >= 0) {
                    if (snapshot.isCharging) "CHG ${snapshot.batteryPct}%" else "BAT ${snapshot.batteryPct}%"
                } else "BAT --"
                MonitorMetric(
                    label = batText,
                    color = if (isLowBat) NsPalette.Warning else NsPalette.TextSecondary
                )
                if (snapshot.tempCelsius > 0f) {
                    MonitorMetric(
                        label = String.format(Locale.US, "%.1f°C", snapshot.tempCelsius),
                        color = if (isWarm) NsPalette.Error else NsPalette.TextSecondary
                    )
                }
                MonitorMetric(
                    label = "RAM ${NsRuntimeHelper.formatRamMb(snapshot.freeRamMb)} free",
                    color = NsPalette.TextSecondary
                )
                MonitorMetric(
                    label = "STOR ${NsStorageEngine.formatStorageBytes(snapshot.freeStorageBytes)} free",
                    color = if (isLowStorage) NsPalette.Warning else NsPalette.TextSecondary,
                    modifier = Modifier.clickable(onClick = onOpenStorage)
                )
            }

            if (suggested != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NsPalette.Elevated,
                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                    modifier = Modifier.clickable { onApplySuggestedProfile(suggested) }
                ) {
                    Text(
                        text = "Use ${suggested.shortLabel}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                        color = NsPalette.TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MonitorMetric(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
        color = color,
        maxLines = 1
    )
}

@Composable
private fun QuickServerChip(
    server: FavoriteServer,
    ping: ServerPingResult?,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val dotColor = when {
        ping == null -> NsPalette.TextMuted
        ping.online -> NsPalette.Ready
        else -> NsPalette.Error
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NsPalette.Pill,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 3.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = server.name,
                modifier = Modifier.widthIn(max = 120.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = NsPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (ping?.online == true && ping.latencyMs > 0L) {
                Text(
                    text = "${ping.latencyMs}ms",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = NsPalette.TextMuted,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Remove ${server.name}",
                    tint = NsPalette.TextMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun AddFavoriteServerDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NsPalette.Accent,
        unfocusedBorderColor = NsPalette.BorderStrong,
        focusedTextColor = NsPalette.TextPrimary,
        unfocusedTextColor = NsPalette.TextPrimary,
        focusedLabelColor = NsPalette.TextPrimary,
        unfocusedLabelColor = NsPalette.TextSecondary,
        cursorColor = NsPalette.Accent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NsPalette.Card,
        titleContentColor = NsPalette.TextPrimary,
        textContentColor = NsPalette.TextSecondary,
        title = { Text("Add Favorite Server") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Server address (host or host:port)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, address) },
                enabled = address.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NsPalette.TextSecondary)
            }
        }
    )
}

@Composable
private fun InstanceActionChip(
    label: String,
    @DrawableRes icon: Int,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val contentColor = if (enabled) NsPalette.TextPrimary else NsPalette.TextMuted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NsPalette.Pill,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickSetupChip(
    label: String,
    value: String,
    overridden: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, if (overridden) NsPalette.BorderStrong else NsPalette.Border),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = NsPalette.TextMuted,
                    maxLines = 1
                )
                if (overridden) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(NsPalette.Accent)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) NsPalette.TextPrimary else NsPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
