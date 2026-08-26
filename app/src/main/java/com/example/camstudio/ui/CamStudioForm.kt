package com.example.camstudio.ui

import CameraSelector
import MicrophoneSelector
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button 
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camstudio.media.camera.CameraController
import com.example.camstudio.connection.ConnectionController
import com.example.camstudio.ui.components.CameraPreview

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.camstudio.media.camera.VideoEncoder
import com.example.camstudio.media.audio.AudioController
import com.example.camstudio.state.Controllers
import com.example.camstudio.state.Device

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.DisposableEffect


@Composable
fun CamStudioForm(
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    val context = LocalContext.current
    val activity = context as? Activity

    val deviceState = remember {
        Device()
    }

    val controllers = remember {
        Controllers(
            camera=CameraController(context, lifecycleOwner),
            connection=ConnectionController(context = context),
            microphone=AudioController(context ),
            videoEncoder = VideoEncoder()
            )
    }

    var cameraRunning by remember {
        mutableStateOf(false)
    }

    val previewView = remember {
        PreviewView(context)
    }

    var switchingCamera by remember { mutableStateOf(false) }

    fun restartCamera() {
        val camera = deviceState.selectedCamera ?: return

        controllers.camera.startCamera(
            camera = camera,
            encoderSurface = controllers.videoEncoder.inputSurface,
            previewView = previewView,
            onSwitching = { switchingCamera = it }
        )
    }

    fun startStreaming() {

        val camera = deviceState.selectedCamera
                ?: deviceState.cameras.firstOrNull()
                ?: return
        println(
            "Cam Studio: iniciando streaming con " +
                    camera.name
        )
        controllers.videoEncoder.start(
            onEncodedData = { data, timestamp, flags ->
                controllers.connection.sendVideo(
                    data,
                    timestamp,
                    flags
                )
            }
        )

        restartCamera()
        cameraRunning = true

    }

    fun stopStreaming() {

        controllers.videoEncoder.stop()

        controllers.camera.stop()
        cameraRunning = false
    }


    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasCameraPermission = granted
        }


    DisposableEffect  (cameraRunning) {
        if (cameraRunning) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(deviceState.selectedCamera) {
        if (cameraRunning) {
            restartCamera()
        }
    }

    LaunchedEffect(controllers.connection) {
        controllers.connection.onClientConnected = {
            startStreaming()
            controllers.videoEncoder.getConfigBuffer()?.let { configBytes ->
                controllers.connection.sendVideo(
                    data = configBytes,
                    presentationTimeUs = System.nanoTime() / 1000,
                    flags = android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG
                )
                println("CamStudio: SPS/PPS re-enviados al cliente recién conectado")
            }
        }

        controllers.connection.onClientDisconnected = {
            stopStreaming()
        }
    }

    LaunchedEffect(Unit) {
        controllers.connection.start()
        deviceState.cameras = controllers.camera.getAvailableCameras()
        deviceState.microphones = controllers.microphone.getAvailableMicrophones()
        deviceState.selectedCamera = deviceState.cameras.firstOrNull()
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text("CAM STUDIO")

        Text("Camera")

        CameraSelector  (
            cameras = deviceState.cameras,
            selectedCamera = deviceState.selectedCamera,
            onCameraSelected = {
                deviceState.selectedCamera = it
            }
        )

        Text("Microphone")

        MicrophoneSelector(
            microphones = deviceState.microphones,
            selectedMicrophone = deviceState.selectedMicrophone,
            onMicrophoneSelected = {
                deviceState.selectedMicrophone = it
            }
        )
        ConnectionInfo(
            ip = controllers.connection.ip,
            port = 5000,
            connected = true
        )
        Spacer(
            modifier = Modifier.height(16.dp)
        )



        Button(
            onClick = {

                if (!hasCameraPermission) {

                    cameraPermissionLauncher.launch(
                        Manifest.permission.CAMERA
                    )

                    return@Button
                }

                deviceState.selectedCamera?.let { camera ->

                    controllers.camera.startCamera(
                        camera = camera,
                        encoderSurface = controllers.videoEncoder.inputSurface,
                        previewView = previewView,
                        onSwitching = { switchingCamera = it }
                    )

                    cameraRunning = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start")
        }

        OutlinedButton(
            onClick = {
                controllers.camera.stopCamera()

                cameraRunning = false
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Stop")
        }
        if (cameraRunning) {

            CameraPreview(
                previewView = previewView,
                modifier = Modifier.fillMaxWidth(),
                switchingCamera = switchingCamera
            )
        }

    }
}



