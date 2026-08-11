package com.example.camstudio.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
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

    fun startCamera(camera: CameraSource) {

    }

    fun stopCamera(camera: CameraSource) {

    }
}