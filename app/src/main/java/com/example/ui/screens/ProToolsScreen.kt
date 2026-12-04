package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.SystemTelemetry
import com.example.ui.overlay.CrosshairCanvasOverlay
import com.example.ui.overlay.crosshairColorForIndex
import com.example.ui.theme.AmberVolt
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class ReflexPhase {
    IDLE,
    WAITING,
    READY,
    TOO_EARLY,
    RESULT,
}

@Composable
fun ProToolsScreen(
    strings: AppStrings,
    crosshair: CrosshairConfig,
    telemetry: SystemTelemetry,
    bestReactionMs: Long?,
    onUpdateCrosshair: (CrosshairConfig) -> Unit,
    onRecordReaction: (Long) -> Unit,
    onRefreshPing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            SectionHeader(title = strings.toolsTitle, icon = Icons.Filled.Tune)
        }

        // Crosshair Customizer Studio
        item {
            CrosshairCustomizerCard(
                strings = strings,
                crosshair = crosshair,
                onUpdateCrosshair = onUpdateCrosshair,
            )
        }

        // Reflex Reaction Trainer
        item {
            ReflexTrainerCard(
                strings = strings,
                bestReactionMs = bestReactionMs,
                onRecordReaction = onRecordReaction,
            )
        }

        // Aim Sensitivity & DPI Converter
        item {
            SensitivityConverterCard(strings = strings)
        }

        // Live Ping & Network Diagnostic
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NetworkCheck,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = strings.pingDiagnosticTitle,
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = "${telemetry.networkLabel} • ${
                                if (telemetry.pingMs > 0) "${telemetry.pingMs} ms" else "--"
                            } • ${telemetry.downBandwidthMbps} Mbps",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = if (telemetry.pingMs in 1..75) PlasmaLime else AmberVolt,
                        )
                    }
                    Button(
                        onClick = onRefreshPing,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = VoidObsidian,
                        ),
                        modifier = Modifier.testTag("run_ping_test_btn"),
                    ) {
                        Text(strings.runPingTest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CrosshairCustomizerCard(
    strings: AppStrings,
    crosshair: CrosshairConfig,
    onUpdateCrosshair: (CrosshairConfig) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = null,
                        tint = PlasmaLime,
                    )
                    Text(
                        text = strings.crosshairStudioTitle,
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary,
                    )
                }
                Switch(
                    checked = crosshair.enabled,
                    onCheckedChange = { onUpdateCrosshair(crosshair.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VoidObsidian,
                        checkedTrackColor = PlasmaLime,
                    ),
                )
            }

            // Preview Arena Box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VoidObsidian)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp)),
            ) {
                CrosshairCanvasOverlay(config = crosshair)
            }

            // Style Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CrosshairStyle.entries.forEach { style ->
                    val selected = crosshair.style == style
                    Surface(
                        onClick = { onUpdateCrosshair(crosshair.copy(style = style)) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricCyan.copy(alpha = 0.2f) else SlateElevated,
                        border = BorderStroke(1.dp, if (selected) ElectricCyan else SlateBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = strings.crosshairStyles[style] ?: style.id,
                                color = if (selected) ElectricCyan else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Color Dots
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = strings.crosshairColor, color = TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (idx in 0..4) {
                        val c = crosshairColorForIndex(idx)
                        val selected = crosshair.colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else SlateBorder,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdateCrosshair(crosshair.copy(colorIndex = idx)) },
                        )
                    }
                }
            }

            // Size & Opacity
            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.crosshairSize, color = TextSecondary, fontSize = 12.sp)
                    Text(
                        "${crosshair.sizeDp.roundToInt()} dp",
                        color = ElectricCyan,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                    )
                }
                Slider(
                    value = crosshair.sizeDp,
                    onValueChange = { onUpdateCrosshair(crosshair.copy(sizeDp = it)) },
                    valueRange = 14f..48f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.height(28.dp),
                )
            }

            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.crosshairOpacity, color = TextSecondary, fontSize = 12.sp)
                    Text(
                        "${(crosshair.opacity * 100).roundToInt()}%",
                        color = PlasmaLime,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                    )
                }
                Slider(
                    value = crosshair.opacity,
                    onValueChange = { onUpdateCrosshair(crosshair.copy(opacity = it)) },
                    valueRange = 0.25f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = PlasmaLime, activeTrackColor = PlasmaLime),
                    modifier = Modifier.height(28.dp),
                )
            }
        }
    }
}

