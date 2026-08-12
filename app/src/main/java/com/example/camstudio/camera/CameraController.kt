package com.example.camstudio.camera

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

class CameraController(
    private val context: Context
) {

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
            if (name != null) {
                cameras.add(
                    CameraSource(
                        id = cameraId,
                        name = name
                    )
                )
            }

        }

        return cameras
    }

    private var cameraProvider: ProcessCameraProvider? = null
    fun startCamera(
        camera: CameraSource,
        previewView: PreviewView,
        lifecycleOwner: LifecycleOwner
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

            try {

                provider.unbindAll()

                provider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview
                )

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
}