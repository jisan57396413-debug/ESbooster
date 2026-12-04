package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppStrings
import com.example.model.SoundboardSfx
import com.example.model.VoicePreset
import com.example.model.VoiceSettings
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
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceStudioScreen(
    strings: AppStrings,
    voiceSettings: VoiceSettings,
    hasMicPermission: Boolean,
    isRecording: Boolean,
    isPlayingBack: Boolean,
    isLiveMonitorActive: Boolean,
    hasRecordedClip: Boolean,
    recordedDurationSec: Float,
    spectrumBars: List<Float>,
    onRequestMicPermission: () -> Unit,
    onSelectPreset: (VoicePreset) -> Unit,
    onUpdateSettings: (VoiceSettings) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onStartHoldTest: () -> Unit,
    onReleaseHoldTest: () -> Unit,
    onTogglePlayback: () -> Unit,
    onToggleLiveMonitor: () -> Unit,
    onPlaySfx: (SoundboardSfx) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeAccent = Color(voiceSettings.preset.accentHex)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
        // Header + Live Audio Spectrum Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.55f)),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.voiceStudioTitle,
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = TextPrimary,
                            )
                            Text(
                                text = strings.voiceStudioSubtitle,
                                color = TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(activeAccent.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = activeAccent,
                            )
                        }
                    }

                    // 20-bar Live Spectrum Visualizer
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VoidObsidian.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        spectrumBars.forEach { level ->
                            val animLevel by animateFloatAsState(
                                targetValue = level.coerceIn(0.08f, 1f),
                                animationSpec = tween(75),
                                label = "bar",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(animLevel)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(activeAccent, ElectricCyan.copy(alpha = 0.45f)),
                                        ),
                                    ),
                            )
                        }
                    }

                    if (!hasMicPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CyberCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CyberCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = strings.micPermissionNeeded,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = onRequestMicPermission,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberCoral,
                                        contentColor = TextPrimary,
                                    ),
                                    modifier = Modifier.testTag("grant_mic_btn"),
                                ) {
                                    Text(strings.grantMicAction, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Record + Play Transformed + Live Monitor Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { if (isRecording) onStopRecord() else onStartRecord() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) CyberCoral else ElectricCyan,
                                    contentColor = if (isRecording) TextPrimary else VoidObsidian,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_record_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isRecording) {
                                        "${strings.stopRecording} (${String.format("%.1fs", recordedDurationSec)})"
                                    } else {
                                        strings.recordVoiceTest
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            OutlinedButton(
                                onClick = onTogglePlayback,
                                enabled = hasRecordedClip && !isRecording,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasRecordedClip) PlasmaLime else SlateBorder,
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = PlasmaLime,
                                    disabledContentColor = TextMuted,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_play_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isPlayingBack) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isPlayingBack) strings.stopPlayback else strings.playTransformed,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Live Monitor Card
                        Surface(
                            onClick = onToggleLiveMonitor,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isLiveMonitorActive) {
                                PlasmaLime.copy(alpha = 0.16f)
                            } else {
                                SlateElevated
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isLiveMonitorActive) PlasmaLime else SlateBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_voice_monitor_card"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = if (isLiveMonitorActive) Icons.Filled.Headphones else Icons.Filled.MicOff,
                                        contentDescription = null,
                                        tint = if (isLiveMonitorActive) PlasmaLime else ElectricCyan,
                                    )
                                    Column {
                                        Text(
                                            text = strings.liveVoiceMonitor,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                        )
                                        Text(
                                            text = strings.liveVoiceWarning,
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                                Switch(
                                    checked = isLiveMonitorActive,
                                    onCheckedChange = { onToggleLiveMonitor() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = VoidObsidian,
                                        checkedTrackColor = PlasmaLime,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8 Voice Presets Grid
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2,
                modifier = Modifier.fillMaxWidth(),
            ) {
                VoicePreset.entries.forEach { preset ->
                    val selected = voiceSettings.preset == preset
                    val accent = Color(preset.accentHex)
                    val (title, desc) = strings.voiceNames[preset] ?: (preset.id to "")
                    Surface(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) accent.copy(alpha = 0.18f) else SlateCard,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else SlateBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.48f)
                            .testTag("voice_preset_${preset.id}"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = title,
                                    color = if (selected) accent else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else TextMuted.copy(alpha = 0.4f)),
                                )
                            }
                            Text(
                                text = desc,
                                color = TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Fine-tune DSP Sliders
        item {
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
                    SectionHeader(title = "DSP Mixer", icon = Icons.Filled.Tune)

                    DspSliderRow(
                        label = strings.pitchLabel,
                        valueText = "${String.format("%.2f", voiceSettings.pitchShift)}x",
                        value = voiceSettings.pitchShift,
                        range = 0.55f..1.85f,
                        accent = ElectricCyan,
                        onValueChange = { onUpdateSettings(voiceSettings.copy(pitchShift = it)) },
                    )
                    DspSliderRow(
                        label = strings.echoLabel,
                        valueText = "${(voiceSettings.echoMix * 100).roundToInt()}%",
                        value = voiceSettings.echoMix,
                        range = 0f..0.85f,
                        accent = PlasmaLime,
                        onValueChange = { onUpdateSettings(voiceSettings.copy(echoMix = it)) },
                    )
                    DspSliderRow(
                        label = strings.modLabel,
                        valueText = "${(voiceSettings.modIntensity * 100).roundToInt()}%",
                        value = voiceSettings.modIntensity,
                        range = 0f..1f,
                        accent = AmberVolt,
                        onValueChange = { onUpdateSettings(voiceSettings.copy(modIntensity = it)) },
                    )
                    DspSliderRow(
                        label = strings.gainLabel,
                        valueText = "${String.format("%.1f", voiceSettings.micGain)}x",
                        value = voiceSettings.micGain,
                        range = 0.5f..2.5f,
                        accent = CyberCoral,
                        onValueChange = { onUpdateSettings(voiceSettings.copy(micGain = it)) },
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.noiseGateLabel,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Switch(
                            checked = voiceSettings.noiseGateEnabled,
                            onCheckedChange = {
                                onUpdateSettings(voiceSettings.copy(noiseGateEnabled = it))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidObsidian,
                                checkedTrackColor = ElectricCyan,
                            ),
                        )
                    }
                }
            }
        }

        // Soundboard SFX
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.soundboardTitle, icon = Icons.AutoMirrored.Filled.VolumeUp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SoundboardSfx.entries.forEach { sfx ->
                        Surface(
                            onClick = { onPlaySfx(sfx) },
                            shape = RoundedCornerShape(14.dp),
                            color = SlateCard,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.31f)
                                .testTag("sfx_${sfx.id}"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = strings.sfxNames[sfx],
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.sfxNames[sfx] ?: sfx.id,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honest Android in-game mic scope info card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateElevated.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = strings.keepVoiceActiveHint,
                        color = PlasmaLime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = strings.androidMicLimitNote,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
        }

        // Sticky Bottom "Hold to Speak & Check Voice" Button
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = when {
                isRecording -> CyberCoral
                isPlayingBack -> PlasmaLime
                else -> activeAccent
            },
            shadowElevation = 14.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("hold_to_check_voice_btn")
                .pointerInput(hasMicPermission) {
                    detectTapGestures(
                        onPress = {
                            if (!hasMicPermission) {
                                onRequestMicPermission()
                            } else {
                                onStartHoldTest()
                                try {
                                    awaitRelease()
                                } finally {
                                    onReleaseHoldTest()
                                }
                            }
                        },
                    )
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(
                    imageVector = when {
                        isRecording -> Icons.Filled.Mic
                        isPlayingBack -> Icons.AutoMirrored.Filled.VolumeUp
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = strings.holdToTestVoice,
                    tint = if (isRecording) TextPrimary else VoidObsidian,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when {
                        !hasMicPermission -> strings.grantMicAction
                        isRecording -> "${strings.listeningSpeakNow} (${String.format("%.1fs", recordedDurationSec)})"
                        isPlayingBack -> strings.playingPreviewNow
                        else -> strings.holdToTestVoice
                    },
                    color = if (isRecording) TextPrimary else VoidObsidian,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DspSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Text(
                text = valueText,
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SlateElevated,
            ),
            modifier = Modifier.height(30.dp),
        )
    }
}
