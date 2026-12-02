package com.example.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class BubbleSize(val label: String, val diameterDp: Int) {
    COMPACT("Compact", 48),
    STANDARD("Standard", 58),
    LARGE("Large", 68)
}

enum class BubbleTapAction(val label: String, val description: String) {
    QUICK_MENU("Quick Action Menu", "Choose tap-area, full-screen, or quick input"),
    TAP_REGION("Instant Tap-to-Translate", "Immediately start selecting screen text"),
    FULL_SCREEN("Full-Screen Translate", "Translate all visible text blocks at once")
}

data class UserPreferences(
    val sourceLanguageCode: String = SupportedLanguage.AUTO_CODE,
    val targetLanguageCode: String = "en",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val bubbleOpacity: Float = 0.92f,
    val bubbleSize: BubbleSize = BubbleSize.STANDARD,
    val bubbleSnapToEdge: Boolean = true,
    val bubbleTapAction: BubbleTapAction = BubbleTapAction.QUICK_MENU,
    val bubblePositionX: Int = 24,
    val bubblePositionY: Int = 340,
    val autoSaveHistory: Boolean = true,
    val wifiOnlyModelDownload: Boolean = false,
    val autoSpeakTranslation: Boolean = false
)
