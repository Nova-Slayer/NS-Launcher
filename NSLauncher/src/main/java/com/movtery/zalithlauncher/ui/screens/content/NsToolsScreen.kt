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

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.Task
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.novaslayer.nslauncher.AutoTuneInput
import com.novaslayer.nslauncher.AutoTuneRecommendation
import com.novaslayer.nslauncher.CrashDiagnosis
import com.novaslayer.nslauncher.CrashFixAction
import com.novaslayer.nslauncher.ModHealthReport
import com.novaslayer.nslauncher.ModIssueSeverity
import com.novaslayer.nslauncher.NsAutoTuner
import com.novaslayer.nslauncher.NsCrashDoctor
import com.novaslayer.nslauncher.NsDeviceMonitor
import com.novaslayer.nslauncher.NsModScanner
import com.novaslayer.nslauncher.NsModpackPreset
import com.novaslayer.nslauncher.NsOptionsOptimizer
import com.novaslayer.nslauncher.NsRuntimeHelper
import com.novaslayer.nslauncher.NsSetupCode
import com.novaslayer.nslauncher.NsSetupPreset
import com.novaslayer.nslauncher.PowerProfile
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import com.movtery.zalithlauncher.setting.unit.getOrMin
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.components.NsMorphCopyCheckIcon
import com.movtery.zalithlauncher.ui.theme.NsPalette
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NsToolsScreen(
    onOpenStorage: () -> Unit,
    onOpenJavaManager: () -> Unit,
    onOpenVersionMods: (Version) -> Unit,
    onOpenVersionSettings: (Version) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val activeVersion = currentVersion?.takeIf { it.isValid() }

    var refreshTick by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var autoTuneRec by remember { mutableStateOf<AutoTuneRecommendation?>(null) }
    var crashDiagnosis by remember { mutableStateOf<CrashDiagnosis?>(null) }
    var modReport by remember { mutableStateOf<ModHealthReport?>(null) }
    var hasOptionsBackup by remember { mutableStateOf(false) }
    var deviceTotalRamMb by remember { mutableIntStateOf(0) }
    var importCodeInput by remember { mutableStateOf("") }
    var codeCopied by remember { mutableStateOf(false) }

    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(1800L)
            codeCopied = false
        }
    }

    LaunchedEffect(activeVersion, refreshTick) {
        if (autoTuneRec == null) delay(160L)
        withContext(Dispatchers.IO) {
            val snapshot = NsDeviceMonitor.readDeviceSnapshot(context)
            val hardwareHint = buildString {
                append(Build.HARDWARE).append(' ')
                append(Build.BOARD).append(' ')
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    append(Build.SOC_MANUFACTURER).append(' ')
                    append(Build.SOC_MODEL)
                }
            }
            val gpuFamily = NsAutoTuner.detectGpuFamily(hardwareHint)
            val mcVer = activeVersion?.getVersionInfo()?.minecraftVersion ?: "1.21.4"
            val loader = activeVersion?.getVersionInfo()?.primaryLoader?.loader
            val rec = NsAutoTuner.computeOptimalConfig(
                AutoTuneInput(
                    totalRamMb = snapshot.totalRamMb.coerceAtLeast(2048),
                    gpuFamily = gpuFamily,
                    mcVersion = mcVer,
                    loader = loader,
                    batteryPct = snapshot.batteryPct,
                    isCharging = snapshot.isCharging,
                    tempCelsius = snapshot.tempCelsius
                )
            )
            val diagnosis = NsCrashDoctor.scanLatestCrash(
                gameDir = activeVersion?.getGameDir(),
                launcherCrashFile = runCatching { PathManager.getLauncherCrashFile(context) }.getOrNull()
            )
            val profile = LauncherSettings.powerProfile.getValue()
            val mods = activeVersion?.let {
                NsModScanner.scanGameDir(it.getGameDir(), it.getVersionInfo()?.primaryLoader?.loader, profile)
            }
            val backupExists = activeVersion?.let { NsOptionsOptimizer.hasBackup(it.getGameDir()) } == true

            withContext(Dispatchers.Main) {
                autoTuneRec = rec
                crashDiagnosis = diagnosis
                modReport = mods
                hasOptionsBackup = backupExists
                deviceTotalRamMb = snapshot.totalRamMb
            }
        }
    }

    val applyPowerProfileAndOptions: (PowerProfile, Boolean, Boolean) -> Unit = { profile, writeOptions, showBanner ->
        LauncherSettings.powerProfile.save(profile)
        RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
        RendererSettings.resolutionRatio.save(profile.resolutionRatio)
        RendererSettings.sustainedPerformance.save(profile.sustainedPerformance)
        RendererSettings.requestMaxRefreshRate.save(profile.requestMaxRefreshRate)
        if (writeOptions && activeVersion != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    NsOptionsOptimizer.applyToGameDir(activeVersion.getGameDir(), profile)
                }
                if (showBanner) {
                    statusBanner = if (ok) {
                        "Applied ${profile.displayName} graphics preset to options.txt (backup saved)."
                    } else {
                        "Could not update options.txt."
                    }
                }
                refreshTick++
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "NS TOOLS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = NsPalette.TextPrimary
                    )
                    Text(
                        text = if (activeVersion != null) "Active: ${activeVersion.getVersionName()}"
                        else "Select an instance on Play Hub for per-instance tools",
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextMuted
                    )
                }
                IconButton(onClick = { refreshTick++ }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = "Rescan",
                        tint = NsPalette.TextPrimary
                    )
                }
            }
        }

        statusBanner?.let { msg ->
            item(key = "banner") {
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
                            text = msg,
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

        // 1. 1-Tap Auto-Tuner
        item(key = "autotuner") {
            val rec = autoTuneRec
            ToolCard(
                title = "1-Tap Auto-Tuner",
                subtitle = rec?.reason ?: "Scanning device RAM & GPU…"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (rec != null) {
                            "Best renderer: ${rec.preferredRendererNames.firstOrNull() ?: "Default"} · System Vulkan"
                        } else "Analyzing hardware…",
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = rec != null,
                        onClick = {
                            if (rec != null) {
                                applyPowerProfileAndOptions(rec.powerProfile, activeVersion != null, false)
                                RendererSettings.vulkanDriver.save(DriverPluginManager.SYSTEM_DRIVER_ID)
                                RendererSettings.zinkPreferSystemDriver.save(true)

                                val targetRenderer = rec.preferredRendererNames.firstNotNullOfOrNull { name ->
                                    Renderers.getRenderers().firstOrNull {
                                        it.getRendererName().equals(name, ignoreCase = true) ||
                                            it.getRendererName().contains(name.substringBefore(' '), ignoreCase = true)
                                    }
                                }
                                val targetRuntime = if (rec.javaMajor == 8) {
                                    RuntimesManager.getExactJreName(8)
                                } else {
                                    RuntimesManager.getExactJreName(rec.javaMajor)
                                        ?: RuntimesManager.getNearestJreName(rec.javaMajor)
                                }

                                if (activeVersion != null) {
                                    val cfg = activeVersion.getVersionConfig()
                                    cfg.ramAllocation = rec.ramMb
                                    if (targetRuntime != null) cfg.javaRuntime = targetRuntime
                                    if (targetRenderer != null) cfg.renderer = targetRenderer.getUniqueIdentifier()
                                    cfg.save()
                                } else {
                                    GameSettings.ramAllocation.save(rec.ramMb)
                                    if (targetRuntime != null) GameSettings.javaRuntime.save(targetRuntime)
                                    if (targetRenderer != null) RendererSettings.renderer.save(targetRenderer.getUniqueIdentifier())
                                }
                                val javaNote = if (rec.javaMajor == 8 && targetRuntime == null) {
                                    "Java 8 missing (import Internal-8)"
                                } else {
                                    "Java ${rec.javaMajor}"
                                }
                                statusBanner = "Auto-Tuned: ${NsRuntimeHelper.formatRamMb(rec.ramMb)} RAM, $javaNote, " +
                                    "${targetRenderer?.getRendererName() ?: "Default"}, ${rec.powerProfile.shortLabel} mode."
                                refreshTick++
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NsPalette.Accent,
                            contentColor = NsPalette.OnAccent
                        )
                    ) {
                        Text("Apply Optimal", maxLines = 1)
                    }
                }
            }
        }

        // 2. Smart Crash Doctor
        item(key = "doctor") {
            val diag = crashDiagnosis
            ToolCard(
                title = "Smart Crash Doctor",
                subtitle = if (diag != null) "${diag.headline} (${diag.sourceFileName})"
                else "No recent crashes detected — all clear"
            ) {
                if (diag != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = diag.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = NsPalette.Warning,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                when (val act = diag.action) {
                                    is CrashFixAction.SwitchJava -> {
                                        val jre = RuntimesManager.getExactJreName(act.majorVersion)
                                        if (jre != null && activeVersion != null) {
                                            activeVersion.getVersionConfig().apply {
                                                javaRuntime = jre
                                                save()
                                            }
                                            statusBanner = "Switched ${activeVersion.getVersionName()} to $jre."
                                        } else {
                                            onOpenJavaManager()
                                        }
                                    }
                                    is CrashFixAction.BumpRam -> {
                                        if (activeVersion != null) {
                                            val safeMaxRam = if (deviceTotalRamMb > 0) {
                                                (deviceTotalRamMb - 1536).coerceAtLeast(1024)
                                            } else {
                                                4096
                                            }
                                            val cfg = activeVersion.getVersionConfig()
                                            val cur = cfg.ramAllocation.takeIf { it >= 256 } ?: GameSettings.ramAllocation.getOrMin()
                                            if (cur >= safeMaxRam) {
                                                statusBanner = "RAM is already at safe device ceiling (${NsRuntimeHelper.formatRamMb(safeMaxRam)})."
                                            } else {
                                                val next = (cur + act.deltaMb).coerceAtMost(safeMaxRam)
                                                cfg.ramAllocation = next
                                                cfg.save()
                                                statusBanner = "Raised RAM to ${NsRuntimeHelper.formatRamMb(next)}."
                                            }
                                        }
                                    }
                                    is CrashFixAction.OpenMods -> {
                                        if (activeVersion != null) onOpenVersionMods(activeVersion)
                                    }
                                    CrashFixAction.SwitchRenderer -> {
                                        if (activeVersion != null) onOpenVersionSettings(activeVersion)
                                    }
                                    CrashFixAction.OpenStorage -> onOpenStorage()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NsPalette.Accent,
                                contentColor = NsPalette.OnAccent
                            )
                        ) {
                            val label = when (val act = diag.action) {
                                is CrashFixAction.SwitchJava -> "Use Java ${act.majorVersion}"
                                is CrashFixAction.BumpRam -> "+${act.deltaMb} MB"
                                is CrashFixAction.OpenMods -> "Open Mods"
                                CrashFixAction.SwitchRenderer -> "Renderer"
                                CrashFixAction.OpenStorage -> "Storage"
                            }
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. MC options.txt Optimizer
        item(key = "options") {
            ToolCard(
                title = "Minecraft options.txt Optimizer",
                subtitle = "Tunes render/sim distance, particles, clouds & FPS cap with automatic backup"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerProfile.entries.chunked(2).forEach { rowProfiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowProfiles.forEach { profile ->
                                OutlinedButton(
                                    enabled = activeVersion != null,
                                    onClick = { applyPowerProfileAndOptions(profile, true, true) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextPrimary)
                                ) {
                                    Text(profile.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (hasOptionsBackup && activeVersion != null) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val restored = withContext(Dispatchers.IO) {
                                        NsOptionsOptimizer.restoreBackup(activeVersion.getGameDir())
                                    }
                                    statusBanner = if (restored) "Restored original options.txt." else "No backup found."
                                    refreshTick++
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, NsPalette.BorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextSecondary)
                        ) {
                            Text("Restore Original options.txt", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4. Mod Health Scanner
        item(key = "mods") {
            val report = modReport
            ToolCard(
                title = "Mod Health Scanner",
                subtitle = when {
                    activeVersion == null -> "No active instance selected"
                    report == null -> "Scanning mods folder…"
                    report.isHealthy -> "${report.enabledModCount} enabled mod(s) · No conflicts found"
                    else -> "${report.enabledModCount} mod(s) · ${report.issues.size} issue(s) found"
                }
            ) {
                if (report != null && report.issues.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        report.issues.forEach { issue ->
                            Text(
                                text = "• ${issue.title}: ${issue.detail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (issue.severity == ModIssueSeverity.WARNING) NsPalette.Warning else NsPalette.TextSecondary
                            )
                        }
                        activeVersion?.let { ver ->
                            OutlinedButton(
                                onClick = { onOpenVersionMods(ver) },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, NsPalette.BorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NsPalette.TextPrimary)
                            ) {
                                Text("Open Mods Manager")
                            }
                        }
                    }
                }
            }
        }

        // 5. Setup Codes (Shareable few-KB preset for Discord & YouTube)
        item(key = "setup_codes") {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NsPalette.Accent,
                unfocusedBorderColor = NsPalette.BorderStrong,
                focusedTextColor = NsPalette.TextPrimary,
                unfocusedTextColor = NsPalette.TextPrimary,
                focusedLabelColor = NsPalette.TextPrimary,
                unfocusedLabelColor = NsPalette.TextSecondary,
                cursorColor = NsPalette.Accent
            )
            ToolCard(
                title = "Setup Codes (Share on Discord / YouTube)",
                subtitle = "Export or import lightweight NS1: config codes (no giant ZIPs)"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = activeVersion != null,
                            onClick = {
                                activeVersion?.let { ver ->
                                    val info = ver.getVersionInfo()
                                    val cfg = ver.getVersionConfig()
                                    val modsDir = VersionFolders.MOD.getDir(ver.getGameDir())
                                    val detectedSlugs = NsModpackPreset.FPS_MOD_SLUGS.filter { slug ->
                                        NsModpackPreset.isModSlugAlreadyInstalled(modsDir.list()?.toList().orEmpty(), slug)
                                    }
                                    val rendererName = Renderers.getRenderers()
                                        .firstOrNull { it.getUniqueIdentifier() == ver.getRenderer() }
                                        ?.getRendererName().orEmpty()
                                    val preset = NsSetupPreset(
                                        name = ver.getVersionName(),
                                        mcVersion = info?.minecraftVersion ?: ver.getVersionName(),
                                        loader = info?.primaryLoader?.loader?.displayName?.lowercase() ?: "vanilla",
                                        powerProfile = LauncherSettings.powerProfile.getValue().name,
                                        rendererName = rendererName,
                                        ramMb = cfg.ramAllocation.takeIf { it >= 256 } ?: GameSettings.ramAllocation.getOrMin(),
                                        modSlugs = detectedSlugs,
                                        author = "Nova Slayer"
                                    )
                                    val code = NsSetupCode.encodeSetupCode(preset)
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    if (cm != null) {
                                        cm.setPrimaryClip(ClipData.newPlainText("NS Setup Code", code))
                                        codeCopied = true
                                        statusBanner = "Copied setup code (${code.length} chars) to clipboard!"
                                    } else {
                                        statusBanner = "Clipboard unavailable."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NsPalette.Accent,
                                contentColor = NsPalette.OnAccent
                            )
                        ) {
                            NsMorphCopyCheckIcon(
                                copied = codeCopied,
                                tint = NsPalette.OnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (codeCopied) "Copied!" else "Copy Active Setup Code", maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = NsPalette.Border)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = importCodeInput,
                            onValueChange = { importCodeInput = it },
                            label = { Text("Paste NS1:... code") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = importCodeInput.isNotBlank(),
                            onClick = {
                                val preset = NsSetupCode.decodeSetupCode(importCodeInput)
                                if (preset == null) {
                                    statusBanner = "Invalid setup code. Codes start with NS1:."
                                } else {
                                    val profile = runCatching { PowerProfile.valueOf(preset.powerProfile) }
                                        .getOrDefault(PowerProfile.BALANCED)
                                    applyPowerProfileAndOptions(profile, activeVersion != null, false)
                                    val matchedRenderer = Renderers.getRenderers().firstOrNull {
                                        preset.rendererName.isNotBlank() &&
                                            it.getRendererName().equals(preset.rendererName, ignoreCase = true)
                                    }
                                    var modNote = ""
                                    if (activeVersion != null) {
                                        activeVersion.getVersionConfig().apply {
                                            ramAllocation = preset.ramMb
                                            if (matchedRenderer != null) renderer = matchedRenderer.getUniqueIdentifier()
                                            save()
                                        }
                                        val hasFabricOrQuilt = NsModpackPreset.resolveLoaderSlug(
                                            activeVersion.getVersionInfo()?.primaryLoader?.loader
                                        ) != null
                                        if (preset.modSlugs.isNotEmpty() && hasFabricOrQuilt) {
                                            val appContext = context.applicationContext
                                            modNote = " Downloading ${preset.modSlugs.size} mod(s)…"
                                            TaskSystem.submitTask(
                                                Task.runTask(
                                                    id = "ns_setup_mods_${activeVersion.getVersionName()}",
                                                    dispatcher = Dispatchers.IO,
                                                    task = { task ->
                                                        val result = NsModpackPreset.installModSlugs(activeVersion, preset.modSlugs) { p, m ->
                                                            task.updateProgress(p)
                                                            task.updateMessage(androidText(m))
                                                        }
                                                        val parts = buildList {
                                                            if (result.installed.isNotEmpty()) add("Installed ${result.installed.size}")
                                                            if (result.skipped.isNotEmpty()) add("Skipped ${result.skipped.size}")
                                                            if (result.unavailable.isNotEmpty()) add("Unavailable ${result.unavailable.size}")
                                                            if (result.failed.isNotEmpty()) add("Failed ${result.failed.size}")
                                                        }
                                                        val summary = if (parts.isEmpty()) "Setup mods: no changes." else "Setup mods: ${parts.joinToString(", ")}."
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(appContext, summary, Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                )
                                            )
                                        } else if (preset.modSlugs.isNotEmpty()) {
                                            modNote = " Mods skipped (requires Fabric/Quilt)."
                                        }
                                    } else {
                                        GameSettings.ramAllocation.save(preset.ramMb)
                                        if (matchedRenderer != null) RendererSettings.renderer.save(matchedRenderer.getUniqueIdentifier())
                                    }
                                    importCodeInput = ""
                                    statusBanner = "Imported '${preset.name}' (${profile.shortLabel}, ${NsRuntimeHelper.formatRamMb(preset.ramMb)}).$modNote"
                                    refreshTick++
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NsPalette.Accent,
                                contentColor = NsPalette.OnAccent
                            )
                        ) {
                            Text("Import")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = NsPalette.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted
                )
            }
            content()
        }
    }
}
