package com.example.data.model

import com.google.mlkit.nl.translate.TranslateLanguage

enum class OcrScript {
    LATIN,
    JAPANESE,
    KOREAN,
    CHINESE,
    DEVANAGARI
}

data class SupportedLanguage(
    val code: String,
    val mlKitTranslateCode: String?,
    val displayName: String,
    val nativeName: String,
    val shortBadge: String,
    val bcp47Locale: String,
    val ocrScript: OcrScript = OcrScript.LATIN,
    val isTraditionalChinese: Boolean = false
) {
    val isAuto: Boolean get() = code == AUTO_CODE

    companion object {
        const val AUTO_CODE = "auto"

        val AUTO = SupportedLanguage(
            code = AUTO_CODE,
            mlKitTranslateCode = null,
            displayName = "Auto-Detect",
            nativeName = "Detect language",
            shortBadge = "AUTO",
            bcp47Locale = "en-US"
        )

        val ALL: List<SupportedLanguage> = listOf(
            SupportedLanguage(
                code = "en",
                mlKitTranslateCode = TranslateLanguage.ENGLISH,
                displayName = "English",
                nativeName = "English",
                shortBadge = "EN",
                bcp47Locale = "en-US"
            ),
            SupportedLanguage(
                code = "tl",
                mlKitTranslateCode = TranslateLanguage.TAGALOG,
                displayName = "Filipino",
                nativeName = "Filipino / Tagalog",
                shortBadge = "FIL",
                bcp47Locale = "fil-PH"
            ),
            SupportedLanguage(
                code = "ja",
                mlKitTranslateCode = TranslateLanguage.JAPANESE,
                displayName = "Japanese",
                nativeName = "日本語",
                shortBadge = "JA",
                bcp47Locale = "ja-JP",
                ocrScript = OcrScript.JAPANESE
            ),
            SupportedLanguage(
                code = "ko",
                mlKitTranslateCode = TranslateLanguage.KOREAN,
                displayName = "Korean",
                nativeName = "한국어",
                shortBadge = "KO",
                bcp47Locale = "ko-KR",
                ocrScript = OcrScript.KOREAN
            ),
            SupportedLanguage(
                code = "zh-Hans",
                mlKitTranslateCode = TranslateLanguage.CHINESE,
                displayName = "Chinese (Simplified)",
                nativeName = "简体中文",
                shortBadge = "ZH-S",
                bcp47Locale = "zh-CN",
                ocrScript = OcrScript.CHINESE
            ),
            SupportedLanguage(
                code = "zh-Hant",
                mlKitTranslateCode = TranslateLanguage.CHINESE,
                displayName = "Chinese (Traditional)",
                nativeName = "繁體中文",
                shortBadge = "ZH-T",
                bcp47Locale = "zh-TW",
                ocrScript = OcrScript.CHINESE,
                isTraditionalChinese = true
            ),
            SupportedLanguage(
                code = "es",
                mlKitTranslateCode = TranslateLanguage.SPANISH,
                displayName = "Spanish",
                nativeName = "Español",
                shortBadge = "ES",
                bcp47Locale = "es-ES"
            ),
            SupportedLanguage(
                code = "fr",
                mlKitTranslateCode = TranslateLanguage.FRENCH,
                displayName = "French",
                nativeName = "Français",
                shortBadge = "FR",
                bcp47Locale = "fr-FR"
            ),
            SupportedLanguage(
                code = "de",
                mlKitTranslateCode = TranslateLanguage.GERMAN,
                displayName = "German",
                nativeName = "Deutsch",
                shortBadge = "DE",
                bcp47Locale = "de-DE"
            ),
            SupportedLanguage(
                code = "ar",
                mlKitTranslateCode = TranslateLanguage.ARABIC,
                displayName = "Arabic",
                nativeName = "العربية",
                shortBadge = "AR",
                bcp47Locale = "ar-SA"
            ),
            SupportedLanguage(
                code = "hi",
                mlKitTranslateCode = TranslateLanguage.HINDI,
                displayName = "Hindi",
                nativeName = "हिन्दी",
                shortBadge = "HI",
                bcp47Locale = "hi-IN",
                ocrScript = OcrScript.DEVANAGARI
            ),
            SupportedLanguage(
                code = "id",
                mlKitTranslateCode = TranslateLanguage.INDONESIAN,
                displayName = "Indonesian",
                nativeName = "Bahasa Indonesia",
                shortBadge = "ID",
                bcp47Locale = "id-ID"
            ),
            SupportedLanguage(
                code = "ms",
                mlKitTranslateCode = TranslateLanguage.MALAY,
                displayName = "Malay",
                nativeName = "Bahasa Melayu",
                shortBadge = "MS",
                bcp47Locale = "ms-MY"
            ),
            SupportedLanguage(
                code = "vi",
                mlKitTranslateCode = TranslateLanguage.VIETNAMESE,
                displayName = "Vietnamese",
                nativeName = "Tiếng Việt",
                shortBadge = "VI",
                bcp47Locale = "vi-VN"
            ),
            SupportedLanguage(
                code = "th",
                mlKitTranslateCode = TranslateLanguage.THAI,
                displayName = "Thai",
                nativeName = "ไทย",
                shortBadge = "TH",
                bcp47Locale = "th-TH"
            ),
            SupportedLanguage(
                code = "pt",
                mlKitTranslateCode = TranslateLanguage.PORTUGUESE,
                displayName = "Portuguese",
                nativeName = "Português",
                shortBadge = "PT",
                bcp47Locale = "pt-BR"
            ),
            SupportedLanguage(
                code = "it",
                mlKitTranslateCode = TranslateLanguage.ITALIAN,
                displayName = "Italian",
                nativeName = "Italiano",
                shortBadge = "IT",
                bcp47Locale = "it-IT"
            ),
            SupportedLanguage(
                code = "ru",
                mlKitTranslateCode = TranslateLanguage.RUSSIAN,
                displayName = "Russian",
                nativeName = "Русский",
                shortBadge = "RU",
                bcp47Locale = "ru-RU"
            ),
            SupportedLanguage(
                code = "nl",
                mlKitTranslateCode = TranslateLanguage.DUTCH,
                displayName = "Dutch",
                nativeName = "Nederlands",
                shortBadge = "NL",
                bcp47Locale = "nl-NL"
            ),
            SupportedLanguage(
                code = "tr",
                mlKitTranslateCode = TranslateLanguage.TURKISH,
                displayName = "Turkish",
                nativeName = "Türkçe",
                shortBadge = "TR",
                bcp47Locale = "tr-TR"
            ),
            SupportedLanguage(
                code = "pl",
                mlKitTranslateCode = TranslateLanguage.POLISH,
                displayName = "Polish",
                nativeName = "Polski",
                shortBadge = "PL",
                bcp47Locale = "pl-PL"
            ),
            SupportedLanguage(
                code = "uk",
                mlKitTranslateCode = TranslateLanguage.UKRAINIAN,
                displayName = "Ukrainian",
                nativeName = "Українська",
                shortBadge = "UK",
                bcp47Locale = "uk-UA"
            )
        )

        val SOURCE_OPTIONS: List<SupportedLanguage> = listOf(AUTO) + ALL

        fun fromCode(code: String?): SupportedLanguage {
            if (code == null || code == AUTO_CODE) return AUTO
            if (code == "zh" || code == "zh-CN") return ALL.first { it.code == "zh-Hans" }
            if (code == "zh-TW" || code == "zh-HK") return ALL.first { it.code == "zh-Hant" }
            if (code == "fil") return ALL.first { it.code == "tl" }
            return ALL.firstOrNull {
                it.code.equals(code, ignoreCase = true) ||
                    it.mlKitTranslateCode.equals(code, ignoreCase = true)
            } ?: ALL.first()
        }
    }
}
