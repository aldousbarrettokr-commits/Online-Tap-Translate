package com.example

import android.content.Context
import android.graphics.Rect
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DetectedTextBlock
import com.example.data.model.SupportedLanguage
import com.example.translation.OcrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches TapTranslate`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TapTranslate", appName)
    }

    @Test
    fun `supported language resolves Filipino and Chinese variants`() {
        assertEquals("tl", SupportedLanguage.fromCode("fil").code)
        assertEquals("zh-Hans", SupportedLanguage.fromCode("zh-CN").code)
        assertEquals("zh-Hant", SupportedLanguage.fromCode("zh-TW").code)
        assertEquals("auto", SupportedLanguage.fromCode(null).code)
    }

    @Test
    fun `ocr block tap matching selects tapped region`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ocrEngine = OcrEngine(context)
        val blocks = listOf(
            DetectedTextBlock("1", "Konnichiwa", Rect(100, 100, 320, 160)),
            DetectedTextBlock("2", "Arigatou", Rect(100, 500, 320, 560))
        )

        val tappedFirst = ocrEngine.findBestBlockAtPoint(blocks, 200, 130)
        assertNotNull(tappedFirst)
        assertEquals("Konnichiwa", tappedFirst?.originalText)

        val tappedFarAway = ocrEngine.findBestBlockAtPoint(blocks, 900, 1400)
        assertNull(tappedFarAway)
    }
}
