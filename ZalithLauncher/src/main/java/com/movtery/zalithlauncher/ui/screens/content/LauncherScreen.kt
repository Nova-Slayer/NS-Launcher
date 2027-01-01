/*
 * NS Launcher
 * Copyright (C) 2027 Nova-Slayer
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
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
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.unit.getOrMin
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.clearWith
import com.movtery.zalithlauncher.ui.screens.content.home.JavaRuntimePickerSheet
import com.movtery.zalithlauncher.ui.screens.content.home.RamPickerSheet
import com.movtery.zalithlauncher.ui.screens.content.home.RendererPickerSheet
import com.movtery.zalithlauncher.ui.screens.navigateTo
import com.movtery.zalithlauncher.ui.theme.NsPalette
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

private sealed interface QuickSheet {
    data object None : QuickSheet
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
    val context = LocalContext.current
    val currentAccount by AccountsManager.currentAccountFlow.collectAsState()
    val currentVersion by VersionsManager.currentVersion.collectAsState()
    val allVersions by VersionsManager.versions.collectAsState()
    val activeTasks by TaskSystem.tasksFlow.collectAsState()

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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact header bar: brand wordmark + active account chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(NsPalette.Cyan)
                )
                Text(
                    text = "NS LAUNCHER",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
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
            }

            // Account Chip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NsPalette.Card,
                border = BorderStroke(1.dp, NsPalette.Border),
                modifier = Modifier.clickable(onClick = toAccounts)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (currentAccount != null) NsPalette.CyanContainer else NsPalette.Pill,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = currentAccount?.username?.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (currentAccount != null) NsPalette.Cyan else NsPalette.TextSecondary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = currentAccount?.username ?: "Add Account",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = NsPalette.TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = currentAccount?.let { getAccountTypeName(it) } ?: "Tap to sign in",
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

        // Main 2-column sensorLandscape Play Hub
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT COLUMN: Active Instance + Recent Instances
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ACTIVE INSTANCE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextSecondary
                )

                if (activeVersion != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable(onClick = toInstances)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NsPalette.CyanContainer,
                                    border = BorderStroke(1.dp, NsPalette.Cyan.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = activeVersion.getVersionName().take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = NsPalette.Cyan
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                        color = NsPalette.Emerald,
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
                        shape = RoundedCornerShape(16.dp),
                        color = NsPalette.Card,
                        border = BorderStroke(1.dp, NsPalette.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable(onClick = toDownload)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download_2_outlined),
                                contentDescription = null,
                                tint = NsPalette.Cyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No instance installed yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = NsPalette.TextPrimary
                            )
                            Text(
                                text = "Tap to download Minecraft, Fabric, Forge, or a Modpack",
                                style = MaterialTheme.typography.labelSmall,
                                color = NsPalette.TextSecondary
                            )
                        }
                    }
                }

                // Recent Instances Quick Switch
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
                                    .clickable {
                                        VersionsManager.saveCurrentVersion(version.getVersionName())
                                    }
                            ) {
                                Text(
                                    text = version.getVersionName(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                tint = NsPalette.Cyan,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }

            // RIGHT COLUMN: Quick Setup Chips + Dominant PLAY CTA
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "QUICK SETUP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = NsPalette.TextSecondary
                )

                // Read effective settings (re-evaluated whenever configRefreshTick bumps)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickSetupChip(
                        modifier = Modifier.weight(1f),
                        label = "RAM",
                        value = "${ramEffective.value / 1024f}".trimEnd('0').trimEnd('.') + " GB",
                        overridden = ramEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Ram }
                    )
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
                        value = javaEffective.value.replace("Internal-", "J"),
                        overridden = javaEffective.isOverridden,
                        enabled = activeVersion != null,
                        onClick = { activeSheet = QuickSheet.Java }
                    )
                }

                // Giant cyan PLAY button
                val playLabel = when {
                    currentAccount == null -> "ADD ACCOUNT"
                    activeVersion == null -> "INSTALL MINECRAFT"
                    else -> "PLAY"
                }
                val playSubtitle = when {
                    currentAccount == null -> "Sign in with Microsoft or Offline"
                    activeVersion == null -> "Browse versions & modpacks"
                    activeTasks.isNotEmpty() -> "${activeTasks.size} background task running"
                    else -> activeVersion.getVersionName()
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NsPalette.Cyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable {
                            val missingMajor = activeVersion?.let { v ->
                                val needed = v.getVersionInfo()?.let { info ->
                                    val mc = info.minecraftVersion
                                    // Heuristic hint only for explicit unbundled legacy 1.16.5- or custom override
                                    if (mc.startsWith("1.") && (mc.removePrefix("1.").substringBefore('.').toIntOrNull() ?: 99) <= 16) {
                                        8
                                    } else null
                                }
                                if (needed != null && RuntimesManager.getExactJreName(needed) == null) needed else null
                            }
                            when (val action = NsPlayHubState.resolvePlayAction(
                                hasAccount = currentAccount != null,
                                hasVersion = activeVersion != null,
                                missingJreMajor = missingMajor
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
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (currentAccount != null && activeVersion != null) R.drawable.ic_play_arrow_filled
                                    else R.drawable.ic_arrow_right_rounded
                                ),
                                contentDescription = playLabel,
                                tint = NsPalette.OnCyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = playLabel,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                ),
                                color = NsPalette.OnCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = NsPalette.OnCyan.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = NsPalette.OnCyan,
                                trackColor = NsPalette.OnCyan.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Quick-Setup Override Sheets
    if (activeVersion != null) {
        when (activeSheet) {
            QuickSheet.None -> {}
            QuickSheet.Ram -> RamPickerSheet(
                version = activeVersion,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
            QuickSheet.Renderer -> RendererPickerSheet(
                version = activeVersion,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
            QuickSheet.Java -> JavaRuntimePickerSheet(
                version = activeVersion,
                onOpenJavaManager = onOpenJavaManager,
                onDismiss = { activeSheet = QuickSheet.None },
                onSaved = { configRefreshTick++ }
            )
        }
    }

    // Missing unbundled JRE guidance dialog (Java 8 / Java 25)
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
                        containerColor = NsPalette.Cyan,
                        contentColor = NsPalette.OnCyan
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
        shape = RoundedCornerShape(10.dp),
        color = NsPalette.Pill,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = NsPalette.Cyan,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = NsPalette.TextPrimary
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
        shape = RoundedCornerShape(12.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, if (overridden) NsPalette.Cyan.copy(alpha = 0.6f) else NsPalette.Border),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextSecondary
                )
                if (overridden) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NsPalette.Cyan)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) NsPalette.TextPrimary else NsPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
