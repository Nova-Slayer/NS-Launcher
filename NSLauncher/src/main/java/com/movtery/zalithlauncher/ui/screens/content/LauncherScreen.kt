/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 * Based on ZalithLauncher2 — Copyright (C) 2025-2026 MovTery and contributors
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.nslauncher.NsPlayHubState
import com.movtery.zalithlauncher.nslauncher.NsRuntimeHelper
import com.movtery.zalithlauncher.nslauncher.PlayAction
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.unit.getOrMin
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

private sealed interface QuickSheet {
    data object None : QuickSheet
    data object Power : QuickSheet
    data object Ram : QuickSheet
    data object Renderer : QuickSheet
    data object Java : QuickSheet
}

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
) {
    val currentAccount by AccountsManager.currentAccountFlow.collectAsState()
    val currentVersion by VersionsManager.currentVersion.collectAsState()
    val allVersions by VersionsManager.versions.collectAsState()
    val activeTasks by TaskSystem.tasksFlow.collectAsState()
    val activeFlows by TaskSystem.taskFlowsFlow.collectAsState()
    val runningCount = activeTasks.size + activeFlows.size

    var configRefreshTick by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<QuickSheet>(QuickSheet.None) }
    var missingJreMessage by remember { mutableStateOf<String?>(null) }

    val activeVersion = currentVersion?.takeIf { it.isValid() }
    val recentVersions = remember(allVersions, activeVersion) {
        allVersions.filter { it.isValid() && it.getVersionName() != activeVersion?.getVersionName() }.take(3)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NsPalette.Canvas)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: Minimal brand + creator credit + account chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "NS LAUNCHER",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = NsPalette.TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NsPalette.Pill,
                    border = BorderStroke(1.dp, NsPalette.Border)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextSecondary
                    )
                }
                Text(
                    text = "by Nova Slayer",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    maxLines = 1
                )
            }

            // Account Chip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NsPalette.Card,
                border = BorderStroke(1.dp, NsPalette.Border),
                modifier = Modifier.clickable(onClick = toAccounts)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (currentAccount != null) NsPalette.Elevated else NsPalette.Pill,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = currentAccount?.username?.firstOrNull()?.uppercase() ?: "+",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NsPalette.TextPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = currentAccount?.username ?: "Add Profile",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = NsPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentAccount?.let { getAccountTypeName(it) } ?: "Local offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = NsPalette.TextSecondary,
                            maxLines = 1
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right_rounded),
                        contentDescription = null,
                        tint = NsPalette.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Main 2-column sensorLandscape Play Hub (scrollable fallback for ultra-short displays)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LEFT COLUMN: Active Instance + Recent Instances
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ACTIVE INSTANCE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextMuted
                )

                if (activeVersion != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 128.dp)
                            .clickable(onClick = toInstances)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NsPalette.Elevated,
                                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = activeVersion.getVersionName().take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = NsPalette.TextPrimary
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = activeVersion.getVersionName(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = NsPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activeVersion.getVersionInfo()?.getInfoString() ?: "Minecraft Java",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NsPalette.Ready,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (activeVersion.isIsolation()) "Isolated instance" else "Shared directory",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NsPalette.TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 128.dp)
                            .clickable(onClick = toDownload)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download_2_outlined),
                                contentDescription = null,
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No instance installed yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = NsPalette.TextPrimary
                            )
                            Text(
                                text = "Tap to download Minecraft 1.8–1.21+ or a modpack",
                                style = MaterialTheme.typography.labelSmall,
                                color = NsPalette.TextSecondary
                            )
                        }
                    }
                }

                if (recentVersions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        recentVersions.forEach { version ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NsPalette.Pill,
                                border = BorderStroke(1.dp, NsPalette.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { VersionsManager.saveCurrentVersion(version.getVersionName()) }
                            ) {
                                Text(
                                    text = version.getVersionName(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NsPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NsPalette.Pill,
                            border = BorderStroke(1.dp, NsPalette.Border),
                            modifier = Modifier.clickable(onClick = toInstances)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = "All Instances",
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }

            // RIGHT COLUMN: 2x2 Quick Setup Grid + Chalk-White PLAY CTA
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "QUICK SETUP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextMuted
                )

                val powerProfile = remember(configRefreshTick) {
                    LauncherSettings.powerProfile.getValue()
                }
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

                // 2x2 grid prevents cramped truncation on smaller landscape phones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "Power Mode",
                        value = "${powerProfile.shortLabel} · ${powerProfile.resolutionRatio}%",
                        overridden = false,
                        enabled = true,
                        onClick = { activeSheet = QuickSheet.Power }
                    )
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "RAM",
                        value = "${ramEffective.value / 1024f}".trimEnd('0').trimEnd('.') + " GB",
                        overridden = ramEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Ram }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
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
                                PlayAction.Launch -> onLaunchGame(activeVersion)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (currentAccount != null && activeVersion != null) R.drawable.ic_play_arrow_filled
                                    else R.drawable.ic_arrow_right_rounded
                                ),
                                contentDescription = playLabel,
                                tint = NsPalette.OnAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = playLabel,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                ),
                                color = NsPalette.OnAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = playSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = NsPalette.OnAccent.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (runningCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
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
private fun InstanceActionChip(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = NsPalette.Pill,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = NsPalette.TextPrimary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = NsPalette.TextPrimary,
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
        shape = RoundedCornerShape(11.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, if (overridden) NsPalette.BorderStrong else NsPalette.Border),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    maxLines = 1
                )
                if (overridden) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(NsPalette.Accent)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) NsPalette.TextPrimary else NsPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
