package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.InstalledGameApp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PlasmaLime
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

@Composable
fun GamesLibraryScreen(
    strings: AppStrings,
    apps: List<InstalledGameApp>,
    searchQuery: String,
    gamesOnly: Boolean,
    onSearchChange: (String) -> Unit,
    onGamesOnlyChange: (Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onLaunchGame: (String) -> Unit,
    onOpenAddGameSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = remember(apps, searchQuery, gamesOnly) {
        apps.filter { app ->
            val matchesFilter = !gamesOnly || app.isGameCategory || app.isPinned
            val matchesSearch = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionHeader(title = strings.allAppsTitle, icon = Icons.Filled.SportsEsports)
                Surface(
                    onClick = onOpenAddGameSheet,
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.testTag("games_tab_add_game_btn"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addGameBtn,
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = strings.addGameBtn,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchAppsHint, color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan)
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = SlateBorder,
                    focusedContainerColor = SlateCard,
                    unfocusedContainerColor = SlateCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("games_search_input"),
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !gamesOnly,
                    onClick = { onGamesOnlyChange(false) },
                    label = { Text(strings.allAppsFilter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                        selectedLabelColor = ElectricCyan,
                    ),
                )
                FilterChip(
                    selected = gamesOnly,
                    onClick = { onGamesOnlyChange(true) },
                    label = { Text(strings.gamesOnlyFilter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlasmaLime.copy(alpha = 0.2f),
                        selectedLabelColor = PlasmaLime,
                    ),
                )
            }
        }

        items(filtered, key = { it.packageName }) { app ->
            InstalledAppRow(
                app = app,
                strings = strings,
                onTogglePin = { onTogglePin(app.packageName) },
                onLaunch = { onLaunchGame(app.packageName) },
            )
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledGameApp,
    strings: AppStrings,
    onTogglePin: () -> Unit,
    onLaunch: () -> Unit,
) {
    val iconBitmap: ImageBitmap? = remember(app.packageName) {
        app.icon?.toBitmapSafe()?.asImageBitmap()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(
            1.dp,
            if (app.isPinned) ElectricCyan.copy(alpha = 0.55f) else SlateBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateElevated),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = app.label,
                        tint = ElectricCyan,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (app.isPinned) strings.pinnedBadge else app.packageName,
                    color = if (app.isPinned) PlasmaLime else TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                onClick = onTogglePin,
                shape = RoundedCornerShape(10.dp),
                color = if (app.isPinned) {
                    ElectricCyan.copy(alpha = 0.18f)
                } else {
                    SlateElevated
                },
                border = BorderStroke(
                    1.dp,
                    if (app.isPinned) ElectricCyan else SlateBorder,
                ),
                modifier = Modifier.testTag("games_pin_${app.packageName}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = if (app.isPinned) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = if (app.isPinned) strings.unpinAction else strings.pinAction,
                        tint = if (app.isPinned) ElectricCyan else TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (app.isPinned) strings.addedBadge else strings.addGameBtn,
                        color = if (app.isPinned) ElectricCyan else TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                    )
                }
            }

            Surface(
                onClick = onLaunch,
                shape = RoundedCornerShape(10.dp),
                color = PlasmaLime,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = strings.launchGameBtn,
                        tint = VoidObsidian,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = strings.launchGameBtn,
                        color = VoidObsidian,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}
