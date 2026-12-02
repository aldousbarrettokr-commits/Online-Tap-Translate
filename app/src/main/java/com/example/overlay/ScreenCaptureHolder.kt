package com.example.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object ScreenCaptureHolder {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var currentWidth = 0
    private var currentHeight = 0
    private var currentDensity = DisplayMetrics.DENSITY_DEFAULT
    private val captureMutex = Mutex()

    private val _hasActiveProjection = MutableStateFlow(false)
    val hasActiveProjection: StateFlow<Boolean> = _hasActiveProjection.asStateFlow()

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            release()
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0) {
                currentWidth = width
                currentHeight = height
                virtualDisplay?.resize(width, height, currentDensity)
            }
        }
    }

    fun startProjection(context: Context, resultCode: Int, data: Intent): Boolean {
        release()
        val manager = context.getSystemService(MediaProjectionManager::class.java) ?: return false
        val projection = runCatching { manager.getMediaProjection(resultCode, data) }.getOrNull()
            ?: return false

        val metrics = resolveDisplayMetrics(context)
        currentWidth = metrics.first
        currentHeight = metrics.second
        currentDensity = metrics.third

        projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        val display = runCatching {
            projection.createVirtualDisplay(
                "TapTranslateCapture",
                currentWidth,
                currentHeight,
                currentDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                null,
                null,
                null
            )
        }.getOrNull()

        if (display == null) {
            projection.unregisterCallback(projectionCallback)
            projection.stop()
            return false
        }

        mediaProjection = projection
        virtualDisplay = display
        _hasActiveProjection.value = true
        return true
    }

    suspend fun captureSingleFrame(context: Context): Bitmap? = captureMutex.withLock {
        val display = virtualDisplay ?: return@withLock null
        if (mediaProjection == null) return@withLock null

        val metrics = resolveDisplayMetrics(context)
        val width = metrics.first.coerceAtLeast(1)
        val height = metrics.second.coerceAtLeast(1)
        val density = metrics.third

        if (width != currentWidth || height != currentHeight) {
            currentWidth = width
            currentHeight = height
            currentDensity = density
            display.resize(width, height, density)
        }

        return@withLock withContext(Dispatchers.Default) {
            val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            try {
                display.surface = imageReader.surface
                var capturedBitmap: Bitmap? = null

                for (attempt in 0 until 12) {
                    delay(45)
                    val image = imageReader.acquireLatestImage()
                    if (image != null) {
                        try {
                            val plane = image.planes[0]
                            val buffer = plane.buffer
                            val pixelStride = plane.pixelStride
                            val rowStride = plane.rowStride
                            val rowPadding = rowStride - pixelStride * width
                            val paddedWidth = width + rowPadding / pixelStride
                            val rawBitmap = Bitmap.createBitmap(
                                paddedWidth,
                                height,
                                Bitmap.Config.ARGB_8888
                            )
                            rawBitmap.copyPixelsFromBuffer(buffer)
                            capturedBitmap = if (paddedWidth != width) {
                                Bitmap.createBitmap(rawBitmap, 0, 0, width, height).also {
                                    rawBitmap.recycle()
                                }
                            } else {
                                rawBitmap
                            }
                        } finally {
                            image.close()
                        }
                        if (capturedBitmap != null) break
                    }
                }
                capturedBitmap
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { display.surface = null }
                runCatching { imageReader.close() }
            }
        }
    }

    fun release() {
        runCatching { virtualDisplay?.surface = null }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        _hasActiveProjection.value = false
    }

    private fun resolveDisplayMetrics(context: Context): Triple<Int, Int, Int> {
        val windowManager = context.getSystemService(WindowManager::class.java)
        val density = context.resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            Triple(bounds.width().coerceAtLeast(1), bounds.height().coerceAtLeast(1), density)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            Triple(dm.widthPixels.coerceAtLeast(1), dm.heightPixels.coerceAtLeast(1), dm.densityDpi)
        }
    }
}
