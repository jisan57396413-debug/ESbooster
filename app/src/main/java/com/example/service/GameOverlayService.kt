package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.core.VortexRuntime
import com.example.localization.stringsFor
import com.example.ui.overlay.CrosshairCanvasOverlay
import com.example.ui.overlay.FloatingHudPill
import com.example.ui.overlay.SideWindowEdgeTab
import com.example.ui.overlay.SideWindowPanelContent
import com.example.ui.theme.VortexBoostTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class GameOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var runtime: VortexRuntime
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var sideView: ComposeView? = null
    private var sideParams: WindowManager.LayoutParams? = null
    private var sideLifecycle: OverlayLifecycleOwner? = null

    private var hudView: ComposeView? = null
    private var hudParams: WindowManager.LayoutParams? = null
    private var hudLifecycle: OverlayLifecycleOwner? = null

    private var crosshairView: ComposeView? = null
    private var crosshairParams: WindowManager.LayoutParams? = null
    private var crosshairLifecycle: OverlayLifecycleOwner? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        runtime = VortexRuntime.get(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                runtime.setOverlayServiceState(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_EXPANDED -> {
                startForegroundWithType()
                if (!Settings.canDrawOverlays(this)) {
                    runtime.setOverlayServiceState(false)
                    stopSelf()
                    return START_NOT_STICKY
                }
                runtime.setOverlayServiceState(true)
                runtime.setSideWindowExpanded(true)
                ensureOverlaysAttached()
            }
            else -> {
                startForegroundWithType()
                if (!Settings.canDrawOverlays(this)) {
                    runtime.setOverlayServiceState(false)
                    stopSelf()
                    return START_NOT_STICKY
                }
                runtime.setOverlayServiceState(true)
                ensureOverlaysAttached()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithType() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureOverlaysAttached() {
        if (sideView == null) {
            attachSideWindowOverlay()
        }
        observeOverlayVisibility()
    }

    private fun observeOverlayVisibility() {
        serviceScope.launch {
            runtime.preferences
                .map { it.hudPillEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) attachHudOverlay() else detachHudOverlay()
                }
        }
        serviceScope.launch {
            runtime.preferences
                .map { it.crosshair.enabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) attachCrosshairOverlay() else detachCrosshairOverlay()
                }
        }
        serviceScope.launch {
            runtime.preferences
                .map { it.sideWindowOnRight }
                .distinctUntilChanged()
                .collect { onRight ->
                    updateSideWindowGravity(onRight)
                }
        }
        serviceScope.launch {
            runtime.preferences
                .map { it.screenBrightnessOverride }
                .distinctUntilChanged()
                .collect { brightness ->
                    sideParams?.let { params ->
                        params.screenBrightness = brightness
                        sideView?.let { v ->
                            if (v.isAttachedToWindow) {
                                try {
                                    windowManager.updateViewLayout(v, params)
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                }
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun attachSideWindowOverlay() {
        val onRight = runtime.preferences.value.sideWindowOnRight
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or (if (onRight) Gravity.END else Gravity.START)
            x = 0
            y = 260
            screenBrightness = runtime.preferences.value.screenBrightnessOverride
        }

        val lifecycleOwner = OverlayLifecycleOwner().also { it.moveToResumed() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                VortexBoostTheme {
                    val prefs by runtime.preferences.collectAsStateWithLifecycle()
                    val telemetry by runtime.telemetry.collectAsStateWithLifecycle()
                    val installedApps by runtime.installedApps.collectAsStateWithLifecycle()
                    val expanded by runtime.sideWindowExpanded.collectAsStateWithLifecycle()
                    val isBoosting by runtime.isBoosting.collectAsStateWithLifecycle()
                    val lastBoost by runtime.lastBoostResult.collectAsStateWithLifecycle()
                    val isLiveVoice by runtime.voiceEngine.isLiveMonitorActive.collectAsStateWithLifecycle()
                    val isRecordingCheck by runtime.voiceEngine.isRecording.collectAsStateWithLifecycle()
                    val isPlayingCheck by runtime.voiceEngine.isPlayingBack.collectAsStateWithLifecycle()
                    val dndActive by runtime.dndActive.collectAsStateWithLifecycle()
                    val timerSec by runtime.matchTimerSeconds.collectAsStateWithLifecycle()
                    val timerRun by runtime.matchTimerRunning.collectAsStateWithLifecycle()
                    val strings = stringsFor(prefs.language)
                    val pinnedGames = installedApps.filter { it.isPinned }
                    val hasMic = ContextCompat.checkSelfPermission(
                        this@GameOverlayService,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED

                    if (!expanded) {
                        Box(
                            modifier = Modifier.pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    params.y = (params.y + dragAmount.y.roundToInt()).coerceIn(60, 1800)
                                    try {
                                        windowManager.updateViewLayout(this@apply, params)
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                        ) {
                            SideWindowEdgeTab(
                                onRightEdge = prefs.sideWindowOnRight,
                                isBoosting = isBoosting,
                                onClick = { runtime.setSideWindowExpanded(true) },
                            )
                        }
                    } else {
                        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                            SideWindowPanelContent(
                                strings = strings,
                                preferences = prefs,
                                telemetry = telemetry,
                                pinnedGames = pinnedGames,
                                isBoosting = isBoosting,
                                lastBoostResult = lastBoost,
                                isLiveVoiceActive = isLiveVoice,
                                isRecordingCheck = isRecordingCheck,
                                isPlayingCheck = isPlayingCheck,
                                hasMicPermission = hasMic,
                                dndActive = dndActive,
                                matchTimerSeconds = timerSec,
                                matchTimerRunning = timerRun,
                                onBoostClick = { runtime.triggerBoost() },
                                onCycleMode = { runtime.cyclePerformanceMode() },
                                onLaunchGame = { pkg ->
                                    runtime.setSideWindowExpanded(false)
                                    runtime.launchGame(pkg)
                                },
                                onOpenAddGame = { openMainActivityForAddGame() },
                                onToggleLiveVoice = {
                                    if (!hasMic) {
                                        openMainActivityForVoice()
                                    } else if (isLiveVoice) {
                                        runtime.voiceEngine.stopLiveMonitor()
                                    } else {
                                        runtime.voiceEngine.startLiveMonitor()
                                    }
                                },
                                onStartHoldCheck = { runtime.voiceEngine.startHoldToCheck() },
                                onReleaseHoldCheck = { runtime.voiceEngine.releaseHoldToCheck() },
                                onSelectVoicePreset = { runtime.selectVoicePreset(it) },
                                onPlaySfx = { runtime.playSfx(it) },
                                onToggleCrosshair = {
                                    runtime.updateCrosshair(
                                        prefs.crosshair.copy(enabled = !prefs.crosshair.enabled),
                                    )
                                },
                                onToggleHudPill = {
                                    runtime.toggleHudPill(!prefs.hudPillEnabled)
                                },
                                onToggleDnd = {
                                    if (!runtime.toggleDndNow()) {
                                        openMainActivityForDnd()
                                    }
                                },
                                onBrightnessChange = { runtime.setBrightnessOverride(it) },
                                onToggleTimer = { runtime.toggleMatchTimer() },
                                onResetTimer = { runtime.resetMatchTimer() },
                                onMinimize = { runtime.setSideWindowExpanded(false) },
                                onCloseOverlay = {
                                    runtime.setOverlayServiceState(false)
                                    stopSelf()
                                },
                            )
                        }
                    }
                }
            }
        }

        try {
            windowManager.addView(view, params)
            sideView = view
            sideParams = params
            sideLifecycle = lifecycleOwner
        } catch (_: Exception) {
            lifecycleOwner.destroy()
        }
    }

    private fun updateSideWindowGravity(onRight: Boolean) {
        val view = sideView ?: return
        val params = sideParams ?: return
        params.gravity = Gravity.TOP or (if (onRight) Gravity.END else Gravity.START)
        if (view.isAttachedToWindow) {
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun attachHudOverlay() {
        if (hudView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 90
        }

        val lifecycleOwner = OverlayLifecycleOwner().also { it.moveToResumed() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                VortexBoostTheme {
                    val telemetry by runtime.telemetry.collectAsStateWithLifecycle()
                    Box(
                        modifier = Modifier.pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                params.x += dragAmount.x.roundToInt()
                                params.y += dragAmount.y.roundToInt()
                                try {
                                    windowManager.updateViewLayout(this@apply, params)
                                } catch (_: Exception) {
                                }
                            }
                        },
                    ) {
                        FloatingHudPill(
                            telemetry = telemetry,
                            onClick = { runtime.setSideWindowExpanded(true) },
                        )
                    }
                }
            }
        }

        try {
            windowManager.addView(view, params)
            hudView = view
            hudParams = params
            hudLifecycle = lifecycleOwner
        } catch (_: Exception) {
            lifecycleOwner.destroy()
        }
    }

    private fun detachHudOverlay() {
        hudView?.let { v ->
            try {
                if (v.isAttachedToWindow) windowManager.removeViewImmediate(v)
            } catch (_: Exception) {
            }
        }
        hudLifecycle?.destroy()
        hudView = null
        hudParams = null
        hudLifecycle = null
    }

    private fun attachCrosshairOverlay() {
        if (crosshairView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }

        val lifecycleOwner = OverlayLifecycleOwner().also { it.moveToResumed() }
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                VortexBoostTheme {
                    val prefs by runtime.preferences.collectAsStateWithLifecycle()
                    if (prefs.crosshair.enabled) {
                        CrosshairCanvasOverlay(config = prefs.crosshair)
                    }
                }
            }
        }

        try {
            windowManager.addView(view, params)
            crosshairView = view
            crosshairParams = params
            crosshairLifecycle = lifecycleOwner
        } catch (_: Exception) {
            lifecycleOwner.destroy()
        }
    }

    private fun detachCrosshairOverlay() {
        crosshairView?.let { v ->
            try {
                if (v.isAttachedToWindow) windowManager.removeViewImmediate(v)
            } catch (_: Exception) {
            }
        }
        crosshairLifecycle?.destroy()
        crosshairView = null
        crosshairParams = null
        crosshairLifecycle = null
    }

    private fun openMainActivityForVoice() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_TAB, "voice")
        }
        startActivity(intent)
        runtime.setSideWindowExpanded(false)
    }

    private fun openMainActivityForAddGame() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_TAB, "add_game")
        }
        startActivity(intent)
        runtime.setSideWindowExpanded(false)
    }

    private fun openMainActivityForDnd() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, GameOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.overlay_channel_desc))
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        sideView?.let { v ->
            try {
                if (v.isAttachedToWindow) windowManager.removeViewImmediate(v)
            } catch (_: Exception) {
            }
        }
        sideLifecycle?.destroy()
        sideView = null
        detachHudOverlay()
        detachCrosshairOverlay()
        runtime.setOverlayServiceState(false)
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "vortex_side_window_channel"
        const val NOTIFICATION_ID = 7041
        const val ACTION_START = "com.example.action.START_OVERLAY"
        const val ACTION_START_EXPANDED = "com.example.action.START_OVERLAY_EXPANDED"
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
    }
}

private class OverlayLifecycleOwner :
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    init {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun moveToResumed() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
