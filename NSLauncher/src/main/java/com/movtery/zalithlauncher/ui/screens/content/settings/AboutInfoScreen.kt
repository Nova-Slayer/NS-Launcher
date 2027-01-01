/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.ui.screens.content.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.path.URL_DISCORD
import com.movtery.zalithlauncher.path.URL_PROJECT
import com.movtery.zalithlauncher.path.URL_YOUTUBE
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.NsPalette

@Composable
fun AboutInfoScreen(
    key: NestedNavKey.Settings,
    settingsScreenKey: TitledNavKey?,
    mainScreenKey: TitledNavKey?,
    checkUpdate: () -> Unit,
    onViewSponsors: () -> Unit,
    openLicense: (raw: Int) -> Unit,
    openLink: (url: String) -> Unit
) {
    var showNoticesDialog by remember { mutableStateOf(false) }

    BaseScreen(
        Triple(key, mainScreenKey, false),
        Triple(NormalNavKey.Settings.AboutInfo, settingsScreenKey, false)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Creator & Brand Card
            item(key = "brand") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Card,
                    border = BorderStroke(1.dp, NsPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_ns_launcher_logo),
                            contentDescription = "NS Launcher",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "NS Launcher",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = NsPalette.TextPrimary
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} · Designed & Built by Nova Slayer",
                                style = MaterialTheme.typography.labelMedium,
                                color = NsPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Star our Repo Card
            item(key = "star") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NsPalette.Card,
                    border = BorderStroke(1.dp, NsPalette.BorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Like NS Launcher?",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = NsPalette.TextPrimary
                            )
                            Text(
                                text = "Star our repository on GitHub to support development",
                                style = MaterialTheme.typography.labelSmall,
                                color = NsPalette.TextSecondary
                            )
                        }
                        Button(
                            onClick = { openLink(URL_PROJECT) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NsPalette.Accent,
                                contentColor = NsPalette.OnAccent
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_star_filled),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Star on GitHub", maxLines = 1)
                        }
                    }
                }
            }

            // Community Links (Discord, YouTube, GitHub)
            item(key = "links") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SocialLinkCard(
                        modifier = Modifier.weight(1f),
                        title = "Discord",
                        subtitle = "Join our server",
                        icon = R.drawable.ic_group_filled,
                        onClick = { openLink(URL_DISCORD) }
                    )
                    SocialLinkCard(
                        modifier = Modifier.weight(1f),
                        title = "YouTube",
                        subtitle = "@novaslayeryt",
                        icon = R.drawable.ic_play_arrow_filled,
                        onClick = { openLink(URL_YOUTUBE) }
                    )
                    SocialLinkCard(
                        modifier = Modifier.weight(1f),
                        title = "GitHub",
                        subtitle = "Source & releases",
                        icon = R.drawable.ic_github,
                        onClick = { openLink(URL_PROJECT) }
                    )
                }
            }

            // Single discreet open-source license & notice footer
            item(key = "footer") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open Source · GPL-3.0 · License & Notices",
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showNoticesDialog = true }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showNoticesDialog) {
        AlertDialog(
            onDismissRequest = { showNoticesDialog = false },
            containerColor = NsPalette.Card,
            titleContentColor = NsPalette.TextPrimary,
            textContentColor = NsPalette.TextSecondary,
            title = { Text("License & Attribution") },
            text = {
                Text(
                    text = "NS Launcher is released under GNU GPL-3.0 by Nova Slayer.\n\n" +
                        "Contains open-source components under GPL-3.0 / LGPL-3.0 including ZalithLauncher2, PojavLauncher, and LTW (MojoLauncher/LTW). Full notices are bundled in NOTICE and LICENSE inside the repository."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoticesDialog = false
                        openLicense(R.raw.gpl_3_license)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NsPalette.Accent,
                        contentColor = NsPalette.OnAccent
                    )
                ) {
                    Text("View GPL-3.0")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoticesDialog = false }) {
                    Text("Close", color = NsPalette.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SocialLinkCard(
    title: String,
    subtitle: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NsPalette.Card,
        border = BorderStroke(1.dp, NsPalette.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = NsPalette.Pill,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = title,
                    tint = NsPalette.TextPrimary,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = NsPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NsPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
