package com.example.data.model

import android.graphics.Rect

enum class TranslationSourceMode(val label: String) {
    SCREEN_TAP("Tap Screen"),
    FULL_SCREEN("Full Screen"),
    VOICE("Voice"),
    IMAGE("Image OCR"),
    QUICK_TEXT("Quick Text")
}

data class DetectedTextBlock(
    val id: String,
    val originalText: String,
    val boundingBox: Rect,
    val translatedText: String? = null,
    val detectedLanguageCode: String? = null
)

data class TranslationOutput(
    val originalText: String,
    val translatedText: String,
    val detectedSourceCode: String,
    val targetLanguageCode: String,
    val mode: TranslationSourceMode,
    val historyId: Long? = null,
    val isFavorite: Boolean = false
)

enum class OfflineModelStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED
}
