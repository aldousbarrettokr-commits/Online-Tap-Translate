package com.example.data.local

import com.example.data.model.TranslationSourceMode
import kotlinx.coroutines.flow.Flow

class TranslationRepository(private val dao: TranslationHistoryDao) {

    val allHistory: Flow<List<TranslationHistoryEntity>> = dao.observeAll()

    val favoriteHistory: Flow<List<TranslationHistoryEntity>> = dao.observeFavorites()

    fun recentHistory(limit: Int = 5): Flow<List<TranslationHistoryEntity>> = dao.observeRecent(limit)

    fun searchHistory(query: String): Flow<List<TranslationHistoryEntity>> {
        return if (query.isBlank()) dao.observeAll() else dao.searchAll(query.trim())
    }

    suspend fun saveTranslation(
        sourceText: String,
        translatedText: String,
        sourceLanguageCode: String,
        detectedLanguageCode: String,
        targetLanguageCode: String,
        mode: TranslationSourceMode
    ): Long {
        return dao.insert(
            TranslationHistoryEntity(
                sourceText = sourceText,
                translatedText = translatedText,
                sourceLanguageCode = sourceLanguageCode,
                detectedLanguageCode = detectedLanguageCode,
                targetLanguageCode = targetLanguageCode,
                sourceMode = mode.name
            )
        )
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) {
        dao.updateFavorite(id, !currentFavorite)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
