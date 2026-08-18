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
import androidx.camera.camera2.interop.Camera2CameraInfo


class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraSelector =
        CameraSelector.DEFAULT_BACK_CAMERA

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
        encoderSurface: Surface?
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(camera.facing)
                    .build()

                val useCases = mutableListOf<androidx.camera.core.UseCase>()

                // 1. Configurar la vista en la pantalla del celular (opcional)
                if (previewView != null) {
                    val preview = Preview.Builder().build()
                    preview.surfaceProvider = previewView.surfaceProvider
                    useCases.add(preview)
                }

                // 2. Configurar el envío hacia el Encoder de video (CRÍTICO)
                if (encoderSurface != null && encoderSurface.isValid) {
                    val encoderPreview = Preview.Builder().setTargetResolution(android.util.Size(1280, 720)).build()

                    encoderPreview.setSurfaceProvider { request ->
                        if (encoderSurface.isValid) {
                            request.provideSurface(
                                encoderSurface,
                                ContextCompat.getMainExecutor(context)
                            ) { result ->
                                Log.d("CamStudio", "Estado de encoder surface: $result")
                            }
                        } else {
                            Log.e("CamStudio", "Encoder surface no es válida")
                        }
                    }
                    useCases.add(encoderPreview)
                }

                if (useCases.isEmpty()) {
                    Log.e("CamStudio", "No hay superficies configuradas para la cámara")
                    return@addListener
                }

                // Desvincular todo antes de volver a bindear
                provider.unbindAll()

                // Vinculamos todos los UseCases activos a la vez
                provider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    *useCases.toTypedArray()
                )

                isRunning = true
                Log.d("CamStudio", "Cámara ${camera.id} iniciada con éxito")

            } catch (e: Exception) {
                Log.e("CamStudio", "Error al iniciar la cámara", e)
            }

        }, ContextCompat.getMainExecutor(context))
    }

    fun startCamera222(
        camera: CameraSource,
        previewView: PreviewView,
        lifecycleOwner: LifecycleOwner,
        encoderSurface: Surface? = null
    ) {

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({

            val provider = cameraProviderFuture.get()

            cameraProvider = provider

            val preview = Preview.Builder()
                .build()

            preview.surfaceProvider =
                previewView.surfaceProvider

            val cameraSelector = CameraSelector.Builder()
                .addCameraFilter { cameraInfos ->

                    cameraInfos.filter { cameraInfo ->

                        cameraInfo.toString().contains(
                            camera.id
                        )
                    }
                }
                .build()
            val encoderPreview =
                if (encoderSurface != null) {

                    Preview.Builder()
                        .build()

                } else {
                    null
                }
            encoderPreview?.setSurfaceProvider { request ->

                request.provideSurface(
                    encoderSurface!!,
                    ContextCompat.getMainExecutor(context)
                ) { result ->

                    Log.d(
                        "CamStudio",
                        "Encoder surface liberada: $result"
                    )
                }
            }
            try {

                provider.unbindAll()

                if (encoderPreview == null) {

                    provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )

                } else {
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        encoderPreview
                    )
                }

                Log.d(
                    "CamStudio",
                    "Camera ${camera.id} started"
                )

            } catch (e: Exception) {

                Log.e(
                    "CamStudio",
                    "Error starting camera",
                    e
                )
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

    fun start(
        camera: CameraSource,
        surface: Surface,
        lifecycleOwner: LifecycleOwner,
    ) {
        try {
        if (isRunning) {
            return
        }

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({

            val provider = cameraProviderFuture.get()

            cameraProvider = provider

            val cameraSelector =
                CameraSelector.Builder()
                    .requireLensFacing(camera.facing)
                    .build()
            if (!provider.hasCamera(cameraSelector)) {
                throw IllegalStateException(
                    "La cámara seleccionada no está disponible: ${camera.name}"
                )
            }

            val preview = Preview.Builder()
                .build()

            preview.setSurfaceProvider { request ->

                request.provideSurface(
                    surface,
                    ContextCompat.getMainExecutor(context)
                ) {
                    // Surface liberado por CameraX
                }
            }

            provider.unbindAll()

            provider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview
            )

            isRunning = true

        }, ContextCompat.getMainExecutor(context))
        } catch (e: Exception) {

            System.out.println("error error error")
            System.out.println(e)
        }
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

    fun isBackCamera(): Boolean {
        return cameraSelector ==
                CameraSelector.DEFAULT_BACK_CAMERA
    }

}