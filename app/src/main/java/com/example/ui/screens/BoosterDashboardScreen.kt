package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.localization.AppStrings
import com.example.model.BoostResult
import com.example.model.BoosterPreferences
import com.example.model.InstalledGameApp
import com.example.model.PerformanceMode
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlasmaLime
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun BoosterDashboardScreen(
    strings: AppStrings,
    preferences: BoosterPreferences,
    telemetry: SystemTelemetry,
    pinnedGames: List<InstalledGameApp>,
    isBoosting: Boolean,
    lastBoostResult: BoostResult?,
    overlayRunning: Boolean,
    hasOverlayPermission: Boolean,
    dndActive: Boolean,
    hasDndPermission: Boolean,
    onBoostClick: () -> Unit,
    onRefreshPing: () -> Unit,
    onSelectMode: (PerformanceMode) -> Unit,
    onToggleOverlay: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onOpenSidePreview: () -> Unit,
    onLaunchGame: (String) -> Unit,
    onOpenAddGameSheet: () -> Unit,
    onToggleHudPill: (Boolean) -> Unit,
    onToggleCrosshair: (Boolean) -> Unit,
    onToggleDnd: () -> Unit,
    onRequestDndPermission: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onSetSideEdgeRight: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Hero Side-Window Cockpit Banner
        item {
            HeroSideWindowCard(
                strings = strings,
                overlayRunning = overlayRunning,
                hasOverlayPermission = hasOverlayPermission,
                onToggleOverlay = onToggleOverlay,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onOpenSidePreview = onOpenSidePreview,
            )
        }

        // Turbo Core RAM Gauge & One-Tap Boost
        item {
            TurboCoreBoostCard(
                strings = strings,
                telemetry = telemetry,
                isBoosting = isBoosting,
                lastBoostResult = lastBoostResult,
                onBoostClick = onBoostClick,
            )
        }

        // 2x2 Real Telemetry Matrix
        item {
            TelemetryMatrix(
                strings = strings,
                telemetry = telemetry,
                onRefreshPing = onRefreshPing,
            )
        }

        // Performance Profile Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.modeSectionTitle, icon = Icons.Filled.Speed)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PerformanceMode.entries.forEach { mode ->
                        val selected = preferences.performanceMode == mode
                        val (title, subtitle) = strings.modeNames[mode] ?: (mode.id to "")
                        val accent = when (mode) {
                            PerformanceMode.ECO -> PlasmaLime
                            PerformanceMode.BALANCED -> ElectricCyan
                            PerformanceMode.TURBO -> AmberVolt
                            PerformanceMode.ULTRA -> CyberCoral
                        }
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else SlateCard,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else SlateBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .testTag("mode_${mode.id}"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else TextMuted),
                                )
                                Column {
                                    Text(
                                        text = title,
                                        color = if (selected) accent else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        color = TextMuted,
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Game Dock with Add Game & Launch Game buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SectionHeader(title = strings.gameDockTitle, icon = Icons.Filled.RocketLaunch)
                    Surface(
                        onClick = onOpenAddGameSheet,
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier.testTag("add_game_dock_btn"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.addGameBtn,
                                tint = ElectricCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = strings.addGameBtn,
                                color = ElectricCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Direct Launch Game CTA Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            val first = pinnedGames.firstOrNull()
                            if (first != null) {
                                onLaunchGame(first.packageName)
                            } else {
                                onOpenAddGameSheet()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlasmaLime,
                            contentColor = VoidObsidian,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("launch_game_primary_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = pinnedGames.firstOrNull()?.let {
                                "${strings.launchGamePrimaryBtn}: ${it.label}"
                            } ?: strings.launchGamePrimaryBtn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenAddGameSheet,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("add_game_primary_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.addGameBtn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (pinnedGames.isEmpty()) {
                    Surface(
                        onClick = onOpenAddGameSheet,
                        shape = RoundedCornerShape(18.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElectricCyan.copy(alpha = 0.12f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RocketLaunch,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                )
                            }
                            Text(
                                text = strings.noPinnedGamesHint,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(pinnedGames, key = { it.packageName }) { app ->
                            PinnedGameCard(
                                app = app,
                                launchLabel = strings.launchGameBtn,
                                onLaunch = { onLaunchGame(app.packageName) },
                            )
                        }
                        item(key = "add_more_card") {
                            Surface(
                                onClick = onOpenAddGameSheet,
                                shape = RoundedCornerShape(18.dp),
                                color = SlateElevated.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(126.dp)
                                    .testTag("dock_add_game_card"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(ElectricCyan.copy(alpha = 0.16f)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = strings.addGameBtn,
                                            tint = ElectricCyan,
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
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
                }
            }
        }

        // Quick Gaming Toggles & Side Window Edge
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickTogglesTitle, icon = Icons.Filled.Layers)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        ToggleRow(
                            icon = Icons.Filled.Speed,
                            title = strings.hudPillTitle,
                            checked = preferences.hudPillEnabled,
                            accent = PlasmaLime,
                            onCheckedChange = onToggleHudPill,
                        )
                        ToggleRow(
                            icon = Icons.Filled.CenterFocusStrong,
                            title = strings.crosshairTitle,
                            checked = preferences.crosshair.enabled,
                            accent = ElectricCyan,
                            onCheckedChange = onToggleCrosshair,
                        )
                        ToggleRow(
                            icon = Icons.Filled.DoNotDisturbOn,
                            title = strings.dndShieldTitle,
                            checked = dndActive,
                            accent = CyberCoral,
                            actionLabel = if (!hasDndPermission) strings.grantDndAction else null,
                            onActionClick = onRequestDndPermission,
                            onCheckedChange = {
                                if (hasDndPermission) onToggleDnd() else onRequestDndPermission()
                            },
                        )
                        ToggleRow(
                            icon = Icons.Filled.ScreenLockPortrait,
                            title = strings.keepScreenOnTitle,
                            checked = preferences.keepScreenOn,
                            accent = AmberVolt,
                            onCheckedChange = onToggleKeepScreenOn,
                        )

                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.sidePositionLabel,
                                color = TextSecondary,
                                fontSize = 13.sp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EdgeChip(
                                    label = strings.sideLeft,
                                    selected = !preferences.sideWindowOnRight,
                                    onClick = { onSetSideEdgeRight(false) },
                                )
                                EdgeChip(
                                    label = strings.sideRight,
                                    selected = preferences.sideWindowOnRight,
                                    onClick = { onSetSideEdgeRight(true) },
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
private fun HeroSideWindowCard(
    strings: AppStrings,
    overlayRunning: Boolean,
    hasOverlayPermission: Boolean,
    onToggleOverlay: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onOpenSidePreview: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SlateCard,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    ElectricCyan.copy(alpha = 0.7f),
                    PlasmaLime.copy(alpha = 0.4f),
                ),
            ),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_booster_hero_1796308401070),
                contentDescription = stringResource(R.string.cd_booster_hero),
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                VoidObsidian.copy(alpha = 0.55f),
                                CarbonSurface.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ViewSidebar,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.sideWindowTitle,
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimary,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (overlayRunning) {
                            PlasmaLime.copy(alpha = 0.2f)
                        } else {
                            SlateElevated.copy(alpha = 0.85f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (overlayRunning) PlasmaLime else SlateBorder,
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (overlayRunning) PlasmaLime else TextMuted),
                            )
                            Text(
                                text = if (overlayRunning) strings.sideWindowActive else strings.sideWindowInactive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (overlayRunning) PlasmaLime else TextSecondary,
                            )
                        }
                    }
                }

                Text(
                    text = if (!hasOverlayPermission) {
                        strings.overlayPermissionNeeded
                    } else {
                        strings.sideWindowSubtitle
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            if (hasOverlayPermission) onToggleOverlay() else onRequestOverlayPermission()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (overlayRunning) CyberCoral else ElectricCyan,
                            contentColor = if (overlayRunning) TextPrimary else VoidObsidian,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("toggle_floating_side_window_btn"),
                    ) {
                        Text(
                            text = when {
                                !hasOverlayPermission -> strings.grantOverlayAction
                                overlayRunning -> strings.closeOverlay
                                else -> strings.enableOverlayBtn
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSidePreview,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PlasmaLime.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PlasmaLime),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_side_window_btn"),
                    ) {
                        Text(
                            text = strings.openSideWindowPreview,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TurboCoreBoostCard(
    strings: AppStrings,
    telemetry: SystemTelemetry,
    isBoosting: Boolean,
    lastBoostResult: BoostResult?,
    onBoostClick: () -> Unit,
) {
    val animatedRam by animateFloatAsState(
        targetValue = telemetry.ramUsagePercent.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "ramGauge",
    )
    val pulseTransition = rememberInfiniteTransition(label = "boostPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseAngle",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(106.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = SlateElevated,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (isBoosting) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(ElectricCyan, PlasmaLime, ElectricCyan)),
                            startAngle = pulse,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    } else {
                        val gaugeColor = when {
                            animatedRam > 0.85f -> CyberCoral
                            animatedRam > 0.68f -> AmberVolt
                            else -> PlasmaLime
                        }
                        drawArc(
                            color = gaugeColor,
                            startAngle = -90f,
                            sweepAngle = animatedRam * 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(animatedRam * 100).roundToInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = strings.ramLabel,
                        fontSize = 10.sp,
                        color = TextMuted,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "${telemetry.usedRamMb} / ${telemetry.totalRamMb} MB",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = ElectricCyan,
                )

                Button(
                    onClick = onBoostClick,
                    enabled = !isBoosting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlasmaLime,
                        contentColor = VoidObsidian,
                        disabledContainerColor = ElectricCyan.copy(alpha = 0.25f),
                        disabledContentColor = ElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_boost_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBoosting) strings.boosting else strings.boostNow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                AnimatedVisibility(visible = lastBoostResult != null && !isBoosting) {
                    lastBoostResult?.let { res ->
                        Text(
                            text = strings.boostDoneFormat.format(res.freedMb, res.processesTrimmed),
                            color = PlasmaLime,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMatrix(
    strings: AppStrings,
    telemetry: SystemTelemetry,
    onRefreshPing: () -> Unit,
) {
    val thermalColor = when (telemetry.thermalStatusLevel) {
        0 -> PlasmaLime
        1 -> AmberVolt
        else -> CyberCoral
    }
    val thermalTag = when (telemetry.thermalStatusLevel) {
        0 -> strings.thermalCool
        1 -> strings.thermalWarm
        else -> strings.thermalHot
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TelemetryStatCard(
                icon = Icons.Filled.Speed,
                label = strings.fpsLabel,
                value = "${telemetry.currentFps} FPS",
                sub = "${telemetry.displayRefreshHz} Hz Display",
                accent = PlasmaLime,
                modifier = Modifier.weight(1f),
            )
            TelemetryStatCard(
                icon = Icons.Filled.Thermostat,
                label = strings.tempLabel,
                value = "${telemetry.batteryTempC}°C",
                sub = "$thermalTag • ${telemetry.batteryPercent}%",
                accent = thermalColor,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TelemetryStatCard(
                icon = Icons.Filled.NetworkCheck,
                label = strings.pingLabel,
                value = if (telemetry.pingMs > 0) "${telemetry.pingMs} ms" else "-- ms",
                sub = "${telemetry.networkLabel} (${telemetry.downBandwidthMbps} Mbps)",
                accent = if (telemetry.pingMs in 1..75) ElectricCyan else AmberVolt,
                onClick = onRefreshPing,
                modifier = Modifier.weight(1f),
            )
            TelemetryStatCard(
                icon = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.Memory,
                label = strings.batteryLabel,
                value = "${telemetry.freeRamMb} MB",
                sub = "Free RAM • ${telemetry.batteryPercent}% Bat",
                accent = ElectricCyan,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = sub,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PinnedGameCard(
    app: InstalledGameApp,
    launchLabel: String,
    onLaunch: () -> Unit,
) {
    val iconBitmap: ImageBitmap? = remember(app.packageName) {
        app.icon?.toBitmapSafe()?.asImageBitmap()
    }
    Surface(
        onClick = onLaunch,
        shape = RoundedCornerShape(18.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
        modifier = Modifier.width(126.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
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
            Text(
                text = app.label,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PlasmaLime.copy(alpha = 0.18f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = PlasmaLime,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = launchLabel,
                        color = PlasmaLime,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    accent: Color,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) accent else TextMuted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        if (actionLabel != null && onActionClick != null) {
            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp),
            ) {
                Text(text = actionLabel, color = accent, fontSize = 11.sp)
            }
        } else {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VoidObsidian,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SlateElevated,
                ),
            )
        }
    }
}

@Composable
private fun EdgeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricCyan.copy(alpha = 0.2f) else SlateElevated,
        border = BorderStroke(1.dp, if (selected) ElectricCyan else SlateBorder),
    ) {
        Text(
            text = label,
            color = if (selected) ElectricCyan else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            fontFamily = RajdhaniFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = TextPrimary,
        )
    }
}

fun Drawable.toBitmapSafe(sizePx: Int = 96): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp
}
