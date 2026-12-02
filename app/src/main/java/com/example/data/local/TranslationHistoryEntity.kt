package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "translation_history")
data class TranslationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguageCode: String,
    val detectedLanguageCode: String,
    val targetLanguageCode: String,
    val sourceMode: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
