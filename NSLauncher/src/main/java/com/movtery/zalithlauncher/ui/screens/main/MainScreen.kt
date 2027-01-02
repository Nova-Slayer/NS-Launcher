/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Modifications Copyright (C) 2027 Nova Slayer (NS Launcher)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.main

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.RegisteredTaskFlow
import com.movtery.zalithlauncher.coroutine.TaskStage
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.AndroidStringText
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.components.NsAmbientMeshBackground
import com.movtery.zalithlauncher.ui.components.NsMorphPlusCloseIcon
import com.movtery.zalithlauncher.ui.screens.BackStackNavKey
import com.movtery.zalithlauncher.ui.screens.NavStateHost
import com.movtery.zalithlauncher.ui.screens.NestedNavDisplay
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.screens.clearWith
import com.movtery.zalithlauncher.ui.screens.content.AccountManageScreen
import com.movtery.zalithlauncher.ui.screens.content.DownloadScreen
import com.movtery.zalithlauncher.ui.screens.content.FileSelectorScreen
import com.movtery.zalithlauncher.ui.screens.content.FirstLoginMenu
import com.movtery.zalithlauncher.ui.screens.content.LauncherScreen
import com.movtery.zalithlauncher.ui.screens.content.LicenseScreen
import com.movtery.zalithlauncher.ui.screens.content.LogViewScreen
import com.movtery.zalithlauncher.ui.screens.content.MoreHubScreen
import com.movtery.zalithlauncher.ui.screens.content.MultiplayerScreen
import com.movtery.zalithlauncher.ui.screens.content.NsToolsScreen
import com.movtery.zalithlauncher.ui.screens.content.SettingsScreen
import com.movtery.zalithlauncher.ui.screens.content.StorageManagerScreen
import com.movtery.zalithlauncher.ui.screens.content.VersionExportScreen
import com.movtery.zalithlauncher.ui.screens.content.VersionSettingsScreen
import com.movtery.zalithlauncher.ui.screens.content.VersionsManageScreen
import com.movtery.zalithlauncher.ui.screens.content.WebViewScreen
import com.movtery.zalithlauncher.ui.screens.content.addoninfo.AddonInfoScreen
import com.movtery.zalithlauncher.ui.screens.content.navigateToDownload
import com.movtery.zalithlauncher.ui.screens.navigateTo
import com.movtery.zalithlauncher.ui.screens.onBack
import com.movtery.zalithlauncher.ui.screens.NsMotion
import com.movtery.zalithlauncher.ui.screens.rememberDirectionalTabTransitionSpec
import com.movtery.zalithlauncher.ui.screens.rememberPopTransitionSpec
import com.movtery.zalithlauncher.ui.theme.NsPalette
import com.movtery.zalithlauncher.ui.theme.cardColor
import com.movtery.zalithlauncher.ui.theme.onCardColor
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import com.movtery.zalithlauncher.viewmodel.EventViewModel
import com.movtery.zalithlauncher.viewmodel.ModifyVersionViewModel
import com.movtery.zalithlauncher.viewmodel.ModpackImportViewModel
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import com.movtery.zalithlauncher.viewmodel.sendKeepScreen
import com.movtery.zalithlauncher.viewmodel.sendToast
import kotlinx.coroutines.flow.combine

private enum class NsRootTab(
    val label: String,
    @param:DrawableRes val icon: Int,
) {
    PLAY("Play", R.drawable.ic_play_arrow_filled),
    INSTANCES("Instances", R.drawable.ic_dashboard_outlined),
    DOWNLOAD("Download", R.drawable.ic_download_2_outlined),
    MORE("More", R.drawable.ic_settings_filled),
}