@Composable
private fun ReflexTrainerCard(
    strings: AppStrings,
    bestReactionMs: Long?,
    onRecordReaction: (Long) -> Unit,
) {
    var phase by remember { mutableStateOf(ReflexPhase.IDLE) }
    var greenShownNano by remember { mutableLongStateOf(0L) }
    var lastResultMs by remember { mutableLongStateOf(0L) }
    var roundNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(phase, roundNonce) {
        if (phase == ReflexPhase.WAITING) {
            delay(Random.nextLong(1400L, 3600L))
            greenShownNano = System.nanoTime()
            phase = ReflexPhase.READY
        }
    }

    val boxColor = when (phase) {
        ReflexPhase.IDLE, ReflexPhase.RESULT -> SlateElevated
        ReflexPhase.WAITING -> CyberCoral.copy(alpha = 0.28f)
        ReflexPhase.READY -> PlasmaLime.copy(alpha = 0.30f)
        ReflexPhase.TOO_EARLY -> AmberVolt.copy(alpha = 0.28f)
    }

    val borderColor = when (phase) {
        ReflexPhase.READY -> PlasmaLime
        ReflexPhase.WAITING -> CyberCoral
        ReflexPhase.TOO_EARLY -> AmberVolt
        else -> ElectricCyan.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                    Icon(Icons.Filled.TouchApp, contentDescription = null, tint = AmberVolt)
                    Column {
                        Text(
                            text = strings.reactionTrainerTitle,
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary,
                        )
                        Text(text = strings.reactionSubtitle, color = TextMuted, fontSize = 11.sp)
                    }
                }
                if (bestReactionMs != null) {
                    Text(
                        text = strings.reactionBestFormat.format(bestReactionMs),
                        color = PlasmaLime,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                }
            }

            Surface(
                onClick = {
                    when (phase) {
                        ReflexPhase.IDLE, ReflexPhase.RESULT, ReflexPhase.TOO_EARLY -> {
                            roundNonce++
                            phase = ReflexPhase.WAITING
                        }
                        ReflexPhase.WAITING -> {
                            phase = ReflexPhase.TOO_EARLY
                        }
                        ReflexPhase.READY -> {
                            val elapsedMs = ((System.nanoTime() - greenShownNano) / 1_000_000L)
                                .coerceAtLeast(1L)
                            lastResultMs = elapsedMs
                            onRecordReaction(elapsedMs)
                            phase = ReflexPhase.RESULT
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = boxColor,
                border = BorderStroke(1.5.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("reflex_tap_zone"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = when (phase) {
                            ReflexPhase.IDLE -> strings.reactionTapStart
                            ReflexPhase.WAITING -> strings.reactionWaitGreen
                            ReflexPhase.READY -> strings.reactionTapNow
                            ReflexPhase.TOO_EARLY -> strings.reactionTooEarly
                            ReflexPhase.RESULT -> "$lastResultMs ms • ${strings.reactionTapStart}"
                        },
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (phase == ReflexPhase.READY) PlasmaLime else TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SensitivityConverterCard(strings: AppStrings) {
    var baseSens by remember { mutableFloatStateOf(45f) }
    var currentDpi by remember { mutableFloatStateOf(400f) }
    var targetDpi by remember { mutableFloatStateOf(520f) }

    val matchedSens = remember(baseSens, currentDpi, targetDpi) {
        (baseSens * (currentDpi / targetDpi.coerceAtLeast(100f))).coerceIn(1f, 300f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = ElectricCyan)
                Column {
                    Text(
                        text = strings.sensitivityCalcTitle,
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary,
                    )
                    Text(text = strings.sensitivitySubtitle, color = TextMuted, fontSize = 11.sp)
                }
            }

            SensitivitySlider(
                label = strings.baseSensLabel,
                valueText = "${baseSens.roundToInt()}%",
                value = baseSens,
                range = 5f..200f,
                onValueChange = { baseSens = it },
            )
            SensitivitySlider(
                label = strings.currentDpiLabel,
                valueText = "${currentDpi.roundToInt()}",
                value = currentDpi,
                range = 240f..960f,
                onValueChange = { currentDpi = it },
            )
            SensitivitySlider(
                label = strings.targetDpiLabel,
                valueText = "${targetDpi.roundToInt()}",
                value = targetDpi,
                range = 240f..960f,
                onValueChange = { targetDpi = it },
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidObsidian.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, PlasmaLime.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(strings.recommendedSensLabel, color = TextSecondary, fontSize = 13.sp)
                    Text(
                        text = String.format("%.1f%%", matchedSens),
                        color = PlasmaLime,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SensitivitySlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, color = TextSecondary, fontSize = 12.sp)
            Text(
                valueText,
                color = ElectricCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
            modifier = Modifier.height(28.dp),
        )
    }
}
