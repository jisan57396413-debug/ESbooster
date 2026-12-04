package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.stringsFor
import com.example.model.AppLanguage
import com.example.ui.VortexViewModel
import com.example.ui.overlay.CrosshairCanvasOverlay
import com.example.ui.overlay.FloatingHudPill
import com.example.ui.overlay.SideWindowEdgeTab
import com.example.ui.overlay.SideWindowPanelContent
import com.example.ui.screens.AddGamePickerSheet
import com.example.ui.screens.BoosterDashboardScreen
import com.example.ui.screens.GamesLibraryScreen
import com.example.ui.screens.ProToolsScreen
import com.example.ui.screens.VoiceStudioScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlasmaLime
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VortexBoostTheme

private enum class VortexTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    BOOST("boost", Icons.Filled.Bolt, Icons.Outlined.Bolt),
    VOICE("voice", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    GAMES("games", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    TOOLS("tools", Icons.Filled.Build, Icons.Outlined.Build),
}

class MainActivity : ComponentActivity() {
    private val viewModel: VortexViewModel by viewModels()
    private var initialRequestedTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initialRequestedTab = intent?.getStringExtra(EXTRA_OPEN_TAB)

        setContent {
            VortexBoostTheme {
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()

                // Apply keep-screen-on and brightness override to MainActivity window
                LaunchedEffect(prefs.keepScreenOn, prefs.screenBrightnessOverride) {
                    if (prefs.keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    val attrs = window.attributes
                    attrs.screenBrightness = prefs.screenBrightnessOverride
                    window.attributes = attrs
                }

                VortexRootApp(
                    viewModel = viewModel,
                    initialTabRoute = initialRequestedTab,
                    onConsumeInitialTab = { initialRequestedTab = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        initialRequestedTab = intent.getStringExtra(EXTRA_OPEN_TAB)
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun VortexRootApp(
    viewModel: VortexViewModel,
    initialTabRoute: String?,
    onConsumeInitialTab: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isBoosting by viewModel.isBoosting.collectAsStateWithLifecycle()
    val lastBoostResult by viewModel.lastBoostResult.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val inAppSideOpen by viewModel.inAppSideWindowOpen.collectAsStateWithLifecycle()
    val dndActive by viewModel.dndActive.collectAsStateWithLifecycle()
    val matchTimerSeconds by viewModel.matchTimerSeconds.collectAsStateWithLifecycle()
    val matchTimerRunning by viewModel.matchTimerRunning.collectAsStateWithLifecycle()

    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isPlayingBack by viewModel.isPlayingBack.collectAsStateWithLifecycle()
    val isLiveMonitorActive by viewModel.isLiveMonitorActive.collectAsStateWithLifecycle()
    val hasRecordedClip by viewModel.hasRecordedClip.collectAsStateWithLifecycle()
    val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()
    val recordedDurationSec by viewModel.recordedDurationSec.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val gamesOnly by viewModel.gamesOnlyFilter.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasMicPermission by viewModel.hasMicPermission.collectAsStateWithLifecycle()
    val hasDndPermission by viewModel.hasDndPermission.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(VortexTab.BOOST) }
    var showAddGameSheet by remember { mutableStateOf(false) }
    val strings = stringsFor(prefs.language)

    LaunchedEffect(initialTabRoute) {
        when (initialTabRoute) {
            "voice" -> {
                currentTab = VortexTab.VOICE
                onConsumeInitialTab()
            }
            "add_game" -> {
                showAddGameSheet = true
                onConsumeInitialTab()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionStates()
                viewModel.refreshApps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionStates()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        if (viewModel.runtime.canDrawOverlays()) {
            viewModel.toggleOverlayService()
        }
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshPermissionStates()
        if (viewModel.runtime.canDrawOverlays() && !overlayRunning) {
            viewModel.runtime.startOverlayService(expandSideWindow = false)
        }
    }

    val dndSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshPermissionStates()
    }

    val requestOverlayFlow = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        overlaySettingsLauncher.launch(intent)
    }

    val requestDndFlow = {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        dndSettingsLauncher.launch(intent)
    }

    val startOverlayWithNotifCheck = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleOverlayService()
        }
    }

    if (inAppSideOpen) {
        BackHandler { viewModel.setInAppSideWindowOpen(false) }
    } else if (currentTab != VortexTab.BOOST) {
        BackHandler { currentTab = VortexTab.BOOST }
    }

    val pinnedGames = remember(installedApps) { installedApps.filter { it.isPinned } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidObsidian, CarbonSurface, VoidObsidian),
                ),
            ),
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                VortexTopBar(
                    title = strings.appTitle,
                    subtitle = strings.tagline,
                    language = prefs.language,
                    onToggleLanguage = {
                        val next = if (prefs.language == AppLanguage.BENGALI) {
                            AppLanguage.ENGLISH
                        } else {
                            AppLanguage.BENGALI
                        }
                        viewModel.setLanguage(next)
                    },
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = CarbonSurface.copy(alpha = 0.96f),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        VortexTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                VortexTab.BOOST -> strings.navBoost
                                VortexTab.VOICE -> strings.navVoice
                                VortexTab.GAMES -> strings.navGames
                                VortexTab.TOOLS -> strings.navTools
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VoidObsidian,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = CarbonSurface.copy(alpha = 0.96f),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.size(12.dp))
                        VortexTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                VortexTab.BOOST -> strings.navBoost
                                VortexTab.VOICE -> strings.navVoice
                                VortexTab.GAMES -> strings.navGames
                                VortexTab.TOOLS -> strings.navTools
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VoidObsidian,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
                        when (currentTab) {
                            VortexTab.BOOST -> BoosterDashboardScreen(
                                strings = strings,
                                preferences = prefs,
                                telemetry = telemetry,
                                pinnedGames = pinnedGames,
                                isBoosting = isBoosting,
                                lastBoostResult = lastBoostResult,
                                overlayRunning = overlayRunning,
                                hasOverlayPermission = hasOverlayPermission,
                                dndActive = dndActive,
                                hasDndPermission = hasDndPermission,
                                onBoostClick = { viewModel.triggerBoost() },
                                onRefreshPing = { viewModel.refreshPing() },
                                onSelectMode = { viewModel.setPerformanceMode(it) },
                                onToggleOverlay = { startOverlayWithNotifCheck() },
                                onRequestOverlayPermission = requestOverlayFlow,
                                onOpenSidePreview = { viewModel.setInAppSideWindowOpen(true) },
                                onLaunchGame = { viewModel.launchGame(it) },
                                onOpenAddGameSheet = { showAddGameSheet = true },
                                onToggleHudPill = { viewModel.toggleHudPill(it) },
                                onToggleCrosshair = {
                                    viewModel.updateCrosshair(prefs.crosshair.copy(enabled = it))
                                },
                                onToggleDnd = { viewModel.toggleDndNow() },
                                onRequestDndPermission = requestDndFlow,
                                onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn(it) },
                                onSetSideEdgeRight = { viewModel.setSideWindowOnRight(it) },
                            )
                            VortexTab.VOICE -> VoiceStudioScreen(
                                strings = strings,
                                voiceSettings = prefs.voice,
                                hasMicPermission = hasMicPermission,
                                isRecording = isRecording,
                                isPlayingBack = isPlayingBack,
                                isLiveMonitorActive = isLiveMonitorActive,
                                hasRecordedClip = hasRecordedClip,
                                recordedDurationSec = recordedDurationSec,
                                spectrumBars = spectrumBars,
                                onRequestMicPermission = {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onSelectPreset = { viewModel.selectVoicePreset(it) },
                                onUpdateSettings = { viewModel.updateVoiceSettings(it) },
                                onStartRecord = { viewModel.startRecording() },
                                onStopRecord = { viewModel.stopRecording() },
                                onStartHoldTest = { viewModel.startHoldToTestVoice() },
                                onReleaseHoldTest = { viewModel.releaseHoldToTestVoice() },
                                onTogglePlayback = { viewModel.togglePlayback() },
                                onToggleLiveMonitor = { viewModel.toggleLiveMonitor() },
                                onPlaySfx = { viewModel.playSfx(it) },
                            )
                            VortexTab.GAMES -> GamesLibraryScreen(
                                strings = strings,
                                apps = installedApps,
                                searchQuery = searchQuery,
                                gamesOnly = gamesOnly,
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onGamesOnlyChange = { viewModel.setGamesOnlyFilter(it) },
                                onTogglePin = { viewModel.togglePinGame(it) },
                                onLaunchGame = { viewModel.launchGame(it) },
                                onOpenAddGameSheet = { showAddGameSheet = true },
                            )
                            VortexTab.TOOLS -> ProToolsScreen(
                                strings = strings,
                                crosshair = prefs.crosshair,
                                telemetry = telemetry,
                                bestReactionMs = prefs.bestReactionMs,
                                onUpdateCrosshair = { viewModel.updateCrosshair(it) },
                                onRecordReaction = { viewModel.recordBestReaction(it) },
                                onRefreshPing = { viewModel.refreshPing() },
                            )
                        }
                    }
                }
            }
        }

        // In-App Crosshair Preview when system overlay isn't active
        if (!overlayRunning && prefs.crosshair.enabled) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                CrosshairCanvasOverlay(config = prefs.crosshair)
            }
        }

        // In-App Floating FPS HUD Pill Preview when system overlay isn't active
        if (!overlayRunning && prefs.hudPillEnabled) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 14.dp)
                    .align(Alignment.TopStart),
            ) {
                FloatingHudPill(
                    telemetry = telemetry,
                    onClick = { viewModel.setInAppSideWindowOpen(true) },
                )
            }
        }

        // Docked In-App Side Window Edge Tab (always ready to slide out!)
        if (!overlayRunning && !inAppSideOpen) {
            SideWindowEdgeTab(
                onRightEdge = prefs.sideWindowOnRight,
                isBoosting = isBoosting,
                onClick = { viewModel.setInAppSideWindowOpen(true) },
                modifier = Modifier
                    .align(if (prefs.sideWindowOnRight) Alignment.CenterEnd else Alignment.CenterStart),
            )
        }

        // In-App Side Window Scrim + Sliding Side Window Drawer
        AnimatedVisibility(
            visible = inAppSideOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidObsidian.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewModel.setInAppSideWindowOpen(false) },
                    ),
            )
        }

        AnimatedVisibility(
            visible = inAppSideOpen,
            enter = slideInHorizontally(
                initialOffsetX = { full -> if (prefs.sideWindowOnRight) full else -full },
            ) + fadeIn(),
            exit = slideOutHorizontally(
                targetOffsetX = { full -> if (prefs.sideWindowOnRight) full else -full },
            ) + fadeOut(),
            modifier = Modifier
                .align(if (prefs.sideWindowOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 10.dp),
        ) {
            SideWindowPanelContent(
                strings = strings,
                preferences = prefs,
                telemetry = telemetry,
                pinnedGames = pinnedGames,
                isBoosting = isBoosting,
                lastBoostResult = lastBoostResult,
                isLiveVoiceActive = isLiveMonitorActive,
                isRecordingCheck = isRecording,
                isPlayingCheck = isPlayingBack,
                hasMicPermission = hasMicPermission,
                dndActive = dndActive,
                matchTimerSeconds = matchTimerSeconds,
                matchTimerRunning = matchTimerRunning,
                onBoostClick = { viewModel.triggerBoost() },
                onCycleMode = { viewModel.cyclePerformanceMode() },
                onLaunchGame = { pkg ->
                    viewModel.setInAppSideWindowOpen(false)
                    viewModel.launchGame(pkg)
                },
                onOpenAddGame = {
                    viewModel.setInAppSideWindowOpen(false)
                    showAddGameSheet = true
                },
                onToggleLiveVoice = {
                    if (!hasMicPermission) {
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.toggleLiveMonitor()
                    }
                },
                onStartHoldCheck = { viewModel.startHoldToTestVoice() },
                onReleaseHoldCheck = { viewModel.releaseHoldToTestVoice() },
                onSelectVoicePreset = { viewModel.selectVoicePreset(it) },
                onPlaySfx = { viewModel.playSfx(it) },
                onToggleCrosshair = {
                    viewModel.updateCrosshair(prefs.crosshair.copy(enabled = !prefs.crosshair.enabled))
                },
                onToggleHudPill = { viewModel.toggleHudPill(!prefs.hudPillEnabled) },
                onToggleDnd = {
                    if (!viewModel.toggleDndNow()) requestDndFlow()
                },
                onBrightnessChange = { viewModel.setBrightnessOverride(it) },
                onToggleTimer = { viewModel.toggleMatchTimer() },
                onResetTimer = { viewModel.resetMatchTimer() },
                onMinimize = { viewModel.setInAppSideWindowOpen(false) },
            )
        }

        if (showAddGameSheet) {
            AddGamePickerSheet(
                strings = strings,
                apps = installedApps,
                onDismiss = { showAddGameSheet = false },
                onTogglePin = { viewModel.togglePinGame(it) },
                onLaunchGame = { viewModel.launchGame(it) },
            )
        }
    }
}

@Composable
private fun VortexTopBar(
    title: String,
    subtitle: String,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_vortex_emblem_1796308400842),
                contentDescription = title,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column {
                Text(
                    text = title,
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = ElectricCyan,
                )
            }
        }

        Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(12.dp),
            color = SlateElevated,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.testTag("language_toggle_btn"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (language == AppLanguage.BENGALI) "বাংলা" else "EN",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = PlasmaLime,
                )
                Text(
                    text = if (language == AppLanguage.BENGALI) "• EN" else "• বাংলা",
                    fontSize = 11.sp,
                    color = TextMuted,
                )
            }
        }
    }
}