@Composable
fun MainScreen(
    screenBackStackModel: ScreenBackStackViewModel,
    eventViewModel: EventViewModel,
    modpackImportViewModel: ModpackImportViewModel,
    modifyVersionViewModel: ModifyVersionViewModel,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit
) {
    val tasks by TaskSystem.tasksFlow.collectAsStateWithLifecycle()
    val taskFlows by TaskSystem.taskFlowsFlow.collectAsStateWithLifecycle()
    val hasActiveTasks = tasks.isNotEmpty() || taskFlows.isNotEmpty()
    var showTaskSheet by remember { mutableStateOf(false) }
    var tabTransitionDirection by remember { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        combine(TaskSystem.tasksFlow, TaskSystem.taskFlowsFlow) { t, f ->
            t.isNotEmpty() || f.isNotEmpty()
        }.collect { running ->
            eventViewModel.sendKeepScreen(running)
            if (!running) showTaskSheet = false
        }
    }

    val toMainScreen: () -> Unit = {
        screenBackStackModel.mainScreen.clearWith(NormalNavKey.LauncherMain)
    }

    val mainScreenKey = screenBackStackModel.mainScreen.currentKey
    val currentTab = when (mainScreenKey) {
        null, is NormalNavKey.LauncherMain -> NsRootTab.PLAY
        is NormalNavKey.VersionsManager -> NsRootTab.INSTANCES
        is NestedNavKey.Download -> NsRootTab.DOWNLOAD
        is NormalNavKey.MoreHub -> NsRootTab.MORE
        else -> null
    }
    val hideBottomBar = mainScreenKey is NormalNavKey.FileSelector ||
        mainScreenKey is NormalNavKey.LogView ||
        mainScreenKey is NormalNavKey.WebScreen ||
        mainScreenKey is NormalNavKey.License
    val showCompactHeader = currentTab == null

    val ambientMeshEnabled = LauncherSettings.ambientMesh.state

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = NsPalette.Canvas,
        contentColor = NsPalette.TextPrimary
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle zero-FBO flowing ambient gradient mesh (pauses automatically off-screen)
            NsAmbientMeshBackground(
                enabled = ambientMeshEnabled,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                // Compact sub-screen header on every non-root screen (always has Back + Home)
                if (showCompactHeader) {
                    SubScreenHeader(
                        mainScreenKey = mainScreenKey,
                        onBackClick = { onBack(screenBackStackModel.mainScreen.backStack) },
                        onHomeClick = toMainScreen
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    NavStateHost(rootKey = screenBackStackModel.mainScreen) {
                        val tabDirectionProvider = remember { { tabTransitionDirection } }
                        NavigationUI(
                            modifier = Modifier.fillMaxSize(),
                            screenBackStackModel = screenBackStackModel,
                            tabDirectionProvider = tabDirectionProvider,
                            toMainScreen = {
                                val from = currentTab?.ordinal
                                tabTransitionDirection = NsMotion.tabDirection(from, NsRootTab.PLAY.ordinal)
                                toMainScreen()
                            },
                            eventViewModel = eventViewModel,
                            modpackImportViewModel = modpackImportViewModel,
                            modifyVersionViewModel = modifyVersionViewModel,
                            submitError = submitError
                        )
                    }

                    // Dim scrim when the task pill morphs open into the full task panel
                    AnimatedVisibility(
                        visible = showTaskSheet && hasActiveTasks,
                        enter = fadeIn(tween(180, easing = NsMotion.GlideEasing)),
                        exit = fadeOut(tween(140, easing = NsMotion.GlideEasing))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { showTaskSheet = false }
                                )
                        )
                    }
                }

                // Morphing navigation container: docked mini task pill grows smoothly into full panel
                AnimatedVisibility(
                    visible = hasActiveTasks,
                    enter = fadeIn(tween(160, easing = NsMotion.GlideEasing)) +
                        slideInVertically(tween(200, easing = NsMotion.GlideEasing)) { it / 2 },
                    exit = fadeOut(tween(130, easing = NsMotion.GlideEasing)) +
                        slideOutVertically(tween(150, easing = NsMotion.GlideEasing)) { it / 2 }
                ) {
                    MorphingTaskContainer(
                        expanded = showTaskSheet,
                        tasks = tasks,
                        taskFlows = taskFlows,
                        onToggle = { showTaskSheet = !showTaskSheet },
                        onClose = { showTaskSheet = false }
                    )
                }

                if (!hideBottomBar) {
                    NsBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            val from = currentTab?.ordinal
                            tabTransitionDirection = NsMotion.tabDirection(from, tab.ordinal)
                            when (tab) {
                                NsRootTab.PLAY -> screenBackStackModel.mainScreen.clearWith(NormalNavKey.LauncherMain)
                                NsRootTab.INSTANCES -> screenBackStackModel.mainScreen.clearWith(NormalNavKey.VersionsManager)
                                NsRootTab.DOWNLOAD -> screenBackStackModel.navigateToDownload()
                                NsRootTab.MORE -> screenBackStackModel.mainScreen.clearWith(NormalNavKey.MoreHub)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubScreenHeader(
    mainScreenKey: TitledNavKey?,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit
) {
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val parentRes = mainScreenKey?.title
    val childRes = (mainScreenKey as? BackStackNavKey<*>)?.currentKey?.title

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NsPalette.NavBar)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { backDispatcher?.onBackPressed() ?: onBackClick() },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.generic_back),
                    tint = NsPalette.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onHomeClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_home_filled),
                    contentDescription = stringResource(R.string.generic_main_menu),
                    tint = NsPalette.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            if (parentRes != null) {
                val titleText = if (childRes != null) {
                    androidText(parentRes, androidText(" · "), childRes)
                } else {
                    parentRes
                }
                AndroidStringText(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = NsPalette.Border)
    }
}

