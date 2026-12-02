package com.example.translation

import com.example.data.model.DetectedTextBlock
import com.example.data.model.SupportedLanguage
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class TranslationOutcome(
    val translatedText: String,
    val detectedSourceCode: String
)

class TranslationEngine {

    private val languageIdentifier by lazy {
        LanguageIdentification.getClient(
            LanguageIdentificationOptions.Builder()
                .setConfidenceThreshold(0.35f)
                .build()
        )
    }

    private val remoteModelManager by lazy { RemoteModelManager.getInstance() }

    suspend fun identifyLanguage(text: String): String = withContext(Dispatchers.Default) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext "en"
        val rawCode = runCatching { languageIdentifier.identifyLanguage(trimmed).awaitTask() }
            .getOrDefault("und")

        if (rawCode == "und" || rawCode.isBlank()) {
            guessLanguageFromScript(trimmed)
        } else {
            SupportedLanguage.fromCode(rawCode).code
        }
    }

    suspend fun translateText(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        wifiOnlyDownload: Boolean = false
    ): TranslationOutcome = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return@withContext TranslationOutcome("", targetLanguageCode)
        }

        val resolvedSource = if (sourceLanguageCode == SupportedLanguage.AUTO_CODE) {
            identifyLanguage(cleaned)
        } else {
            sourceLanguageCode
        }

        val sourceLang = SupportedLanguage.fromCode(resolvedSource)
        val targetLang = SupportedLanguage.fromCode(targetLanguageCode)
        val sourceMlKit = sourceLang.mlKitTranslateCode ?: TranslateLanguage.ENGLISH
        val targetMlKit = targetLang.mlKitTranslateCode ?: TranslateLanguage.ENGLISH

        if (sourceMlKit == targetMlKit) {
            return@withContext TranslationOutcome(
                translatedText = cleaned,
                detectedSourceCode = sourceLang.code
            )
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceMlKit)
            .setTargetLanguage(targetMlKit)
            .build()
        val translator = Translation.getClient(options)

        try {
            val conditions = DownloadConditions.Builder().apply {
                if (wifiOnlyDownload) requireWifi()
            }.build()
            translator.downloadModelIfNeeded(conditions).awaitTask()
            val translated = translator.translate(cleaned).awaitTask()
            TranslationOutcome(
                translatedText = translated,
                detectedSourceCode = sourceLang.code
            )
        } finally {
            translator.close()
        }
    }

    suspend fun translateBlocks(
        blocks: List<DetectedTextBlock>,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        wifiOnlyDownload: Boolean = false
    ): List<DetectedTextBlock> = coroutineScope {
        blocks.take(24).map { block ->
            async {
                val outcome = runCatching {
                    translateText(
                        text = block.originalText,
                        sourceLanguageCode = sourceLanguageCode,
                        targetLanguageCode = targetLanguageCode,
                        wifiOnlyDownload = wifiOnlyDownload
                    )
                }.getOrNull()
                block.copy(
                    translatedText = outcome?.translatedText ?: block.originalText,
                    detectedLanguageCode = outcome?.detectedSourceCode
                )
            }
        }.awaitAll()
    }

    suspend fun getDownloadedMlKitCodes(): Set<String> = withContext(Dispatchers.IO) {
        val models = runCatching {
            remoteModelManager.getDownloadedModels(TranslateRemoteModel::class.java).awaitTask()
        }.getOrDefault(emptySet())
        models.map { it.language }.toSet()
    }

    suspend fun downloadLanguageModel(
        mlKitCode: String,
        wifiOnly: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val model = TranslateRemoteModel.Builder(mlKitCode).build()
        val conditions = DownloadConditions.Builder().apply {
            if (wifiOnly) requireWifi()
        }.build()
        runCatching {
            remoteModelManager.download(model, conditions).awaitTask()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteLanguageModel(mlKitCode: String): Boolean = withContext(Dispatchers.IO) {
        val model = TranslateRemoteModel.Builder(mlKitCode).build()
        runCatching {
            remoteModelManager.deleteDownloadedModel(model).awaitTask()
            true
        }.getOrDefault(false)
    }

    private fun guessLanguageFromScript(text: String): String {
        var hiraganaKatakana = 0
        var hangul = 0
        var cjk = 0
        var arabic = 0
        var devanagari = 0
        var thai = 0
        var cyrillic = 0

        for (ch in text) {
            val code = ch.code
            when {
                code in 0x3040..0x30FF -> hiraganaKatakana++
                code in 0xAC00..0xD7AF -> hangul++
                code in 0x4E00..0x9FFF -> cjk++
                code in 0x0600..0x06FF -> arabic++
                code in 0x0900..0x097F -> devanagari++
                code in 0x0E00..0x0E7F -> thai++
                code in 0x0400..0x04FF -> cyrillic++
            }
        }
        return when {
            hiraganaKatakana > 0 -> "ja"
            hangul > 0 -> "ko"
            cjk > 0 -> "zh-Hans"
            arabic > 0 -> "ar"
            devanagari > 0 -> "hi"
            thai > 0 -> "th"
            cyrillic > 0 -> "ru"
            else -> "en"
        }
    }
}
