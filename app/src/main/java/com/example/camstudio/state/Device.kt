package com.example.camstudio.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.camstudio.model.AudioSource
import com.example.camstudio.model.CameraSource

class Device {

    var cameras by mutableStateOf<List<CameraSource>>(emptyList())
    var microphones by mutableStateOf<List<AudioSource>>(emptyList())

    var selectedCamera by mutableStateOf<CameraSource?>(null)
    var selectedMicrophone by mutableStateOf<AudioSource?>(null)

    var sendVideo by mutableStateOf(true)
    var sendAudio by mutableStateOf(false)
}