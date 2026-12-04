package com.example.model

import android.graphics.drawable.Drawable

enum class AppLanguage {
    BENGALI,
    ENGLISH,
}

enum class PerformanceMode(
    val id: String,
    val pitchBias: Float,
) {
    ECO("eco", 0f),
    BALANCED("balanced", 0f),
    TURBO("turbo", 0f),
    ULTRA("ultra", 0f),
}

enum class VoicePreset(
    val id: String,
    val defaultPitch: Float,
    val defaultEcho: Float,
    val defaultMod: Float,
    val accentHex: Long,
) {
    NORMAL("normal", 1.00f, 0.00f, 0.00f, 0xFF00F0FF),
    ROBOT("robot", 0.96f, 0.14f, 0.80f, 0xFF39FF88),
    DEEP_TITAN("deep_titan", 0.72f, 0.18f, 0.10f, 0xFFFF3366),
    CHIPMUNK("chipmunk", 1.48f, 0.05f, 0.00f, 0xFFFFB800),
    ALIEN("alien", 1.18f, 0.35f, 0.65f, 0xFF9D4EDD),
    ARENA_ECHO("arena_echo", 1.00f, 0.68f, 0.05f, 0xFF00C2FF),
    TACTICAL_RADIO("tactical_radio", 1.02f, 0.08f, 0.45f, 0xFF4ADE80),
    DEMON_LORD("demon_lord", 0.64f, 0.42f, 0.55f, 0xFFFF2A55),
}

enum class SoundboardSfx(
    val id: String,
) {
    GG_CHIME("gg_chime"),
    LASER_ZAP("laser_zap"),
    TACTICAL_PING("tactical_ping"),
    AIRHORN("airhorn"),
    ALERT_SIREN("alert_siren"),
    SHIELD_UP("shield_up"),
}

enum class CrosshairStyle(val id: String) {
    DOT("dot"),
    CROSS("cross"),
    CHEVRON("chevron"),
    CIRCLE_DOT("circle_dot"),
}

data class CrosshairConfig(
    val enabled: Boolean = false,
    val style: CrosshairStyle = CrosshairStyle.CIRCLE_DOT,
    val sizeDp: Float = 26f,
    val colorIndex: Int = 0, // 0=Cyan, 1=Lime, 2=Coral, 3=Amber, 4=White
    val opacity: Float = 0.92f,
)

data class VoiceSettings(
    val preset: VoicePreset = VoicePreset.NORMAL,
    val pitchShift: Float = 1.0f,
    val echoMix: Float = 0.0f,
    val modIntensity: Float = 0.0f,
    val micGain: Float = 1.25f,
    val noiseGateEnabled: Boolean = true,
    val liveMonitorActive: Boolean = false,
)

data class SystemTelemetry(
    val totalRamMb: Long = 0L,
    val usedRamMb: Long = 0L,
    val freeRamMb: Long = 0L,
    val ramUsagePercent: Float = 0f,
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val thermalStatusLevel: Int = 0,
    val currentFps: Int = 60,
    val displayRefreshHz: Int = 60,
    val pingMs: Int = -1,
    val networkLabel: String = "Wi-Fi",
    val downBandwidthMbps: Int = 0,
)

data class BoostResult(
    val freedMb: Long,
    val processesTrimmed: Int,
    val beforeRamPercent: Float,
    val afterRamPercent: Float,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class InstalledGameApp(
    val packageName: String,
    val label: String,
    val isGameCategory: Boolean,
    val isPinned: Boolean,
    val icon: Drawable? = null,
)

data class BoosterPreferences(
    val language: AppLanguage = AppLanguage.BENGALI,
    val performanceMode: PerformanceMode = PerformanceMode.TURBO,
    val pinnedPackages: Set<String> = emptySet(),
    val dndOnBoost: Boolean = false,
    val keepScreenOn: Boolean = true,
    val autoOpenSideWindow: Boolean = true,
    val hudPillEnabled: Boolean = true,
    val sideWindowOnRight: Boolean = true,
    val screenBrightnessOverride: Float = -1f, // -1f means system default
    val crosshair: CrosshairConfig = CrosshairConfig(),
    val voice: VoiceSettings = VoiceSettings(),
    val bestReactionMs: Long? = null,
)
