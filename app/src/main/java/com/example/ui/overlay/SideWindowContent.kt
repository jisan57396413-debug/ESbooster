package com.example.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.BoostResult
import com.example.model.BoosterPreferences
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.InstalledGameApp
import com.example.model.SoundboardSfx
import com.example.model.SystemTelemetry
import com.example.model.VoicePreset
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

fun crosshairColorForIndex(index: Int): Color = when (index) {
    0 -> ElectricCyan
    1 -> PlasmaLime
    2 -> CyberCoral
    3 -> AmberVolt
    else -> Color.White
}

@Composable
fun SideWindowEdgeTab(
    onRightEdge: Boolean,
    isBoosting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glowColor = if (isBoosting) PlasmaLime else ElectricCyan
    val shape = if (onRightEdge) {
        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = CarbonSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, glowColor.copy(alpha = 0.85f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .testTag("side_window_edge_tab")
            .width(34.dp)
            .height(84.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glowColor.copy(alpha = 0.22f),
                            CarbonSurface.copy(alpha = 0.96f),
                            glowColor.copy(alpha = 0.16f),
                        ),
                    ),
                ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(glowColor),
                )
                Icon(
                    imageVector = if (onRightEdge) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                    contentDescription = "Open side window",
                    tint = glowColor,
                    modifier = Modifier.size(20.dp),
                )
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = PlasmaLime,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun FloatingHudPill(
    telemetry: SystemTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = VoidObsidian.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("floating_hud_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = "${telemetry.currentFps} FPS",
                color = PlasmaLime,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(TextMuted),
            )
            Text(
                text = "${telemetry.batteryTempC.roundToInt()}°C",
                color = if (telemetry.batteryTempC > 41f) CyberCoral else ElectricCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
            )
            if (telemetry.pingMs > 0) {
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(TextMuted),
                )
                Text(
                    text = "${telemetry.pingMs}ms",
                    color = if (telemetry.pingMs < 75) PlasmaLime else AmberVolt,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
fun CrosshairCanvasOverlay(
    config: CrosshairConfig,
    modifier: Modifier = Modifier,
) {
    val color = crosshairColorForIndex(config.colorIndex).copy(alpha = config.opacity.coerceIn(0.2f, 1f))
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(config.sizeDp.dp + 12.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = (config.sizeDp.dp.toPx() / 2f).coerceAtLeast(6f)
            val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)

            when (config.style) {
                CrosshairStyle.DOT -> {
                    drawCircle(color = color, radius = (r * 0.24f).coerceAtLeast(3f), center = Offset(cx, cy))
                }
                CrosshairStyle.CROSS -> {
                    val gap = r * 0.28f
                    drawLine(color, Offset(cx - r, cy), Offset(cx - gap, cy), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color, Offset(cx + gap, cy), Offset(cx + r, cy), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color, Offset(cx, cy - r), Offset(cx, cy - gap), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + r), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(cx, cy))
                }
                CrosshairStyle.CHEVRON -> {
                    val path = Path().apply {
                        moveTo(cx - r * 0.65f, cy + r * 0.45f)
                        lineTo(cx, cy - r * 0.45f)
                        lineTo(cx + r * 0.65f, cy + r * 0.45f)
                    }
                    drawPath(path = path, color = color, style = stroke)
                    drawCircle(color = color, radius = 2.dp.toPx(), center = Offset(cx, cy - r * 0.45f))
                }
                CrosshairStyle.CIRCLE_DOT -> {
                    drawCircle(color = color, radius = r * 0.72f, center = Offset(cx, cy), style = stroke)
                    drawCircle(color = color, radius = 2.6.dp.toPx(), center = Offset(cx, cy))
                    drawLine(color, Offset(cx - r, cy), Offset(cx - r * 0.72f, cy), strokeWidth = 2.dp.toPx())
                    drawLine(color, Offset(cx + r * 0.72f, cy), Offset(cx + r, cy), strokeWidth = 2.dp.toPx())
                }
            }
        }
    }
}

