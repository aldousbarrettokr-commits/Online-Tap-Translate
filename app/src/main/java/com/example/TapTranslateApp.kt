package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.PreferencesRepository
import com.example.data.local.TapTranslateDatabase
import com.example.data.local.TranslationRepository
import com.example.translation.OcrEngine
import com.example.translation.SpeechController
import com.example.translation.TranslationEngine

class TapTranslateApp : Application() {

    lateinit var database: TapTranslateDatabase
        private set
    lateinit var translationRepository: TranslationRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var ocrEngine: OcrEngine
        private set
    lateinit var translationEngine: TranslationEngine
        private set
    lateinit var speechController: SpeechController
        private set

    override fun onCreate() {
        super.onCreate()
        database = TapTranslateDatabase.getInstance(this)
        translationRepository = TranslationRepository(database.translationHistoryDao())
        preferencesRepository = PreferencesRepository(this)
        ocrEngine = OcrEngine(this)
        translationEngine = TranslationEngine()
        speechController = SpeechController(this)
        createOverlayNotificationChannel()
    }

    private fun createOverlayNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_OVERLAY_SERVICE,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_OVERLAY_SERVICE = "tap_translate_overlay_channel"
    }
}