@Composable
private fun NsBottomNavBar(
    currentTab: NsRootTab?,
    onSelectTab: (NsRootTab) -> Unit
) {
    var lastSelectedIndex by remember { mutableIntStateOf(currentTab?.ordinal ?: 0) }
    var barInnerWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    LaunchedEffect(currentTab) {
        if (currentTab != null) lastSelectedIndex = currentTab.ordinal
    }

    val tabCount = NsRootTab.entries.size
    val pillIndex = animateFloatAsState(
        targetValue = (currentTab?.ordinal ?: lastSelectedIndex).toFloat(),
        animationSpec = spring(
            dampingRatio = 0.90f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ns_tab_pill_index"
    )
    val pillAlpha = animateFloatAsState(
        targetValue = if (currentTab != null) 1f else 0f,
        animationSpec = tween(durationMillis = 140, easing = NsMotion.GlideEasing),
        label = "ns_tab_pill_alpha"
    )
    val slotWidthPx = if (barInnerWidthPx > 0) barInnerWidthPx.toFloat() / tabCount else 0f
    val slotWidthDp = with(density) { slotWidthPx.toDp() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NsPalette.NavBar)
    ) {
        HorizontalDivider(thickness = 1.dp, color = NsPalette.Border)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .onSizeChanged { if (barInnerWidthPx != it.width) barInnerWidthPx = it.width }
        ) {
            if (barInnerWidthPx > 0) {
                val targetTabIndex = (currentTab?.ordinal ?: lastSelectedIndex).toFloat()
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val currentIdx = pillIndex.value
                            val travel = kotlin.math.abs(targetTabIndex - currentIdx).coerceIn(0f, 1.5f)
                            translationX = currentIdx * slotWidthPx
                            scaleX = 1f + travel * 0.14f
                            scaleY = 1f - travel * 0.08f
                            alpha = pillAlpha.value
                        }
                        .padding(horizontal = 4.dp)
                        .background(NsPalette.Accent, RoundedCornerShape(10.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NsRootTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) NsPalette.OnAccent else NsPalette.TextSecondary,
                        animationSpec = tween(durationMillis = 140, easing = NsMotion.GlideEasing),
                        label = "ns_tab_content_color_${tab.name}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingTaskContainer(
    expanded: Boolean,
    tasks: List<com.movtery.zalithlauncher.coroutine.Task>,
    taskFlows: List<RegisteredTaskFlow>,
    onToggle: () -> Unit,
    onClose: () -> Unit
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 18.dp else 999.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "ns_task_corner"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (expanded) 12.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "ns_task_hpad"
    )
    val count = tasks.size + taskFlows.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NsPalette.NavBar)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = if (expanded) NsPalette.Card else NsPalette.Elevated,
            border = BorderStroke(1.dp, NsPalette.BorderStrong),
            modifier = Modifier
                .padding(horizontal = horizontalPad)
                .then(if (expanded) Modifier.fillMaxWidth() else Modifier)
        ) {
            AnimatedContent(
                targetState = expanded,
                transitionSpec = {
                    ContentTransform(
                        targetContentEnter = fadeIn(tween(180, easing = NsMotion.GlideEasing)) +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium)
                            ),
                        initialContentExit = fadeOut(tween(110, easing = NsMotion.GlideEasing)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = tween(110, easing = NsMotion.GlideEasing)
                            ),
                        sizeTransform = SizeTransform(clip = true) { _, _ ->
                            spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
                        }
                    )
                },
                label = "ns_task_morph"
            ) { isExpanded ->
                if (!isExpanded) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onToggle)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .width(48.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = NsPalette.Accent,
                            trackColor = NsPalette.Card
                        )
                        Text(
                            text = if (count == 1) "1 task running" else "$count tasks running",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = NsPalette.TextPrimary
                        )
                        NsMorphPlusCloseIcon(
                            isOpen = false,
                            tint = NsPalette.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.main_task_menu),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NsPalette.TextPrimary
                                )
                                Text(
                                    text = if (count == 1) "1 active" else "$count active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NsPalette.TextMuted
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(28.dp)
                            ) {
                                NsMorphPlusCloseIcon(
                                    isOpen = true,
                                    tint = NsPalette.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 4.dp)
                        ) {
                            items(tasks, key = { it.id }) { task ->
                                val taskProgress by task.progress.collectAsStateWithLifecycle()
                                val taskMessage by task.message.collectAsStateWithLifecycle()
                                val rateBytesPerSec by task.rateBytesPerSec.collectAsStateWithLifecycle()
                                TaskItem(
                                    taskProgress = taskProgress,
                                    taskMessage = taskMessage,
                                    rateBytesPerSec = rateBytesPerSec,
                                    modifier = Modifier.fillMaxWidth(),
                                    onCancelClick = { TaskSystem.cancelTask(task.id) }
                                )
                            }
                            items(taskFlows, key = { "task_flow_" + it.id }) { registeredFlow ->
                                TaskFlowItem(
                                    modifier = Modifier.fillMaxWidth(),
                                    registeredFlow = registeredFlow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationUI(
    modifier: Modifier = Modifier,
    screenBackStackModel: ScreenBackStackViewModel,
    tabDirectionProvider: () -> Int,
    toMainScreen: () -> Unit,
    eventViewModel: EventViewModel,
    modpackImportViewModel: ModpackImportViewModel,
    modifyVersionViewModel: ModifyVersionViewModel,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit
) {
    val context = LocalContext.current
    val backStack = screenBackStackModel.mainScreen.backStack
    val currentKey = backStack.lastOrNull()

    LaunchedEffect(currentKey) {
        screenBackStackModel.mainScreen.currentKey = currentKey
    }

    if (backStack.isNotEmpty()) {
        val navigateToVersions: (Version) -> Unit = { version ->
            screenBackStackModel.mainScreen.navigateTo(
                screenKey = NestedNavKey.VersionSettings(version),
                useClassEquality = true
            )
        }
        val navigateToVersionMods: (Version) -> Unit = { version ->
            val key = NestedNavKey.VersionSettings(version).apply {
                backStack.clearWith(NormalNavKey.Versions.ModsManager)
            }
            screenBackStackModel.mainScreen.navigateTo(
                screenKey = key,
                useClassEquality = true
            )
        }
        val navigateToExport: (Version) -> Unit = { version ->
            screenBackStackModel.mainScreen.removeAndNavigateTo(
                remove = NestedNavKey.VersionSettings::class,
                screenKey = NestedNavKey.VersionExport(version),
                useClassEquality = true
            )
        }
        val openSettingsAt: (NormalNavKey.Settings) -> Unit = { target ->
            screenBackStackModel.settingsScreen.backStack.clearWith(target)
            screenBackStackModel.mainScreen.removeAndNavigateTo(
                removes = screenBackStackModel.clearBeforeNavKeys,
                screenKey = screenBackStackModel.settingsScreen
            )
        }

        NestedNavDisplay(
            ownerKey = screenBackStackModel.mainScreen,
            backStack = backStack,
            modifier = modifier,
            onBack = { onBack(backStack) },
            transitionSpec = rememberDirectionalTabTransitionSpec(tabDirectionProvider),
            popTransitionSpec = rememberPopTransitionSpec(),
            entryProvider = entryProvider {
                entry<NormalNavKey.LauncherMain> {
                    LauncherScreen(
                        backStackViewModel = screenBackStackModel,
                        navigateToVersions = navigateToVersions,
                        onLaunchGame = { version ->
                            eventViewModel.sendEvent(EventViewModel.Event.Launch.Game(version))
                        },
                        onQuickPlayServer = { version, address ->
                            val target = (version ?: VersionsManager.currentVersion.value)?.takeIf { it.isValid() }
                            if (target != null) {
                                eventViewModel.sendEvent(EventViewModel.Event.Launch.PlayServer(target, address))
                            } else {
                                eventViewModel.sendToast(androidText(R.string.game_launch_no_version))
                                screenBackStackModel.mainScreen.navigateTo(NormalNavKey.VersionsManager)
                            }
                        },
                        onOpenLink = { eventViewModel.sendEvent(EventViewModel.Event.OpenLink(it)) },
                        startGuideOnce = { },
                        onExportVersion = navigateToExport,
                        onOpenFileManager = { path ->
                            eventViewModel.sendEvent(EventViewModel.Event.OpenFileManager(rootPath = path))
                        },
                        onOpenJavaManager = { openSettingsAt(NormalNavKey.Settings.JavaManager) },
                        onOpenStorage = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.StorageManager)
                        },
                        onOpenTools = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.NsTools)
                        },
                        onOpenVersionMods = navigateToVersionMods
                    )
                }
                entry<NormalNavKey.MoreHub> {
                    MoreHubScreen(
                        onOpenTools = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.NsTools)
                        },
                        onOpenStorage = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.StorageManager)
                        },
                        onOpenAccounts = {
                            screenBackStackModel.mainScreen.navigateTo(
                                screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                                useClassEquality = true
                            )
                        },
                        onOpenSettings = { openSettingsAt(NormalNavKey.Settings.Renderer) },
                        onOpenFileManager = {
                            eventViewModel.sendEvent(
                                EventViewModel.Event.OpenFileManager(
                                    rootPath = PathManager.DIR_FILES_EXTERNAL.absolutePath
                                )
                            )
                        },
                        onOpenMultiplayer = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.Multiplayer)
                        },
                        onOpenControlsEditor = { openSettingsAt(NormalNavKey.Settings.ControlManager) },
                        onOpenLogs = {
                            eventViewModel.sendEvent(
                                EventViewModel.Event.OpenFileManager(
                                    rootPath = PathManager.getLauncherLogsDir(context).absolutePath
                                )
                            )
                        },
                        onOpenAbout = { openSettingsAt(NormalNavKey.Settings.AboutInfo) }
                    )
                }
                entry<NormalNavKey.StorageManager> {
                    StorageManagerScreen(
                        onOpenFileManager = { path ->
                            eventViewModel.sendEvent(EventViewModel.Event.OpenFileManager(rootPath = path))
                        },
                        onOpenJavaManager = { openSettingsAt(NormalNavKey.Settings.JavaManager) }
                    )
                }
                entry<NormalNavKey.NsTools> {
                    NsToolsScreen(
                        onOpenStorage = {
                            screenBackStackModel.mainScreen.navigateTo(NormalNavKey.StorageManager)
                        },
                        onOpenJavaManager = { openSettingsAt(NormalNavKey.Settings.JavaManager) },
                        onOpenVersionMods = navigateToVersionMods,
                        onOpenVersionSettings = navigateToVersions
                    )
                }
                entry<NestedNavKey.Settings> { key ->
                    SettingsScreen(
                        key = key,
                        backStackViewModel = screenBackStackModel,
                        openLicenseScreen = { raw -> backStack.navigateTo(NormalNavKey.License(raw)) },
                        eventViewModel = eventViewModel,
                        submitError = submitError
                    )
                }
                entry<NormalNavKey.License> { key ->
                    LicenseScreen(
                        key = key,
                        backStackViewModel = screenBackStackModel
                    )
                }
                entry<NestedNavKey.AccountManager> { key ->
                    AccountManageScreen(
                        key = key,
                        backStackViewModel = screenBackStackModel,
                        backToMainScreen = toMainScreen,
                        openLink = { url -> eventViewModel.sendEvent(EventViewModel.Event.OpenLink(url)) },
                        eventViewModel = eventViewModel,
                        submitError = submitError
                    )
                }
                entry<NormalNavKey.WebScreen> { key ->
                    WebViewScreen(
                        key = key,
                        backStackViewModel = screenBackStackModel,
                        eventViewModel = eventViewModel
                    )
                }
                entry<NormalNavKey.VersionsManager> {
                    VersionsManageScreen(
                        backScreenViewModel = screenBackStackModel,
                        navigateToVersions = navigateToVersions,
                        navigateToExport = navigateToExport,
                        eventViewModel = eventViewModel,
                        submitError = submitError
                    )
                }
                entry<NormalNavKey.FileSelector> { key ->
                    FileSelectorScreen(
                        key = key,
                        backScreenViewModel = screenBackStackModel
                    ) {
                        backStack.removeLastOrNull()
                    }
                }
                entry<NestedNavKey.VersionSettings> { key ->
                    VersionSettingsScreen(
                        key = key,
                        modifyViewModel = modifyVersionViewModel,
                        backScreenViewModel = screenBackStackModel,
                        backToMainScreen = toMainScreen,
                        onExportModpack = { navigateToExport(key.version) },
                        eventViewModel = eventViewModel,
                        submitError = submitError
                    )
                }
                entry<NestedNavKey.VersionExport> { key ->
                    VersionExportScreen(
                        key = key,
                        backScreenViewModel = screenBackStackModel,
                        eventViewModel = eventViewModel,
                        backToMainScreen = toMainScreen
                    )
                }
                entry<NestedNavKey.Download> { key ->
                    DownloadScreen(
                        key = key,
                        backScreenViewModel = screenBackStackModel,
                        eventViewModel = eventViewModel,
                        modpackImportViewModel = modpackImportViewModel,
                        submitError = submitError
                    )
                }
                entry<NestedNavKey.AddonInfo> { key ->
                    AddonInfoScreen(
                        key = key,
                        mainScreenKey = screenBackStackModel.mainScreen.currentKey,
                        addonInfoScreenKey = key.currentKey,
                        eventViewModel = eventViewModel,
                        submitError = submitError,
                    )
                }
                entry<NormalNavKey.Multiplayer> {
                    MultiplayerScreen(
                        backScreenViewModel = screenBackStackModel,
                        eventViewModel = eventViewModel
                    )
                }
                entry<NormalNavKey.LogView> { key ->
                    LogViewScreen(
                        key = key,
                        backStackViewModel = screenBackStackModel,
                    )
                }
            }
        )
    } else {
        Box(modifier)
    }
}

