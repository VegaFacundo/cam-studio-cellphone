package com.example.camstudio.state

import com.camstudio.media.camera.VideoEncoder
import com.example.camstudio.connection.ConnectionController
import com.example.camstudio.media.audio.AudioController
import com.example.camstudio.media.camera.CameraController

class Controllers (
    val camera: CameraController,
    val connection: ConnectionController,
    val microphone: AudioController,
    val videoEncoder: VideoEncoder,
    )