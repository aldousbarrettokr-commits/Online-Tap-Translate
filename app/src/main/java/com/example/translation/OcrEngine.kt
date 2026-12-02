package com.example.translation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import com.example.data.model.DetectedTextBlock
import com.example.data.model.OcrScript
import com.example.data.model.SupportedLanguage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.UUID
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class OcrEngine(private val context: Context) {

    private val latinRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private val japaneseRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
    }
    private val koreanRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    }
    private val chineseRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }
    private val devanagariRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    suspend fun recognizeFromBitmap(
        bitmap: Bitmap,
        sourceLanguageCode: String = SupportedLanguage.AUTO_CODE
    ): List<DetectedTextBlock> = withContext(Dispatchers.Default) {
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizeInputImage(image, sourceLanguageCode)
    }

    suspend fun recognizeFromUri(
        uri: Uri,
        sourceLanguageCode: String = SupportedLanguage.AUTO_CODE
    ): List<DetectedTextBlock> = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        recognizeInputImage(image, sourceLanguageCode)
    }

    private suspend fun recognizeInputImage(
        image: InputImage,
        sourceLanguageCode: String
    ): List<DetectedTextBlock> = coroutineScope {
        val lang = SupportedLanguage.fromCode(sourceLanguageCode)
        if (!lang.isAuto) {
            val recognizer = when (lang.ocrScript) {
                OcrScript.JAPANESE -> japaneseRecognizer
                OcrScript.KOREAN -> koreanRecognizer
                OcrScript.CHINESE -> chineseRecognizer
                OcrScript.DEVANAGARI -> devanagariRecognizer
                OcrScript.LATIN -> latinRecognizer
            }
            val result = recognizer.process(image).awaitTask()
            return@coroutineScope extractBlocks(result)
        }

        // Auto mode: run Latin recognizer first and CJK in parallel, then merge deduplicated blocks
        val latinDeferred = async { runCatching { latinRecognizer.process(image).awaitTask() }.getOrNull() }
        val jaDeferred = async { runCatching { japaneseRecognizer.process(image).awaitTask() }.getOrNull() }
        val koDeferred = async { runCatching { koreanRecognizer.process(image).awaitTask() }.getOrNull() }
        val zhDeferred = async { runCatching { chineseRecognizer.process(image).awaitTask() }.getOrNull() }

        val latinBlocks = latinDeferred.await()?.let(::extractBlocks).orEmpty()
        val jaBlocks = jaDeferred.await()?.let(::extractBlocks).orEmpty()
            .filter { containsScript(it.originalText, OcrScript.JAPANESE) }
        val koBlocks = koDeferred.await()?.let(::extractBlocks).orEmpty()
            .filter { containsScript(it.originalText, OcrScript.KOREAN) }
        val zhBlocks = zhDeferred.await()?.let(::extractBlocks).orEmpty()
            .filter { containsScript(it.originalText, OcrScript.CHINESE) }

        mergeBlocks(latinBlocks + jaBlocks + koBlocks + zhBlocks)
    }

    private fun extractBlocks(visionText: Text): List<DetectedTextBlock> {
        return visionText.textBlocks.mapNotNull { block ->
            val cleaned = block.text.trim()
            val rect = block.boundingBox ?: return@mapNotNull null
            if (cleaned.isEmpty()) return@mapNotNull null
            DetectedTextBlock(
                id = UUID.randomUUID().toString(),
                originalText = cleaned,
                boundingBox = Rect(rect)
            )
        }
    }

    private fun mergeBlocks(candidates: List<DetectedTextBlock>): List<DetectedTextBlock> {
        val merged = mutableListOf<DetectedTextBlock>()
        for (candidate in candidates) {
            val duplicate = merged.any { existing ->
                val intersection = Rect()
                if (intersection.setIntersect(existing.boundingBox, candidate.boundingBox)) {
                    val interArea = intersection.width() * intersection.height()
                    val minArea = minOf(
                        existing.boundingBox.width() * existing.boundingBox.height(),
                        candidate.boundingBox.width() * candidate.boundingBox.height()
                    ).coerceAtLeast(1)
                    interArea.toFloat() / minArea.toFloat() > 0.55f
                } else {
                    false
                }
            }
            if (!duplicate) {
                merged.add(candidate)
            }
        }
        return merged.sortedWith(compareBy({ it.boundingBox.top }, { it.boundingBox.left }))
    }

    private fun containsScript(text: String, script: OcrScript): Boolean {
        return text.any { ch ->
            val code = ch.code
            when (script) {
                OcrScript.JAPANESE -> code in 0x3040..0x30FF || code in 0x4E00..0x9FFF
                OcrScript.KOREAN -> code in 0xAC00..0xD7AF || code in 0x1100..0x11FF
                OcrScript.CHINESE -> code in 0x4E00..0x9FFF
                OcrScript.DEVANAGARI -> code in 0x0900..0x097F
                OcrScript.LATIN -> ch.isLetter()
            }
        }
    }

    fun findBestBlockAtPoint(
        blocks: List<DetectedTextBlock>,
        x: Int,
        y: Int,
        paddingPx: Int = 36
    ): DetectedTextBlock? {
        if (blocks.isEmpty()) return null
        val direct = blocks.firstOrNull { block ->
            val expanded = Rect(
                block.boundingBox.left - paddingPx,
                block.boundingBox.top - paddingPx,
                block.boundingBox.right + paddingPx,
                block.boundingBox.bottom + paddingPx
            )
            expanded.contains(x, y)
        }
        if (direct != null) return direct

        return blocks.minByOrNull { block ->
            hypot(
                (block.boundingBox.centerX() - x).toDouble(),
                (block.boundingBox.centerY() - y).toDouble()
            )
        }?.takeIf { nearest ->
            hypot(
                (nearest.boundingBox.centerX() - x).toDouble(),
                (nearest.boundingBox.centerY() - y).toDouble()
            ) <= 220.0
        }
    }
}
