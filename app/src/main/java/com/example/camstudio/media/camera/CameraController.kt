package com.example.camstudio.media.camera

import android.util.Log
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.core.content.ContextCompat
import com.example.camstudio.model.CameraSource
import android.view.Surface
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import android.util.Size
import androidx.camera.core.resolutionselector.AspectRatioStrategy

class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {

    private var cameraProvider: ProcessCameraProvider? = null

    private var isRunning = false

    fun getAvailableCameras(): List<CameraSource> {

        val cameraManager =
            context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

        val cameras = mutableListOf<CameraSource>()

        for (cameraId in cameraManager.cameraIdList) {

            val characteristics =
                cameraManager.getCameraCharacteristics(cameraId)

            val lensFacing =
                characteristics.get(CameraCharacteristics.LENS_FACING)
            val name = when (lensFacing) {

                CameraCharacteristics.LENS_FACING_FRONT ->
                    "front"

                CameraCharacteristics.LENS_FACING_BACK ->
                    "back"

                CameraCharacteristics.LENS_FACING_EXTERNAL ->
                    "ext"

                else ->
                    null
            }
            if (name != null && lensFacing != null) {
                cameras.add(
                    CameraSource(
                        id = cameraId,
                        name = name,
                        facing = lensFacing,
                    )
                )
            }

        }

        return cameras
    }

    fun startCamera(
        camera: CameraSource,
        previewView: PreviewView?,
        encoderSurface: Surface?,
        onSwitching: ((Boolean) -> Unit)? = null
    ) {
        onSwitching?.invoke(true)

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(camera.facing)
                    .build()

                // Both CameraX outputs share one capture session. Request the
                // same supported cadence for the screen and MediaCodec.
                val ranges = cameraSelector.filter(provider.availableCameraInfos)
                    .first().supportedFrameRateRanges
                val target = ranges.filter { it.upper == 30 }.maxByOrNull { it.lower }
                Log.i("CamStudio", "CameraX fps ranges=$ranges target=$target")
                fun previewBuilder() = Preview.Builder().apply {
                    target?.let { setTargetFrameRate(it) }
                }

                val useCases = mutableListOf<androidx.camera.core.UseCase>()

                if (previewView != null) {
                    val preview = previewBuilder().build()
                    preview.surfaceProvider = previewView.surfaceProvider
                    useCases.add(preview)
                }

                if (encoderSurface != null && encoderSurface.isValid) {

                    val encoderPreview = previewBuilder()
                        .setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)

                                .setResolutionStrategy(

                                    ResolutionStrategy(
                                        Size(1280, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        .build()

                    encoderPreview.setSurfaceProvider { request ->
                        if (encoderSurface.isValid) {
                            request.provideSurface(
                                encoderSurface,
                                ContextCompat.getMainExecutor(context)
                            ) {}
                        }
                    }

                    useCases.add(encoderPreview)
                }

                provider.unbindAll()

                provider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    *useCases.toTypedArray()
                )

                isRunning = true

                onSwitching?.invoke(false)

            } catch (e: Exception) {
                onSwitching?.invoke(false)
                Log.e("CamStudio", "Error al iniciar la cámara", e)
            }

        }, ContextCompat.getMainExecutor(context))
    }


    fun stopCamera() {

        cameraProvider?.unbindAll()

        cameraProvider = null

        Log.d(
            "CamStudio",
            "Camera stopped"
        )
    }



    fun stop() {
        try {
            cameraProvider?.unbindAll()
            cameraProvider = null
            isRunning = false
            Log.d("CamStudio", "Cámara detenida")
        } catch (e: Exception) {
            Log.e("CamStudio", "Error al detener cámara", e)
        }


    }

    fun isRunning(): Boolean {
        return isRunning
    }

}
