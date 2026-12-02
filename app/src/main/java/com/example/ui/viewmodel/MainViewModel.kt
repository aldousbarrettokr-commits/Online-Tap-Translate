package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TapTranslateApp
import com.example.accessibility.TapTranslateAccessibilityService
import com.example.data.local.TranslationHistoryEntity
import com.example.data.model.BubbleSize
import com.example.data.model.BubbleTapAction
import com.example.data.model.DetectedTextBlock
import com.example.data.model.OfflineModelStatus
import com.example.data.model.SupportedLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationOutput
import com.example.data.model.TranslationSourceMode
import com.example.data.model.UserPreferences
import com.example.overlay.OverlayTranslationService
import com.example.overlay.ScreenCaptureHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val projectionActive: Boolean = false,
    val accessibilityEnabled: Boolean = false
)

data class ImageTranslationState(
    val imageUri: Uri? = null,
    val isProcessing: Boolean = false,
    val blocks: List<DetectedTextBlock> = emptyList(),
    val combinedOriginal: String = "",
    val combinedTranslated: String = "",
    val detectedSourceCode: String = SupportedLanguage.AUTO_CODE,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TapTranslateApp
    private val prefsRepo = app.preferencesRepository
    private val translationRepo = app.translationRepository
    private val ocrEngine = app.ocrEngine
    private val translationEngine = app.translationEngine
    val speechController = app.speechController

    val preferences: StateFlow<UserPreferences> = prefsRepo.userPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val recentTranslations: StateFlow<List<TranslationHistoryEntity>> =
        translationRepo.recentHistory(5)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    val filteredHistory: StateFlow<List<TranslationHistoryEntity>> = combine(
        translationRepo.allHistory,
        _historySearchQuery,
        _favoritesOnly
    ) { all, query, favOnly ->
        val trimmed = query.trim()
        all.filter { item ->
            val matchesFav = !favOnly || item.isFavorite
            val matchesQuery = trimmed.isEmpty() ||
                item.sourceText.contains(trimmed, ignoreCase = true) ||
                item.translatedText.contains(trimmed, ignoreCase = true)
            matchesFav && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isBubbleRunning: StateFlow<Boolean> = OverlayTranslationService.isRunning
    val isSpeaking: StateFlow<Boolean> = speechController.isSpeaking
    val isListening: StateFlow<Boolean> = speechController.isListening
    val liveRecognizedSpeech: StateFlow<String> = speechController.recognizedText
    val speechError: StateFlow<String?> = speechController.speechError

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _quickTranslationOutput = MutableStateFlow<TranslationOutput?>(null)
    val quickTranslationOutput: StateFlow<TranslationOutput?> = _quickTranslationOutput.asStateFlow()

    private val _isQuickTranslating = MutableStateFlow(false)
    val isQuickTranslating: StateFlow<Boolean> = _isQuickTranslating.asStateFlow()

    private val _quickError = MutableStateFlow<String?>(null)
    val quickError: StateFlow<String?> = _quickError.asStateFlow()

    private val _imageTranslationState = MutableStateFlow(ImageTranslationState())
    val imageTranslationState: StateFlow<ImageTranslationState> = _imageTranslationState.asStateFlow()

    private val _offlineModels = MutableStateFlow<Map<String, OfflineModelStatus>>(emptyMap())
    val offlineModels: StateFlow<Map<String, OfflineModelStatus>> = _offlineModels.asStateFlow()

    init {
        refreshPermissions(application)
        refreshOfflineModels()
    }

    fun refreshPermissions(context: Context) {
        val overlayGranted = Settings.canDrawOverlays(context)
        val projectionActive = ScreenCaptureHolder.hasActiveProjection.value
        val accessibilityConnected = TapTranslateAccessibilityService.isConnected.value
        _permissionStatus.value = PermissionStatus(
            overlayGranted = overlayGranted,
            projectionActive = projectionActive,
            accessibilityEnabled = accessibilityConnected
        )
    }

    fun refreshOfflineModels() {
        viewModelScope.launch {
            val downloaded = translationEngine.getDownloadedMlKitCodes()
            val updated = mutableMapOf<String, OfflineModelStatus>()
            SupportedLanguage.ALL.forEach { lang ->
                val mlCode = lang.mlKitTranslateCode
                if (mlCode != null) {
                    val current = _offlineModels.value[mlCode]
                    updated[mlCode] = when {
                        downloaded.contains(mlCode) -> OfflineModelStatus.DOWNLOADED
                        current == OfflineModelStatus.DOWNLOADING -> OfflineModelStatus.DOWNLOADING
                        else -> OfflineModelStatus.NOT_DOWNLOADED
                    }
                }
            }
            _offlineModels.value = updated
        }
    }

    fun downloadOfflineModel(mlKitCode: String) {
        viewModelScope.launch {
            _offlineModels.value = _offlineModels.value + (mlKitCode to OfflineModelStatus.DOWNLOADING)
            val success = translationEngine.downloadLanguageModel(
                mlKitCode = mlKitCode,
                wifiOnly = preferences.value.wifiOnlyModelDownload
            )
            _offlineModels.value = _offlineModels.value + (
                mlKitCode to if (success) OfflineModelStatus.DOWNLOADED else OfflineModelStatus.NOT_DOWNLOADED
                )
        }
    }

    fun deleteOfflineModel(mlKitCode: String) {
        viewModelScope.launch {
            translationEngine.deleteLanguageModel(mlKitCode)
            refreshOfflineModels()
        }
    }

    fun setSourceLanguage(code: String) {
        viewModelScope.launch { prefsRepo.setSourceLanguage(code) }
    }

    fun setTargetLanguage(code: String) {
        viewModelScope.launch { prefsRepo.setTargetLanguage(code) }
    }

    fun swapLanguages() {
        viewModelScope.launch {
            val prefs = preferences.value
            prefsRepo.swapLanguages(prefs.sourceLanguageCode, prefs.targetLanguageCode)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setBubbleOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setBubbleOpacity(opacity) }
    }

    fun setBubbleSize(size: BubbleSize) {
        viewModelScope.launch { prefsRepo.setBubbleSize(size) }
    }

    fun setBubbleSnapToEdge(snap: Boolean) {
        viewModelScope.launch { prefsRepo.setBubbleSnapToEdge(snap) }
    }

    fun setBubbleTapAction(action: BubbleTapAction) {
        viewModelScope.launch { prefsRepo.setBubbleTapAction(action) }
    }

    fun setAutoSaveHistory(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSaveHistory(enabled) }
    }

    fun setWifiOnlyModelDownload(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWifiOnlyModelDownload(enabled) }
    }

    fun setAutoSpeakTranslation(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSpeakTranslation(enabled) }
    }

    fun translateQuickText(text: String, mode: TranslationSourceMode = TranslationSourceMode.QUICK_TEXT) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        viewModelScope.launch {
            _isQuickTranslating.value = true
            _quickError.value = null
            val prefs = preferences.value
            val result = runCatching {
                translationEngine.translateText(
                    text = cleaned,
                    sourceLanguageCode = prefs.sourceLanguageCode,
                    targetLanguageCode = prefs.targetLanguageCode,
                    wifiOnlyDownload = prefs.wifiOnlyModelDownload
                )
            }
            _isQuickTranslating.value = false

            result.onSuccess { outcome ->
                val historyId = if (prefs.autoSaveHistory) {
                    translationRepo.saveTranslation(
                        sourceText = cleaned,
                        translatedText = outcome.translatedText,
                        sourceLanguageCode = prefs.sourceLanguageCode,
                        detectedLanguageCode = outcome.detectedSourceCode,
                        targetLanguageCode = prefs.targetLanguageCode,
                        mode = mode
                    )
                } else {
                    null
                }
                _quickTranslationOutput.value = TranslationOutput(
                    originalText = cleaned,
                    translatedText = outcome.translatedText,
                    detectedSourceCode = outcome.detectedSourceCode,
                    targetLanguageCode = prefs.targetLanguageCode,
                    mode = mode,
                    historyId = historyId,
                    isFavorite = false
                )
                if (prefs.autoSpeakTranslation) {
                    speechController.speak(outcome.translatedText, prefs.targetLanguageCode)
                }
                refreshOfflineModels()
            }.onFailure { err ->
                _quickError.value = err.localizedMessage ?: "Translation failed."
            }
        }
    }

    fun clearQuickResult() {
        _quickTranslationOutput.value = null
        _quickError.value = null
    }

    fun toggleQuickFavorite() {
        val output = _quickTranslationOutput.value ?: return
        viewModelScope.launch {
            val prefs = preferences.value
            val id = output.historyId ?: translationRepo.saveTranslation(
                sourceText = output.originalText,
                translatedText = output.translatedText,
                sourceLanguageCode = prefs.sourceLanguageCode,
                detectedLanguageCode = output.detectedSourceCode,
                targetLanguageCode = output.targetLanguageCode,
                mode = output.mode
            )
            val newFav = !output.isFavorite
            translationRepo.toggleFavorite(id, output.isFavorite)
            _quickTranslationOutput.value = output.copy(historyId = id, isFavorite = newFav)
        }
    }

    fun startVoiceTranslation() {
        speechController.startListening(preferences.value.sourceLanguageCode) { spokenText ->
            translateQuickText(spokenText, TranslationSourceMode.VOICE)
        }
    }

    fun stopVoiceTranslation() {
        speechController.stopListening()
    }

    fun translateImageUri(uri: Uri) {
        viewModelScope.launch {
            _imageTranslationState.value = ImageTranslationState(imageUri = uri, isProcessing = true)
            val prefs = preferences.value
            val blocksResult = runCatching {
                ocrEngine.recognizeFromUri(uri, prefs.sourceLanguageCode)
            }

            blocksResult.onFailure { err ->
                _imageTranslationState.value = ImageTranslationState(
                    imageUri = uri,
                    isProcessing = false,
                    error = err.localizedMessage ?: "Could not scan image text."
                )
                return@launch
            }

            val blocks = blocksResult.getOrDefault(emptyList())
            if (blocks.isEmpty()) {
                _imageTranslationState.value = ImageTranslationState(
                    imageUri = uri,
                    isProcessing = false,
                    error = "No readable text found in this image."
                )
                return@launch
            }

            val translatedBlocks = translationEngine.translateBlocks(
                blocks = blocks,
                sourceLanguageCode = prefs.sourceLanguageCode,
                targetLanguageCode = prefs.targetLanguageCode,
                wifiOnlyDownload = prefs.wifiOnlyModelDownload
            )

            val combinedOriginal = translatedBlocks.joinToString("\n") { it.originalText }
            val combinedTranslated = translatedBlocks.joinToString("\n") { it.translatedText ?: it.originalText }
            val detected = translatedBlocks.firstNotNullOfOrNull { it.detectedLanguageCode }
                ?: SupportedLanguage.AUTO_CODE

            if (prefs.autoSaveHistory && combinedOriginal.isNotBlank()) {
                translationRepo.saveTranslation(
                    sourceText = combinedOriginal,
                    translatedText = combinedTranslated,
                    sourceLanguageCode = prefs.sourceLanguageCode,
                    detectedLanguageCode = detected,
                    targetLanguageCode = prefs.targetLanguageCode,
                    mode = TranslationSourceMode.IMAGE
                )
            }

            _imageTranslationState.value = ImageTranslationState(
                imageUri = uri,
                isProcessing = false,
                blocks = translatedBlocks,
                combinedOriginal = combinedOriginal,
                combinedTranslated = combinedTranslated,
                detectedSourceCode = detected
            )
            refreshOfflineModels()
        }
    }

    fun clearImageTranslation() {
        _imageTranslationState.value = ImageTranslationState()
    }

    fun speak(text: String, languageCode: String) {
        speechController.speak(text, languageCode)
    }

    fun setHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    fun setFavoritesOnly(favoritesOnly: Boolean) {
        _favoritesOnly.value = favoritesOnly
    }

    fun toggleHistoryFavorite(item: TranslationHistoryEntity) {
        viewModelScope.launch {
            translationRepo.toggleFavorite(item.id, item.isFavorite)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            translationRepo.deleteById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            translationRepo.clearAll()
        }
    }
}
