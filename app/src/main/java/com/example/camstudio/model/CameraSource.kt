package com.example.camstudio.model

import android.hardware.camera2.CameraCharacteristics

data class CameraSource(
    val id: String,
    val name: String,
    val facing: Int,
)