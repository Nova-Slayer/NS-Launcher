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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.theme.NsPalette

private data class HubTile(
    val title: String,
    val subtitle: String,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit
)

@Composable
fun MoreHubScreen(
    onOpenTools: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenControlsEditor: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val tiles = listOf(
        HubTile("NS Tools", "Auto-Tune, Doctor & Codes", R.drawable.ic_build_outlined, onOpenTools),
        HubTile("Storage Manager", "Cleaner, backups & runtimes", R.drawable.ic_auto_delete_outlined, onOpenStorage),
        HubTile("Accounts", "Local offline profiles", R.drawable.ic_person_filled, onOpenAccounts),
        HubTile("Settings", "Game, Java & Renderer", R.drawable.ic_settings_filled, onOpenSettings),
        HubTile("File Manager", "Browse game folders", R.drawable.ic_folder_filled, onOpenFileManager),
        HubTile("Multiplayer", "LAN relay (Terracotta)", R.drawable.ic_group_filled, onOpenMultiplayer),
        HubTile("Controls Editor", "Custom touch layouts", R.drawable.ic_videogame_asset_outlined, onOpenControlsEditor),
        HubTile("Logs & Crashes", "Browse launcher logs", R.drawable.ic_terminal_outlined, onOpenLogs),
        HubTile("About", "Nova Slayer · Discord · YouTube", R.drawable.ic_info_outlined, onOpenAbout),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MORE",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = NsPalette.TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NsPalette.Pill,
                border = BorderStroke(1.dp, NsPalette.Border)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · by Nova Slayer",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 190.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tiles, key = { it.title }) { tile ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Card,
                    border = BorderStroke(1.dp, NsPalette.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = tile.onClick)
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NsPalette.Pill,
                            border = BorderStroke(1.dp, NsPalette.Border),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(tile.icon),
                                contentDescription = tile.title,
                                tint = NsPalette.TextPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = NsPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = NsPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
