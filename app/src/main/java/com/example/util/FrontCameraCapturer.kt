package com.example.util

import android.content.Context
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class FrontCameraCapturer(context: Context) {
    private val appContext = context.applicationContext
    private var ioExecutor: ExecutorService? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null

    @Volatile
    private var isCapturing: Boolean = false

    private fun ensureExecutor(): ExecutorService {
        val current = ioExecutor
        if (current != null && !current.isShutdown) return current
        return Executors.newSingleThreadExecutor().also { ioExecutor = it }
    }

    fun bind(
        lifecycleOwner: LifecycleOwner,
        onAvailabilityChanged: (Boolean) -> Unit = {},
    ) {
        ensureExecutor()
        val providerFuture = ProcessCameraProvider.getInstance(appContext)
        providerFuture.addListener(
            {
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        else -> null
                    }

                    if (selector == null) {
                        onAvailabilityChanged(false)
                        return@addListener
                    }

                    // Prefer UHD 4K (3840x2160) or highest resolution supported by the sensor.
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                TARGET_4K_SIZE,
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        )
                        .build()

                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setJpegQuality(MAX_JPEG_QUALITY)
                        .setResolutionSelector(resolutionSelector)
                        .build()

                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, capture)
                    imageCapture = capture
                    onAvailabilityChanged(true)
                } catch (t: Throwable) {
                    Log.w(TAG, "Unable to bind CameraX ImageCapture", t)
                    onAvailabilityChanged(false)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun captureToFile(
        outputFile: File,
        onSaved: (File) -> Unit,
        onError: (Throwable) -> Unit = {},
    ) {
        val capture = imageCapture
        if (capture == null || isCapturing) {
            return
        }
        isCapturing = true
        val executor = ensureExecutor()
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    ContextCompat.getMainExecutor(appContext).execute {
                        onSaved(outputFile)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    Log.w(TAG, "Failed to capture intruder photo", exception)
                    runCatching { if (outputFile.exists()) outputFile.delete() }
                    ContextCompat.getMainExecutor(appContext).execute {
                        onError(exception)
                    }
                }
            },
        )
    }

    fun unbind() {
        runCatching { cameraProvider?.unbindAll() }
        imageCapture = null
    }

    fun release() {
        unbind()
        cameraProvider = null
        ioExecutor?.shutdown()
        ioExecutor = null
    }

    private companion object {
        const val TAG = "FrontCameraCapturer"
        const val MAX_JPEG_QUALITY = 100
        val TARGET_4K_SIZE = Size(3840, 2160)
    }
}
