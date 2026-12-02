package com.example.overlay

import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.TapTranslateApp
import com.example.accessibility.TapTranslateAccessibilityService
import com.example.data.model.BubbleTapAction
import com.example.data.model.DetectedTextBlock
import com.example.data.model.SupportedLanguage
import com.example.data.model.TranslationOutput
import com.example.data.model.TranslationSourceMode
import com.example.data.model.UserPreferences
import com.example.ui.theme.TapTranslateTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OverlayTranslationService :
    LifecycleService(),
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val store = ViewModelStore()
    override val viewModelStore: ViewModelStore
        get() = store

    private lateinit var app: TapTranslateApp
    private lateinit var windowManager: WindowManager

    private var bubbleView: ComposeView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var secondaryView: ComposeView? = null

    private val prefsFlow = MutableStateFlow(UserPreferences())
    private val isBusyFlow = MutableStateFlow(false)

    private sealed interface OverlayStage {
        data object BubbleOnly : OverlayStage
        data object QuickMenu : OverlayStage
        data object TapSelection : OverlayStage
        data class FullScreenResult(val blocks: List<DetectedTextBlock>) : OverlayStage
        data class PopupResult(
            val output: TranslationOutput? = null,
            val error: String? = null,
            val loading: Boolean = false
        ) : OverlayStage
        data object QuickType : OverlayStage
    }

    private val currentStage = MutableStateFlow<OverlayStage>(OverlayStage.BubbleOnly)

    override fun onCreate() {
        savedStateRegistryController.performRestore(null)
        super.onCreate()
        app = application as TapTranslateApp
        windowManager = getSystemService(WindowManager::class.java)

        lifecycleScope.launch {
            app.preferencesRepository.userPreferences.collect { prefs ->
                prefsFlow.value = prefs
                updateBubblePositionFromPrefs(prefs)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val action = intent?.action ?: ACTION_START_BUBBLE

        when (action) {
            ACTION_START_BUBBLE -> {
                startForegroundCompat(useMediaProjectionType = ScreenCaptureHolder.hasActiveProjection.value)
                _isRunning.value = true
                ensureBubbleAttached()
            }

            ACTION_UPDATE_PROJECTION -> {
                val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                    ?: Activity.RESULT_CANCELED
                @Suppress("DEPRECATION")
                val data: Intent? = intent?.getParcelableExtra(EXTRA_RESULT_DATA)
                val pendingMode = intent?.getStringExtra(EXTRA_PENDING_MODE)

                if (resultCode == Activity.RESULT_OK && data != null) {
                    startForegroundCompat(useMediaProjectionType = true)
                    _isRunning.value = true
                    ensureBubbleAttached()
                    val started = ScreenCaptureHolder.startProjection(this, resultCode, data)
                    if (started) {
                        when (pendingMode) {
                            MODE_TAP_AREA -> openTapSelection()
                            MODE_FULL_SCREEN -> runFullScreenTranslation()
                        }
                    }
                }
            }

            ACTION_PROJECTION_DENIED -> {
                showErrorPopup("Screen capture permission is required to read text from other apps, or enable TapTranslate Accessibility Service in Settings.")
            }

            ACTION_TRIGGER_TAP_AREA -> {
                ensureBubbleAttached()
                openTapSelection()
            }

            ACTION_TRIGGER_FULL_SCREEN -> {
                ensureBubbleAttached()
                runFullScreenTranslation()
            }

            ACTION_STOP_SERVICE -> {
                stopSelfSafely()
            }
        }

        return START_STICKY
    }

    private fun startForegroundCompat(useMediaProjectionType: Boolean) {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val fgsType = if (useMediaProjectionType) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            startForeground(NOTIFICATION_ID, notification, fgsType)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fgsType = if (useMediaProjectionType) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                0
            }
            if (fgsType != 0) {
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, OverlayTranslationService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPending = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, TapTranslateApp.CHANNEL_OVERLAY_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun ensureBubbleAttached() {
        if (bubbleView != null) return

        val prefs = prefsFlow.value
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.bubblePositionX
            y = prefs.bubblePositionY
        }

        val view = createComposeView().apply {
            setContent {
                val livePrefs by prefsFlow.collectAsState()
                val busy by isBusyFlow.collectAsState()
                TapTranslateTheme(themeMode = livePrefs.themeMode) {
                    FloatingBubbleView(
                        bubbleSize = livePrefs.bubbleSize,
                        opacity = livePrefs.bubbleOpacity,
                        sourceCode = livePrefs.sourceLanguageCode,
                        targetCode = livePrefs.targetLanguageCode,
                        isBusy = busy,
                        onTap = { handleBubbleTap() },
                        onDragDelta = { dx, dy ->
                            params.x += dx.toInt()
                            params.y += dy.toInt()
                            runCatching { windowManager.updateViewLayout(this, params) }
                        },
                        onDragEnd = {
                            if (livePrefs.bubbleSnapToEdge) {
                                val screenWidth = resources.displayMetrics.widthPixels
                                val bubblePx = (livePrefs.bubbleSize.diameterDp * resources.displayMetrics.density).toInt()
                                params.x = if (params.x + bubblePx / 2 < screenWidth / 2) {
                                    16
                                } else {
                                    (screenWidth - bubblePx - 24).coerceAtLeast(16)
                                }
                                runCatching { windowManager.updateViewLayout(this, params) }
                            }
                            lifecycleScope.launch {
                                app.preferencesRepository.setBubblePosition(params.x, params.y)
                            }
                        }
                    )
                }
            }
        }

        bubbleParams = params
        bubbleView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun updateBubblePositionFromPrefs(prefs: UserPreferences) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        if (currentStage.value == OverlayStage.BubbleOnly) {
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun handleBubbleTap() {
        if (currentStage.value != OverlayStage.BubbleOnly) {
            setStage(OverlayStage.BubbleOnly)
            return
        }
        when (prefsFlow.value.bubbleTapAction) {
            BubbleTapAction.QUICK_MENU -> setStage(OverlayStage.QuickMenu)
            BubbleTapAction.TAP_REGION -> openTapSelection()
            BubbleTapAction.FULL_SCREEN -> runFullScreenTranslation()
        }
    }

    private fun openTapSelection() {
        if (!hasAnyCaptureMechanism()) {
            startActivity(ScreenCaptureConsentActivity.createIntent(this, MODE_TAP_AREA))
            setStage(OverlayStage.BubbleOnly)
            return
        }
        setStage(OverlayStage.TapSelection)
    }

    private fun runFullScreenTranslation() {
        if (!hasAnyCaptureMechanism()) {
            startActivity(ScreenCaptureConsentActivity.createIntent(this, MODE_FULL_SCREEN))
            setStage(OverlayStage.BubbleOnly)
            return
        }

        lifecycleScope.launch {
            isBusyFlow.value = true
            setStage(OverlayStage.PopupResult(loading = true))
            val blocks = captureScreenTextBlocks(cropRect = null)
            if (blocks.isEmpty()) {
                isBusyFlow.value = false
                showErrorPopup("No readable text detected on this screen, or the current app restricts screen capture.")
                return@launch
            }
            val prefs = prefsFlow.value
            val translated = app.translationEngine.translateBlocks(
                blocks = blocks,
                sourceLanguageCode = prefs.sourceLanguageCode,
                targetLanguageCode = prefs.targetLanguageCode,
                wifiOnlyDownload = prefs.wifiOnlyModelDownload
            )
            isBusyFlow.value = false
            setStage(OverlayStage.FullScreenResult(translated))
        }
    }

    private fun handleTapAtPoint(x: Int, y: Int) {
        lifecycleScope.launch {
            isBusyFlow.value = true
            setStage(OverlayStage.PopupResult(loading = true))

            val blocks = captureScreenTextBlocks(cropRect = null)
            val matched = app.ocrEngine.findBestBlockAtPoint(blocks, x, y)
            if (matched == null) {
                isBusyFlow.value = false
                showErrorPopup("No text found near your tap. Try dragging a box around the text.")
                return@launch
            }
            translateAndShowPopup(matched.originalText, TranslationSourceMode.SCREEN_TAP)
        }
    }

    private fun handleRegionDragged(left: Int, top: Int, right: Int, bottom: Int) {
        lifecycleScope.launch {
            isBusyFlow.value = true
            setStage(OverlayStage.PopupResult(loading = true))

            val cropRect = Rect(left, top, right, bottom)
            val blocks = captureScreenTextBlocks(cropRect = cropRect)
            val combined = blocks.joinToString(" ") { it.originalText }.trim()
            if (combined.isEmpty()) {
                isBusyFlow.value = false
                showErrorPopup("No readable text detected inside the selected box.")
                return@launch
            }
            translateAndShowPopup(combined, TranslationSourceMode.SCREEN_TAP)
        }
    }

    private suspend fun captureScreenTextBlocks(cropRect: Rect?): List<DetectedTextBlock> {
        val hasProjection = ScreenCaptureHolder.hasActiveProjection.value
        val accessibility = TapTranslateAccessibilityService.getInstance()

        if (hasProjection) {
            withContext(Dispatchers.Main) {
                bubbleView?.visibility = View.INVISIBLE
                secondaryView?.visibility = View.INVISIBLE
            }
            delay(90)
            val bitmap = ScreenCaptureHolder.captureSingleFrame(this@OverlayTranslationService)
            withContext(Dispatchers.Main) {
                bubbleView?.visibility = View.VISIBLE
                secondaryView?.visibility = View.VISIBLE
            }

            if (bitmap != null) {
                try {
                    val targetBitmap = if (cropRect != null) {
                        val safeLeft = cropRect.left.coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
                        val safeTop = cropRect.top.coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
                        val safeRight = cropRect.right.coerceIn(safeLeft + 1, bitmap.width)
                        val safeBottom = cropRect.bottom.coerceIn(safeTop + 1, bitmap.height)
                        Bitmap.createBitmap(
                            bitmap,
                            safeLeft,
                            safeTop,
                            safeRight - safeLeft,
                            safeBottom - safeTop
                        )
                    } else {
                        bitmap
                    }
                    val recognized = app.ocrEngine.recognizeFromBitmap(
                        targetBitmap,
                        prefsFlow.value.sourceLanguageCode
                    )
                    if (targetBitmap !== bitmap) {
                        targetBitmap.recycle()
                    }
                    if (recognized.isNotEmpty()) {
                        return recognized
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }

        if (accessibility != null) {
            val nodes = accessibility.extractVisibleTextBlocks(packageName)
            return if (cropRect != null) {
                nodes.filter { Rect.intersects(it.boundingBox, cropRect) }
            } else {
                nodes
            }
        }

        return emptyList()
    }

    private suspend fun translateAndShowPopup(
        text: String,
        mode: TranslationSourceMode,
        overrideTargetCode: String? = null
    ) {
        val prefs = prefsFlow.value
        val targetCode = overrideTargetCode ?: prefs.targetLanguageCode
        val outcome = runCatching {
            app.translationEngine.translateText(
                text = text,
                sourceLanguageCode = prefs.sourceLanguageCode,
                targetLanguageCode = targetCode,
                wifiOnlyDownload = prefs.wifiOnlyModelDownload
            )
        }
        isBusyFlow.value = false

        outcome.onSuccess { result ->
            val historyId = if (prefs.autoSaveHistory) {
                app.translationRepository.saveTranslation(
                    sourceText = text,
                    translatedText = result.translatedText,
                    sourceLanguageCode = prefs.sourceLanguageCode,
                    detectedLanguageCode = result.detectedSourceCode,
                    targetLanguageCode = targetCode,
                    mode = mode
                )
            } else {
                null
            }

            if (prefs.autoSpeakTranslation) {
                app.speechController.speak(result.translatedText, targetCode)
            }

            setStage(
                OverlayStage.PopupResult(
                    output = TranslationOutput(
                        originalText = text,
                        translatedText = result.translatedText,
                        detectedSourceCode = result.detectedSourceCode,
                        targetLanguageCode = targetCode,
                        mode = mode,
                        historyId = historyId,
                        isFavorite = false
                    )
                )
            )
        }.onFailure { err ->
            showErrorPopup(err.localizedMessage ?: "Translation failed. Check network or download the offline pack.")
        }
    }

    private fun showErrorPopup(message: String) {
        setStage(OverlayStage.PopupResult(error = message))
    }

    private fun hasAnyCaptureMechanism(): Boolean {
        return ScreenCaptureHolder.hasActiveProjection.value ||
            TapTranslateAccessibilityService.getInstance() != null
    }

    private fun setStage(stage: OverlayStage) {
        currentStage.value = stage
        removeSecondaryView()

        if (stage == OverlayStage.BubbleOnly) {
            bubbleView?.visibility = View.VISIBLE
            return
        }

        val isFullscreen = stage is OverlayStage.TapSelection || stage is OverlayStage.FullScreenResult
        val needsKeyboard = stage is OverlayStage.QuickType

        bubbleView?.visibility = if (isFullscreen) View.GONE else View.VISIBLE

        val flags = when {
            needsKeyboard -> WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            else -> WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }

        val params = WindowManager.LayoutParams(
            if (isFullscreen) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            if (isFullscreen) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (isFullscreen) Gravity.TOP or Gravity.START else Gravity.CENTER
        }

        val view = createComposeView().apply {
            setContent {
                val livePrefs by prefsFlow.collectAsState()
                val liveStage by currentStage.collectAsState()
                val speaking by app.speechController.isSpeaking.collectAsState()

                TapTranslateTheme(themeMode = livePrefs.themeMode) {
                    when (val active = liveStage) {
                        OverlayStage.BubbleOnly -> Unit

                        OverlayStage.QuickMenu -> QuickActionMenuOverlay(
                            onTapArea = { openTapSelection() },
                            onFullScreen = { runFullScreenTranslation() },
                            onQuickType = { setStage(OverlayStage.QuickType) },
                            onOpenApp = {
                                val launch = Intent(this@OverlayTranslationService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                startActivity(launch)
                                setStage(OverlayStage.BubbleOnly)
                            },
                            onCloseBubble = { stopSelfSafely() },
                            onDismissMenu = { setStage(OverlayStage.BubbleOnly) }
                        )

                        OverlayStage.TapSelection -> TapSelectionReticleOverlay(
                            onPointTapped = { x, y -> handleTapAtPoint(x, y) },
                            onRegionDragged = { l, t, r, b -> handleRegionDragged(l, t, r, b) },
                            onCancel = { setStage(OverlayStage.BubbleOnly) }
                        )

                        is OverlayStage.FullScreenResult -> FullScreenTranslatedOverlay(
                            blocks = active.blocks,
                            targetLanguageCode = livePrefs.targetLanguageCode,
                            onBlockClick = { block ->
                                val translated = block.translatedText ?: block.originalText
                                val detected = block.detectedLanguageCode ?: SupportedLanguage.AUTO_CODE
                                setStage(
                                    OverlayStage.PopupResult(
                                        output = TranslationOutput(
                                            originalText = block.originalText,
                                            translatedText = translated,
                                            detectedSourceCode = detected,
                                            targetLanguageCode = livePrefs.targetLanguageCode,
                                            mode = TranslationSourceMode.FULL_SCREEN
                                        )
                                    )
                                )
                            },
                            onClose = { setStage(OverlayStage.BubbleOnly) }
                        )

                        is OverlayStage.PopupResult -> OverlayTranslationPopupCard(
                            output = active.output,
                            errorMessage = active.error,
                            isTranslating = active.loading,
                            isSpeaking = speaking,
                            onCopy = { text -> copyToClipboard(text) },
                            onSpeak = { text, lang -> app.speechController.speak(text, lang) },
                            onToggleFavorite = {
                                val out = active.output ?: return@OverlayTranslationPopupCard
                                lifecycleScope.launch {
                                    val id = out.historyId ?: app.translationRepository.saveTranslation(
                                        sourceText = out.originalText,
                                        translatedText = out.translatedText,
                                        sourceLanguageCode = livePrefs.sourceLanguageCode,
                                        detectedLanguageCode = out.detectedSourceCode,
                                        targetLanguageCode = out.targetLanguageCode,
                                        mode = out.mode
                                    )
                                    val newFav = !out.isFavorite
                                    app.translationRepository.toggleFavorite(id, out.isFavorite)
                                    currentStage.value = active.copy(
                                        output = out.copy(historyId = id, isFavorite = newFav)
                                    )
                                }
                            },
                            onSelectTargetLanguage = { newTargetCode ->
                                val out = active.output ?: return@OverlayTranslationPopupCard
                                lifecycleScope.launch {
                                    app.preferencesRepository.setTargetLanguage(newTargetCode)
                                    isBusyFlow.value = true
                                    translateAndShowPopup(out.originalText, out.mode, newTargetCode)
                                }
                            },
                            onTapAnother = { openTapSelection() },
                            onClose = { setStage(OverlayStage.BubbleOnly) }
                        )

                        OverlayStage.QuickType -> OverlayQuickInputCard(
                            targetLanguageCode = livePrefs.targetLanguageCode,
                            onTranslate = { text ->
                                lifecycleScope.launch {
                                    isBusyFlow.value = true
                                    setStage(OverlayStage.PopupResult(loading = true))
                                    translateAndShowPopup(text, TranslationSourceMode.QUICK_TEXT)
                                }
                            },
                            onClose = { setStage(OverlayStage.BubbleOnly) }
                        )
                    }
                }
            }
        }

        secondaryView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun createComposeView(): ComposeView {
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OverlayTranslationService)
            setViewTreeViewModelStoreOwner(this@OverlayTranslationService)
            setViewTreeSavedStateRegistryOwner(this@OverlayTranslationService)
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("TapTranslate", text))
    }

    private fun removeSecondaryView() {
        secondaryView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        secondaryView = null
    }

    private fun stopSelfSafely() {
        removeSecondaryView()
        bubbleView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        bubbleView = null
        ScreenCaptureHolder.release()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        removeSecondaryView()
        bubbleView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        bubbleView = null
        ScreenCaptureHolder.release()
        _isRunning.value = false
        store.clear()
        super.onDestroy()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    companion object {
        const val ACTION_START_BUBBLE = "com.example.overlay.START_BUBBLE"
        const val ACTION_STOP_SERVICE = "com.example.overlay.STOP_SERVICE"
        const val ACTION_UPDATE_PROJECTION = "com.example.overlay.UPDATE_PROJECTION"
        const val ACTION_PROJECTION_DENIED = "com.example.overlay.PROJECTION_DENIED"
        const val ACTION_TRIGGER_TAP_AREA = "com.example.overlay.TRIGGER_TAP_AREA"
        const val ACTION_TRIGGER_FULL_SCREEN = "com.example.overlay.TRIGGER_FULL_SCREEN"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_PENDING_MODE = "extra_pending_mode"
        const val MODE_TAP_AREA = "tap_area"
        const val MODE_FULL_SCREEN = "full_screen"

        private const val NOTIFICATION_ID = 7001

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun startBubble(context: Context) {
            val intent = Intent(context, OverlayTranslationService::class.java).apply {
                action = ACTION_START_BUBBLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopBubble(context: Context) {
            val intent = Intent(context, OverlayTranslationService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }

        fun notifyProjectionGranted(
            context: Context,
            resultCode: Int,
            data: Intent,
            pendingMode: String? = null
        ) {
            val intent = Intent(context, OverlayTranslationService::class.java).apply {
                action = ACTION_UPDATE_PROJECTION
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
                if (pendingMode != null) {
                    putExtra(EXTRA_PENDING_MODE, pendingMode)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun notifyProjectionDenied(context: Context) {
            val intent = Intent(context, OverlayTranslationService::class.java).apply {
                action = ACTION_PROJECTION_DENIED
            }
            context.startService(intent)
        }
    }
}
