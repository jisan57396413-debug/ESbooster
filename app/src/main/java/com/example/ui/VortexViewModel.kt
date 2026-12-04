package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.example.core.VortexRuntime
import com.example.model.AppLanguage
import com.example.model.CrosshairConfig
import com.example.model.PerformanceMode
import com.example.model.SoundboardSfx
import com.example.model.VoicePreset
import com.example.model.VoiceSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VortexViewModel(
    application: Application,
) : AndroidViewModel(application) {

    val runtime: VortexRuntime = VortexRuntime.get(application)

    val preferences = runtime.preferences
    val telemetry = runtime.telemetry
    val installedApps = runtime.installedApps
    val isBoosting = runtime.isBoosting
    val lastBoostResult = runtime.lastBoostResult
    val overlayRunning = runtime.overlayRunning
    val inAppSideWindowOpen = runtime.inAppSideWindowOpen
    val dndActive = runtime.dndActive
    val matchTimerSeconds = runtime.matchTimerSeconds
    val matchTimerRunning = runtime.matchTimerRunning

    val isRecording = runtime.voiceEngine.isRecording
    val isPlayingBack = runtime.voiceEngine.isPlayingBack
    val isLiveMonitorActive = runtime.voiceEngine.isLiveMonitorActive
    val hasRecordedClip = runtime.voiceEngine.hasRecordedClip
    val spectrumBars = runtime.voiceEngine.spectrumBars
    val recordedDurationSec = runtime.voiceEngine.recordedDurationSec

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _gamesOnlyFilter = MutableStateFlow(false)
    val gamesOnlyFilter: StateFlow<Boolean> = _gamesOnlyFilter.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(runtime.canDrawOverlays())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasMicPermission = MutableStateFlow(checkMicPermission())
    val hasMicPermission: StateFlow<Boolean> = _hasMicPermission.asStateFlow()

    private val _hasDndPermission = MutableStateFlow(runtime.telemetryMonitor.isDndPolicyGranted())
    val hasDndPermission: StateFlow<Boolean> = _hasDndPermission.asStateFlow()

    fun refreshPermissionStates() {
        _hasOverlayPermission.value = runtime.canDrawOverlays()
        _hasMicPermission.value = checkMicPermission()
        _hasDndPermission.value = runtime.telemetryMonitor.isDndPolicyGranted()
    }

    private fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setGamesOnlyFilter(gamesOnly: Boolean) {
        _gamesOnlyFilter.value = gamesOnly
    }

    fun setLanguage(language: AppLanguage) = runtime.setLanguage(language)
    fun triggerBoost() = runtime.triggerBoost()
    fun refreshPing() = runtime.refreshPing()
    fun refreshApps() = runtime.refreshInstalledApps()
    fun setPerformanceMode(mode: PerformanceMode) = runtime.setPerformanceMode(mode)
    fun cyclePerformanceMode() = runtime.cyclePerformanceMode()
    fun togglePinGame(pkg: String) = runtime.togglePinGame(pkg)
    fun launchGame(pkg: String) = runtime.launchGame(pkg)
    fun toggleHudPill(enabled: Boolean) = runtime.toggleHudPill(enabled)
    fun toggleKeepScreenOn(enabled: Boolean) = runtime.toggleKeepScreenOn(enabled)
    fun toggleDndOnBoost(enabled: Boolean) = runtime.toggleDndOnBoost(enabled)
    fun setSideWindowOnRight(onRight: Boolean) = runtime.setSideWindowOnRight(onRight)
    fun setBrightnessOverride(value: Float) = runtime.setBrightnessOverride(value)
    fun updateCrosshair(config: CrosshairConfig) = runtime.updateCrosshair(config)
    fun selectVoicePreset(preset: VoicePreset) = runtime.selectVoicePreset(preset)
    fun updateVoiceSettings(settings: VoiceSettings) = runtime.updateVoiceSettings(settings)
    fun playSfx(sfx: SoundboardSfx) = runtime.playSfx(sfx)
    fun toggleDndNow() = runtime.toggleDndNow()
    fun toggleMatchTimer() = runtime.toggleMatchTimer()
    fun resetMatchTimer() = runtime.resetMatchTimer()
    fun recordBestReaction(ms: Long) = runtime.recordBestReaction(ms)
    fun setInAppSideWindowOpen(open: Boolean) = runtime.setInAppSideWindowOpen(open)

    fun toggleOverlayService() {
        if (overlayRunning.value) {
            runtime.stopOverlayService()
        } else {
            runtime.startOverlayService(expandSideWindow = false)
        }
    }

    fun startHoldToTestVoice() = runtime.voiceEngine.startHoldToCheck()
    fun releaseHoldToTestVoice() = runtime.voiceEngine.releaseHoldToCheck()
    fun startRecording() = runtime.voiceEngine.startRecording()
    fun stopRecording() = runtime.voiceEngine.stopRecording()
    fun togglePlayback() = runtime.voiceEngine.togglePlayback()
    fun toggleLiveMonitor() {
        if (isLiveMonitorActive.value) {
            runtime.voiceEngine.stopLiveMonitor()
        } else {
            runtime.voiceEngine.startLiveMonitor()
        }
    }
}
