package com.example.camstudio.model

data class DeviceSource (
    var cameras: List<CameraSource> = emptyList(),

    var microphones: List<AudioSource> = emptyList(),

    var selectedCamera: CameraSource? = null,

    var selectedMicrophone: AudioSource? = null,

    var sendVideo: Boolean = true,

    var sendAudio: Boolean = false
)