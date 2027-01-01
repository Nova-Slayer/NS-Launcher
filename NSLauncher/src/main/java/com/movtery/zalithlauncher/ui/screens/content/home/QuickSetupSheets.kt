/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.screens.content.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.multirt.Runtime
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.nslauncher.NsRuntimeHelper
import com.movtery.zalithlauncher.nslauncher.PowerProfile
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.unit.getOrMin
import com.movtery.zalithlauncher.ui.theme.NsPalette
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PowerProfilePickerSheet(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember { mutableStateOf(LauncherSettings.powerProfile.getValue()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NsPalette.Card,
        contentColor = NsPalette.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetHeader(
                title = "Power & Thermal Mode",
                subtitle = "Tunes resolution scale, sustained perf, refresh cap & GC flags to reduce heat and battery drain"
            )

            PowerProfile.entries.forEach { profile ->
                PickerOptionRow(
                    title = profile.displayName,
                    subtitle = profile.summary,
                    selected = selected == profile,
                    onClick = { selected = profile }
                )
            }

            Button(
                onClick = {
                    LauncherSettings.powerProfile.save(selected)
                    RendererSettings.resolutionRule.save(
                        com.movtery.zalithlauncher.setting.enums.ResolutionRule.PERCENTAGE
                    )
                    RendererSettings.resolutionRatio.save(selected.resolutionRatio)
                    RendererSettings.sustainedPerformance.save(selected.sustainedPerformance)
                    RendererSettings.requestMaxRefreshRate.save(selected.requestMaxRefreshRate)
                    onSaved()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Apply Profile", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RamPickerSheet(
    version: Version,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxMemory = remember { getMaxMemoryForSettings(context).coerceAtLeast(1024) }
    val globalRam = remember { GameSettings.ramAllocation.getOrMin().coerceIn(512, maxMemory) }
    val config = version.getVersionConfig()
    var useGlobal by remember(version) { mutableStateOf(config.ramAllocation < 256) }
    var sliderMb by remember(version) {
        mutableFloatStateOf(
            (if (config.ramAllocation >= 256) config.ramAllocation else globalRam)
                .coerceIn(512, maxMemory)
                .toFloat()
        )
    }
    val presets = remember(maxMemory) {
        listOf(2048, 3072, 4096, 6144, 8192).filter { it <= maxMemory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NsPalette.Card,
        contentColor = NsPalette.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SheetHeader(
                title = "RAM Allocation",
                subtitle = if (useGlobal) "Using global default ($globalRam MB)" else "Override for ${version.getVersionName()} (lower RAM runs cooler)"
            )

            GlobalToggleRow(
                checked = useGlobal,
                label = "Use Global Default ($globalRam MB)",
                onCheckedChange = { checked ->
                    useGlobal = checked
                    if (checked) sliderMb = globalRam.toFloat()
                }
            )

            if (!useGlobal) {
                Text(
                    text = "${sliderMb.roundToInt()} MB",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = NsPalette.TextPrimary
                )
                Slider(
                    value = sliderMb,
                    onValueChange = { sliderMb = ((it / 256f).roundToInt() * 256f).coerceIn(512f, maxMemory.toFloat()) },
                    valueRange = 512f..maxMemory.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = NsPalette.Accent,
                        activeTrackColor = NsPalette.Accent,
                        inactiveTrackColor = NsPalette.BorderStrong
                    )
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { mb ->
                        val selected = sliderMb.roundToInt() == mb
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NsPalette.Elevated else NsPalette.Pill,
                            border = BorderStroke(1.dp, if (selected) NsPalette.Accent else NsPalette.Border),
                            modifier = Modifier.clickable { sliderMb = mb.toFloat() }
                        ) {
                            Text(
                                text = NsRuntimeHelper.formatRamMb(mb),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) NsPalette.Accent else NsPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    config.ramAllocation = if (useGlobal) -1 else sliderMb.roundToInt()
                    config.save()
                    onSaved()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun RendererPickerSheet(
    version: Version,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val config = version.getVersionConfig()
    val globalId = remember { RendererSettings.renderer.getValue() }
    val renderers = remember { Renderers.getRenderers() }
    val globalLabel = remember(renderers, globalId) {
        renderers.firstOrNull { it.getUniqueIdentifier() == globalId }?.getRendererName() ?: "Default"
    }
    var useGlobal by remember(version) { mutableStateOf(config.renderer.isBlank()) }
    var selectedId by remember(version) {
        mutableStateOf(config.renderer.ifBlank { globalId })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NsPalette.Card,
        contentColor = NsPalette.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetHeader(
                title = "Renderer",
                subtitle = if (useGlobal) "Using global default ($globalLabel)" else "Override for ${version.getVersionName()}"
            )

            GlobalToggleRow(
                checked = useGlobal,
                label = "Use Global Default ($globalLabel)",
                onCheckedChange = { checked ->
                    useGlobal = checked
                    if (checked) selectedId = globalId
                }
            )

            if (!useGlobal) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    renderers.forEach { renderer ->
                        val id = renderer.getUniqueIdentifier()
                        PickerOptionRow(
                            title = renderer.getRendererName(),
                            subtitle = renderer.getRendererSummary(),
                            selected = selectedId == id,
                            onClick = { selectedId = id }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    config.renderer = if (useGlobal) "" else selectedId
                    config.save()
                    onSaved()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun JavaRuntimePickerSheet(
    version: Version,
    onOpenJavaManager: () -> Unit,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val config = version.getVersionConfig()
    val globalRuntime = remember { GameSettings.javaRuntime.getValue().ifBlank { "Internal-17" } }
    val runtimes by produceState<List<Runtime>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) { RuntimesManager.getRuntimes() }
    }
    var useGlobal by remember(version) { mutableStateOf(config.javaRuntime.isBlank()) }
    var selectedName by remember(version) {
        mutableStateOf<String?>(config.javaRuntime.ifBlank { null })
    }
    LaunchedEffect(runtimes) {
        if (selectedName.isNullOrBlank()) {
            selectedName = config.javaRuntime.ifBlank { runtimes.firstOrNull()?.name }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NsPalette.Card,
        contentColor = NsPalette.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetHeader(
                title = "Java Runtime",
                subtitle = if (useGlobal) "Using global default ($globalRuntime)" else "Override for ${version.getVersionName()} (Java 8, 17 & 21 bundled)"
            )

            GlobalToggleRow(
                checked = useGlobal,
                label = "Use Global Default ($globalRuntime)",
                onCheckedChange = { checked ->
                    useGlobal = checked
                    if (checked) selectedName = runtimes.firstOrNull()?.name
                }
            )

            if (!useGlobal) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    runtimes.forEach { rt ->
                        PickerOptionRow(
                            title = rt.name,
                            subtitle = "Java ${rt.javaVersion} · ${rt.versionString ?: "arm64"}",
                            selected = selectedName == rt.name,
                            onClick = { selectedName = rt.name }
                        )
                    }
                }
            }

            Text(
                text = "Manage or import custom runtimes in Java Runtime Manager →",
                style = MaterialTheme.typography.bodySmall,
                color = NsPalette.TextSecondary,
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onOpenJavaManager()
                    }
                    .padding(vertical = 2.dp)
            )

            Button(
                onClick = {
                    val chosen = selectedName
                    config.javaRuntime = if (useGlobal || chosen.isNullOrBlank()) "" else chosen
                    config.save()
                    onSaved()
                    onDismiss()
                },
                enabled = useGlobal || !selectedName.isNullOrBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NsPalette.Accent,
                    contentColor = NsPalette.OnAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = NsPalette.TextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = NsPalette.TextSecondary
        )
    }
}

@Composable
private fun GlobalToggleRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NsPalette.Pill,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = NsPalette.TextPrimary
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NsPalette.OnAccent,
                    checkedTrackColor = NsPalette.Accent,
                    uncheckedThumbColor = NsPalette.TextSecondary,
                    uncheckedTrackColor = NsPalette.Card
                )
            )
        }
    }
}

@Composable
private fun PickerOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NsPalette.Elevated else NsPalette.Pill,
        border = BorderStroke(1.dp, if (selected) NsPalette.Accent else NsPalette.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = NsPalette.TextPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = NsPalette.TextSecondary
                    )
                }
            }
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = NsPalette.Accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
