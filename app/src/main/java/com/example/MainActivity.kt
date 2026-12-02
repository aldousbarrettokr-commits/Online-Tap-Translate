package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.overlay.OverlayTranslationService
import com.example.ui.navigation.HistoryRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LanguagesRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguagesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TapTranslateTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            TapTranslateTheme(themeMode = preferences.themeMode) {
                TapTranslateRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any
)

@Composable
private fun TapTranslateRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val isBubbleRunning by viewModel.isBubbleRunning.collectAsStateWithLifecycle()
    val recentTranslations by viewModel.recentTranslations.collectAsStateWithLifecycle()
    val filteredHistory by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val quickOutput by viewModel.quickTranslationOutput.collectAsStateWithLifecycle()
    val isQuickTranslating by viewModel.isQuickTranslating.collectAsStateWithLifecycle()
    val quickError by viewModel.quickError.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val liveRecognizedSpeech by viewModel.liveRecognizedSpeech.collectAsStateWithLifecycle()
    val speechError by viewModel.speechError.collectAsStateWithLifecycle()
    val imageState by viewModel.imageTranslationState.collectAsStateWithLifecycle()
    val offlineModels by viewModel.offlineModels.collectAsStateWithLifecycle()

    var showOverlayRationale by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions(context)
        if (Settings.canDrawOverlays(context)) {
            OverlayTranslationService.startBubble(context)
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            OverlayTranslationService.notifyProjectionGranted(
                context = context,
                resultCode = result.resultCode,
                data = result.data!!
            )
            viewModel.refreshPermissions(context)
            scope.launch {
                snackbarHostState.showSnackbar("Screen capture active for TapTranslate bubble.")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (Settings.canDrawOverlays(context)) {
            OverlayTranslationService.startBubble(context)
        } else {
            showOverlayRationale = true
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceTranslation()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is needed for Voice Translate.")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.translateImageUri(uri)
        }
    }

    fun launchOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlaySettingsLauncher.launch(intent)
    }

    fun launchScreenCaptureConsent() {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        projectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    fun launchAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        context.startActivity(intent)
    }

    fun toggleBubble() {
        if (isBubbleRunning) {
            OverlayTranslationService.stopBubble(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        if (!Settings.canDrawOverlays(context)) {
            showOverlayRationale = true
            return
        }
        OverlayTranslationService.startBubble(context)
    }

    val tabs = remember {
        listOf(
            NavTab("Home", Icons.Rounded.Home, Icons.Outlined.Home, HomeRoute),
            NavTab("Languages", Icons.Rounded.Language, Icons.Outlined.Language, LanguagesRoute),
            NavTab("History", Icons.Rounded.History, Icons.Outlined.History, HistoryRoute),
            NavTab("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, SettingsRoute)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.label.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.label.lowercase()}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            preferences = preferences,
                            permissionStatus = permissionStatus,
                            isBubbleRunning = isBubbleRunning,
                            recentTranslations = recentTranslations,
                            quickOutput = quickOutput,
                            isQuickTranslating = isQuickTranslating,
                            quickError = quickError,
                            isListening = isListening,
                            liveRecognizedSpeech = liveRecognizedSpeech,
                            speechError = speechError,
                            imageState = imageState,
                            onToggleBubble = { toggleBubble() },
                            onRequestOverlayPermission = { launchOverlayPermissionSettings() },
                            onRequestScreenCapture = { launchScreenCaptureConsent() },
                            onOpenAccessibilitySettings = { launchAccessibilitySettings() },
                            onSelectSourceLanguage = viewModel::setSourceLanguage,
                            onSelectTargetLanguage = viewModel::setTargetLanguage,
                            onSwapLanguages = viewModel::swapLanguages,
                            onTranslateQuickText = { viewModel.translateQuickText(it) },
                            onClearQuickResult = viewModel::clearQuickResult,
                            onToggleQuickFavorite = viewModel::toggleQuickFavorite,
                            onSpeak = viewModel::speak,
                            onStartVoiceClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    viewModel.startVoiceTranslation()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onStopVoiceClick = viewModel::stopVoiceTranslation,
                            onPickImageClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearImageResult = viewModel::clearImageTranslation,
                            onToggleHistoryFavorite = viewModel::toggleHistoryFavorite,
                            onSeeAllHistory = { navigateToTab(HistoryRoute) },
                            onOpenSettings = { navigateToTab(SettingsRoute) }
                        )
                    }

                    composable<LanguagesRoute> {
                        LanguagesScreen(
                            preferences = preferences,
                            offlineModels = offlineModels,
                            onSelectSource = viewModel::setSourceLanguage,
                            onSelectTarget = viewModel::setTargetLanguage,
                            onDownloadModel = viewModel::downloadOfflineModel,
                            onDeleteModel = viewModel::deleteOfflineModel
                        )
                    }

                    composable<HistoryRoute> {
                        HistoryScreen(
                            items = filteredHistory,
                            searchQuery = historySearchQuery,
                            favoritesOnly = favoritesOnly,
                            onSearchQueryChange = viewModel::setHistorySearchQuery,
                            onFavoritesOnlyChange = viewModel::setFavoritesOnly,
                            onSpeak = viewModel::speak,
                            onToggleFavorite = viewModel::toggleHistoryFavorite,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearHistory
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            permissionStatus = permissionStatus,
                            onBubbleOpacityChange = viewModel::setBubbleOpacity,
                            onBubbleSizeChange = viewModel::setBubbleSize,
                            onBubbleSnapChange = viewModel::setBubbleSnapToEdge,
                            onBubbleTapActionChange = viewModel::setBubbleTapAction,
                            onThemeModeChange = viewModel::setThemeMode,
                            onAutoSaveChange = viewModel::setAutoSaveHistory,
                            onWifiOnlyChange = viewModel::setWifiOnlyModelDownload,
                            onAutoSpeakChange = viewModel::setAutoSpeakTranslation,
                            onRequestOverlayPermission = { launchOverlayPermissionSettings() },
                            onRequestScreenCapture = { launchScreenCaptureConsent() },
                            onOpenAccessibilitySettings = { launchAccessibilitySettings() }
                        )
                    }
                }
            }
        }
    }

    if (showOverlayRationale) {
        AlertDialog(
            onDismissRequest = { showOverlayRationale = false },
            title = { Text("Allow Floating Bubble") },
            text = {
                Text(
                    "TapTranslate needs \"Display over other apps\" permission so the floating translation bubble stays accessible while you browse Facebook, TikTok, Messenger, Chrome, or games."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayRationale = false
                        launchOverlayPermissionSettings()
                    }
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayRationale = false }) {
                    Text("Not Now")
                }
            }
        )
    }
}
