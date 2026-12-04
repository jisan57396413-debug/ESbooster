package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.example.audio.VoiceChangerEngine
import com.example.data.BoosterPreferencesRepository
import com.example.model.AppLanguage
import com.example.model.BoostResult
import com.example.model.BoosterPreferences
import com.example.model.CrosshairConfig
import com.example.model.InstalledGameApp
import com.example.model.PerformanceMode
import com.example.model.SoundboardSfx
import com.example.model.SystemTelemetry
import com.example.model.VoicePreset
import com.example.model.VoiceSettings
import com.example.service.GameOverlayService
import com.example.system.SystemTelemetryMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VortexRuntime private constructor(
    private val appContext: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferencesRepo = BoosterPreferencesRepository(appContext)
    val telemetryMonitor = SystemTelemetryMonitor(appContext)
    val voiceEngine = VoiceChangerEngine()

    val preferences: StateFlow<BoosterPreferences> = preferencesRepo.preferencesFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = BoosterPreferences(),
    )

    private val _telemetry = MutableStateFlow(telemetryMonitor.readSnapshot())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledGameApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledGameApp>> = _installedApps.asStateFlow()

    private val _isBoosting = MutableStateFlow(false)
    val isBoosting: StateFlow<Boolean> = _isBoosting.asStateFlow()

    private val _lastBoostResult = MutableStateFlow<BoostResult?>(null)
    val lastBoostResult: StateFlow<BoostResult?> = _lastBoostResult.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _sideWindowExpanded = MutableStateFlow(false)
    val sideWindowExpanded: StateFlow<Boolean> = _sideWindowExpanded.asStateFlow()

    private val _inAppSideWindowOpen = MutableStateFlow(false)
    val inAppSideWindowOpen: StateFlow<Boolean> = _inAppSideWindowOpen.asStateFlow()

    private val _matchTimerSeconds = MutableStateFlow(0L)
    val matchTimerSeconds: StateFlow<Long> = _matchTimerSeconds.asStateFlow()

    private val _matchTimerRunning = MutableStateFlow(false)
    val matchTimerRunning: StateFlow<Boolean> = _matchTimerRunning.asStateFlow()

    private val _dndActive = MutableStateFlow(telemetryMonitor.isDndActive())
    val dndActive: StateFlow<Boolean> = _dndActive.asStateFlow()

    private val _lastPingMs = MutableStateFlow(-1)
    private var timerJob: Job? = null

    init {
        telemetryMonitor.startFpsSampling()

        scope.launch {
            preferences.collect { prefs ->
                voiceEngine.updateSettings(
                    prefs.voice.copy(liveMonitorActive = voiceEngine.isLiveMonitorActive.value),
                )
            }
        }

        scope.launch {
            while (isActive) {
                _telemetry.value = telemetryMonitor.readSnapshot(_lastPingMs.value)
                _dndActive.value = telemetryMonitor.isDndActive()
                delay(1200L)
            }
        }

        scope.launch {
            refreshPing()
            refreshInstalledApps()
        }
    }

    fun refreshInstalledApps() {
        scope.launch {
            val pinned = preferences.value.pinnedPackages
            _installedApps.value = telemetryMonitor.loadInstalledApps(pinned)
        }
    }

    fun refreshPing() {
        scope.launch {
            val ping = telemetryMonitor.measurePingMs()
            _lastPingMs.value = ping
            _telemetry.value = telemetryMonitor.readSnapshot(ping)
        }
    }

    fun triggerBoost() {
        if (_isBoosting.value) return
        scope.launch {
            _isBoosting.value = true
            vibratePulse(28L)
            val result = telemetryMonitor.performMemoryBoost()
            _lastBoostResult.value = result
            _telemetry.value = telemetryMonitor.readSnapshot(_lastPingMs.value)
            if (preferences.value.dndOnBoost && telemetryMonitor.isDndPolicyGranted()) {
                telemetryMonitor.setDndEnabled(true)
                _dndActive.value = telemetryMonitor.isDndActive()
            }
            _isBoosting.value = false
        }
    }

    fun cyclePerformanceMode() {
        val entries = PerformanceMode.entries
        val next = entries[(preferences.value.performanceMode.ordinal + 1) % entries.size]
        setPerformanceMode(next)
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        scope.launch {
            preferencesRepo.setPerformanceMode(mode)
            vibratePulse(18L)
            if (mode == PerformanceMode.ULTRA && telemetryMonitor.isDndPolicyGranted()) {
                telemetryMonitor.setDndEnabled(true)
                _dndActive.value = telemetryMonitor.isDndActive()
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        scope.launch { preferencesRepo.setLanguage(language) }
    }

    fun togglePinGame(packageName: String) {
        scope.launch {
            preferencesRepo.togglePinnedPackage(packageName)
            delay(60L)
            refreshInstalledApps()
        }
    }

    fun launchGame(packageName: String) {
        scope.launch {
            if (preferences.value.autoOpenSideWindow && canDrawOverlays()) {
                startOverlayService(expandSideWindow = false)
            }
            triggerBoost()
            telemetryMonitor.launchApp(packageName)
        }
    }

    fun toggleHudPill(enabled: Boolean) {
        scope.launch { preferencesRepo.setHudPillEnabled(enabled) }
    }

    fun toggleKeepScreenOn(enabled: Boolean) {
        scope.launch { preferencesRepo.setKeepScreenOn(enabled) }
    }

    fun toggleDndOnBoost(enabled: Boolean) {
        scope.launch { preferencesRepo.setDndOnBoost(enabled) }
    }

    fun setSideWindowOnRight(onRight: Boolean) {
        scope.launch { preferencesRepo.setSideWindowOnRight(onRight) }
    }

    fun setBrightnessOverride(value: Float) {
        scope.launch { preferencesRepo.setBrightnessOverride(value) }
    }

    fun updateCrosshair(config: CrosshairConfig) {
        scope.launch { preferencesRepo.updateCrosshair(config) }
    }

    fun selectVoicePreset(preset: VoicePreset) {
        scope.launch {
            val current = preferences.value.voice
            val updated = current.copy(
                preset = preset,
                pitchShift = preset.defaultPitch,
                echoMix = preset.defaultEcho,
                modIntensity = preset.defaultMod,
            )
            preferencesRepo.updateVoiceSettings(updated)
            voiceEngine.updateSettings(updated)
        }
    }

    fun updateVoiceSettings(settings: VoiceSettings) {
        scope.launch {
            preferencesRepo.updateVoiceSettings(settings)
            voiceEngine.updateSettings(settings)
        }
    }

    fun playSfx(sfx: SoundboardSfx) {
        vibratePulse(14L)
        voiceEngine.playSoundboardSfx(sfx)
    }

    fun toggleDndNow(): Boolean {
        if (!telemetryMonitor.isDndPolicyGranted()) return false
        val target = !_dndActive.value
        val ok = telemetryMonitor.setDndEnabled(target)
        _dndActive.value = telemetryMonitor.isDndActive()
        return ok
    }

    fun toggleMatchTimer() {
        if (_matchTimerRunning.value) {
            _matchTimerRunning.value = false
            timerJob?.cancel()
        } else {
            _matchTimerRunning.value = true
            timerJob = scope.launch {
                while (isActive && _matchTimerRunning.value) {
                    delay(1000L)
                    _matchTimerSeconds.value += 1L
                }
            }
        }
    }

    fun resetMatchTimer() {
        _matchTimerRunning.value = false
        timerJob?.cancel()
        _matchTimerSeconds.value = 0L
    }

    fun recordBestReaction(ms: Long) {
        scope.launch { preferencesRepo.recordBestReactionIfFaster(ms) }
    }

    fun setSideWindowExpanded(expanded: Boolean) {
        _sideWindowExpanded.value = expanded
    }

    fun setInAppSideWindowOpen(open: Boolean) {
        _inAppSideWindowOpen.value = open
    }

    fun setOverlayServiceState(running: Boolean) {
        _overlayRunning.value = running
        if (!running) {
            _sideWindowExpanded.value = false
        }
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(appContext)

    fun startOverlayService(expandSideWindow: Boolean = false) {
        if (!canDrawOverlays()) return
        val intent = Intent(appContext, GameOverlayService::class.java).apply {
            action = if (expandSideWindow) {
                GameOverlayService.ACTION_START_EXPANDED
            } else {
                GameOverlayService.ACTION_START
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }
    }

    fun stopOverlayService() {
        val intent = Intent(appContext, GameOverlayService::class.java).apply {
            action = GameOverlayService.ACTION_STOP
        }
        appContext.startService(intent)
    }

    private fun vibratePulse(ms: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        @Volatile
        private var instance: VortexRuntime? = null

        fun get(context: Context): VortexRuntime {
            return instance ?: synchronized(this) {
                instance ?: VortexRuntime(context.applicationContext).also { instance = it }
            }
        }
    }
}