@Composable
fun SideWindowPanelContent(
    strings: AppStrings,
    preferences: BoosterPreferences,
    telemetry: SystemTelemetry,
    pinnedGames: List<InstalledGameApp>,
    isBoosting: Boolean,
    lastBoostResult: BoostResult?,
    isLiveVoiceActive: Boolean,
    isRecordingCheck: Boolean,
    isPlayingCheck: Boolean,
    hasMicPermission: Boolean,
    dndActive: Boolean,
    matchTimerSeconds: Long,
    matchTimerRunning: Boolean,
    onBoostClick: () -> Unit,
    onCycleMode: () -> Unit,
    onLaunchGame: (String) -> Unit,
    onOpenAddGame: () -> Unit,
    onToggleLiveVoice: () -> Unit,
    onStartHoldCheck: () -> Unit,
    onReleaseHoldCheck: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onPlaySfx: (SoundboardSfx) -> Unit,
    onToggleCrosshair: () -> Unit,
    onToggleHudPill: () -> Unit,
    onToggleDnd: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onMinimize: () -> Unit,
    onCloseOverlay: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val modeName = strings.modeNames[preferences.performanceMode]?.first ?: preferences.performanceMode.id
    val shape = RoundedCornerShape(24.dp)

    Surface(
        shape = shape,
        color = CarbonSurface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(listOf(ElectricCyan, PlasmaLime.copy(alpha = 0.7f))),
        ),
        shadowElevation = 18.dp,
        modifier = modifier
            .width(308.dp)
            .heightIn(max = 520.dp)
            .testTag("side_window_panel"),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElectricCyan.copy(alpha = 0.16f))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = strings.sideWindowTitle,
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = modeName,
                            fontSize = 11.sp,
                            color = PlasmaLime,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (onCloseOverlay != null) {
                        IconButton(
                            onClick = onCloseOverlay,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("side_window_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.closeOverlay,
                                tint = CyberCoral,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .testTag("side_window_minimize_btn"),
                    ) {
                        Icon(
                            imageVector = if (preferences.sideWindowOnRight) {
                                Icons.Filled.ChevronRight
                            } else {
                                Icons.Filled.ChevronLeft
                            },
                            contentDescription = strings.minimizeSide,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Live Telemetry Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiniMetricChip(
                    label = strings.fpsLabel,
                    value = "${telemetry.currentFps}",
                    accent = PlasmaLime,
                    modifier = Modifier.weight(1f),
                )
                MiniMetricChip(
                    label = strings.ramLabel,
                    value = "${(telemetry.ramUsagePercent * 100).roundToInt()}%",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                MiniMetricChip(
                    label = strings.tempLabel,
                    value = "${telemetry.batteryTempC.roundToInt()}°C",
                    accent = if (telemetry.batteryTempC > 41f) CyberCoral else AmberVolt,
                    modifier = Modifier.weight(1f),
                )
                MiniMetricChip(
                    label = strings.pingLabel,
                    value = if (telemetry.pingMs > 0) "${telemetry.pingMs}ms" else "--",
                    accent = if (telemetry.pingMs in 1..75) PlasmaLime else AmberVolt,
                    modifier = Modifier.weight(1f),
                )
            }

            // Boost CTA
            Button(
                onClick = onBoostClick,
                enabled = !isBoosting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = VoidObsidian,
                    disabledContainerColor = PlasmaLime.copy(alpha = 0.25f),
                    disabledContentColor = PlasmaLime,
                ),
                contentPadding = PaddingValues(vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("side_window_boost_btn"),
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

            if (lastBoostResult != null && !isBoosting) {
                Text(
                    text = strings.boostDoneFormat.format(
                        lastBoostResult.freedMb,
                        lastBoostResult.processesTrimmed,
                    ),
                    color = PlasmaLime,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                )
            }

            // 4 Quick Tactical Toggles
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SideToggleTile(
                    icon = Icons.Filled.Speed,
                    label = modeName,
                    active = true,
                    accent = ElectricCyan,
                    onClick = onCycleMode,
                    modifier = Modifier.weight(1f),
                )
                SideToggleTile(
                    icon = Icons.Filled.CenterFocusStrong,
                    label = strings.crosshairStyles[preferences.crosshair.style] ?: "Aim",
                    active = preferences.crosshair.enabled,
                    accent = PlasmaLime,
                    onClick = onToggleCrosshair,
                    modifier = Modifier.weight(1f),
                )
                SideToggleTile(
                    icon = Icons.Filled.DoNotDisturbOn,
                    label = "DND",
                    active = dndActive,
                    accent = CyberCoral,
                    onClick = onToggleDnd,
                    modifier = Modifier.weight(1f),
                )
                SideToggleTile(
                    icon = Icons.Filled.Memory,
                    label = "HUD",
                    active = preferences.hudPillEnabled,
                    accent = AmberVolt,
                    onClick = onToggleHudPill,
                    modifier = Modifier.weight(1f),
                )
            }

            // Quick Game Launch & Add Game Strip inside Side Window
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                Surface(
                    onClick = onOpenAddGame,
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.testTag("side_window_add_game_btn"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                pinnedGames.forEach { game ->
                    Surface(
                        onClick = { onLaunchGame(game.packageName) },
                        shape = RoundedCornerShape(10.dp),
                        color = PlasmaLime.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, PlasmaLime.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("side_window_launch_${game.packageName}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = strings.launchGameBtn,
                                tint = PlasmaLime,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = game.label,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Voice Changer Section inside Side Window
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(
                    1.dp,
                    if (isLiveVoiceActive) PlasmaLime.copy(alpha = 0.7f) else SlateBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (isLiveVoiceActive) PlasmaLime else ElectricCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.navVoice,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = TextPrimary,
                            )
                        }
                        Surface(
                            onClick = onToggleLiveVoice,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isLiveVoiceActive) PlasmaLime else SlateElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isLiveVoiceActive) PlasmaLime else ElectricCyan.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("side_window_voice_toggle"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isLiveVoiceActive) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    contentDescription = strings.liveVoiceMonitor,
                                    tint = if (isLiveVoiceActive) VoidObsidian else ElectricCyan,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (!hasMicPermission) {
                                        strings.grantMicAction
                                    } else if (isLiveVoiceActive) {
                                        "ON"
                                    } else {
                                        "LIVE"
                                    },
                                    color = if (isLiveVoiceActive) VoidObsidian else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        VoicePreset.entries.forEach { preset ->
                            val selected = preferences.voice.preset == preset
                            val accent = Color(preset.accentHex)
                            val title = strings.voiceNames[preset]?.first ?: preset.id
                            Surface(
                                onClick = { onSelectVoicePreset(preset) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.24f) else SlateElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) accent else SlateBorder,
                                ),
                            ) {
                                Text(
                                    text = title,
                                    color = if (selected) accent else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Soundboard quick SFX strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        SoundboardSfx.entries.forEach { sfx ->
                            Surface(
                                onClick = { onPlaySfx(sfx) },
                                shape = RoundedCornerShape(8.dp),
                                color = VoidObsidian.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = strings.sfxNames[sfx] ?: sfx.id,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Hold-to-Check Voice Preview Button inside Side Window
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isRecordingCheck -> CyberCoral
                            isPlayingCheck -> PlasmaLime
                            else -> ElectricCyan.copy(alpha = 0.22f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isRecordingCheck -> CyberCoral
                                isPlayingCheck -> PlasmaLime
                                else -> ElectricCyan
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("side_window_hold_check_btn")
                            .pointerInput(hasMicPermission) {
                                detectTapGestures(
                                    onPress = {
                                        if (!hasMicPermission) {
                                            onToggleLiveVoice()
                                        } else {
                                            onStartHoldCheck()
                                            try {
                                                awaitRelease()
                                            } finally {
                                                onReleaseHoldCheck()
                                            }
                                        }
                                    },
                                )
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlayingCheck) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.Filled.Mic
                                },
                                contentDescription = strings.holdToTestVoice,
                                tint = when {
                                    isRecordingCheck -> TextPrimary
                                    isPlayingCheck -> VoidObsidian
                                    else -> ElectricCyan
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !hasMicPermission -> strings.grantMicAction
                                    isRecordingCheck -> strings.listeningSpeakNow
                                    isPlayingCheck -> strings.playingPreviewNow
                                    else -> strings.holdToTestVoice
                                },
                                color = when {
                                    isRecordingCheck -> TextPrimary
                                    isPlayingCheck -> VoidObsidian
                                    else -> ElectricCyan
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Match Timer + Brightness Control
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = AmberVolt,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.matchTimerTitle,
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val mins = matchTimerSeconds / 60
                            val secs = matchTimerSeconds % 60
                            Text(
                                text = "%02d:%02d".format(mins, secs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = TextPrimary,
                            )
                            IconButton(
                                onClick = onToggleTimer,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = if (matchTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (matchTimerRunning) strings.pauseTimer else strings.startTimer,
                                    tint = PlasmaLime,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = onResetTimer,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.resetTimer,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrightnessHigh,
                            contentDescription = strings.brightnessLabel,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        val sliderVal = if (preferences.screenBrightnessOverride < 0f) {
                            0.75f
                        } else {
                            preferences.screenBrightnessOverride
                        }
                        Slider(
                            value = sliderVal,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = SlateElevated,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                        )
                        Text(
                            text = if (preferences.screenBrightnessOverride < 0f) {
                                strings.systemAuto
                            } else {
                                "${(sliderVal * 100).roundToInt()}%"
                            },
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SideToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        if (active) accent.copy(alpha = 0.2f) else SlateCard,
        label = "toggleBg",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) accent else SlateBorder),
        modifier = modifier.height(54.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