@Composable
private fun TaskFlowItem(
    registeredFlow: RegisteredTaskFlow,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = cardColor(false),
    contentColor: Color = onCardColor()
) {
    val tasks by registeredFlow.tasksFlow.collectAsStateWithLifecycle()
    val taskStages = tasks.map { titledTask ->
        titledTask.task.stage.collectAsStateWithLifecycle()
    }
    val runningTask = tasks.zip(taskStages).firstOrNull { it.second.value == TaskStage.RUNNING }?.first

    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        contentColor = contentColor,
        onClick = { TaskSystem.setFlowHidden(registeredFlow.id, false) }
    ) {
        Row(
            modifier = Modifier.padding(all = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AndroidStringText(
                    text = registeredFlow.title,
                    style = MaterialTheme.typography.labelLarge
                )
                runningTask?.let { titledTask ->
                    AndroidStringText(
                        text = titledTask.title,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right_rounded),
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun TaskItem(
    taskProgress: Float,
    taskMessage: AndroidStringText?,
    rateBytesPerSec: Long?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = cardColor(false),
    contentColor: Color = onCardColor(),
    onCancelClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(all = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.CenterVertically),
                onClick = onCancelClick
            ) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.generic_cancel)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            ) {
                taskMessage?.let { message ->
                    AndroidStringText(
                        text = message,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (taskProgress < 0) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { taskProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    taskProgress.takeIf { it >= 0f }?.let { progress ->
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    rateBytesPerSec?.let { bytes ->
                        val text = remember(bytes) { "${formatFileSize(bytes)}/s" }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
