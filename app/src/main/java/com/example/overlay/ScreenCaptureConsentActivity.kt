package com.example.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class ScreenCaptureConsentActivity : ComponentActivity() {

    private var pendingMode: String? = null

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            OverlayTranslationService.notifyProjectionGranted(
                context = this,
                resultCode = result.resultCode,
                data = result.data!!,
                pendingMode = pendingMode
            )
        } else {
            OverlayTranslationService.notifyProjectionDenied(this)
        }
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingMode = intent.getStringExtra(EXTRA_PENDING_MODE)
        val manager = getSystemService(MediaProjectionManager::class.java)
        projectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    companion object {
        private const val EXTRA_PENDING_MODE = "extra_pending_mode"

        fun createIntent(context: Context, pendingMode: String? = null): Intent {
            return Intent(context, ScreenCaptureConsentActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                if (pendingMode != null) {
                    putExtra(EXTRA_PENDING_MODE, pendingMode)
                }
            }
        }
    }
}
