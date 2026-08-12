package com.example.camstudio.ui

import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.example.camstudio.camera.CameraController
import com.example.camstudio.connection.ConnectionController
import com.example.camstudio.model.AudioSource
import com.example.camstudio.model.CameraSource
import com.example.camstudio.ui.components.CameraPreview

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat


@Composable
fun CamStudioForm(
    cameras: List<CameraSource>,
    microphones: List<AudioSource>
) {

    val lifecycleOwner = LocalLifecycleOwner.current

    val context = LocalContext.current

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

    val cameraController = remember {
        CameraController(context)
    }
    var selectedCamera by remember {
        mutableStateOf<CameraSource?>(null)
    }

    var selectedMicrophone by remember {
        mutableStateOf<AudioSource?>(null)
    }

    val connectionController = remember {
        ConnectionController(context)
    }

    var cameraRunning by remember {
        mutableStateOf(false)
    }

    val previewView = remember {
        PreviewView(context)
    }


    LaunchedEffect(Unit) {
        connectionController.start()

        if (!hasCameraPermission) {

            cameraPermissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text("CAM STUDIO")

        Text("Camera")

        CameraSelector(
            cameras = cameras,
            selectedCamera = selectedCamera,
            onCameraSelected = {
                selectedCamera = it
            }
        )

        Text("Microphone")

        MicrophoneSelector(
            microphones = microphones,
            selectedMicrophone = selectedMicrophone,
            onMicrophoneSelected = {
                selectedMicrophone = it
            }
        )
        ConnectionInfo(
            ip = connectionController.ip,
            port = 8080,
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

                selectedCamera?.let { camera ->

                    cameraController.startCamera(
                        camera = camera,
                        previewView = previewView,
                        lifecycleOwner = lifecycleOwner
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
                cameraController.stopCamera()

                cameraRunning = false
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Stop")
        }
        if (cameraRunning) {

            CameraPreview(
                previewView = previewView,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
        }

    }
}

@Composable
fun CameraSelector(
    cameras: List<CameraSource>,
    selectedCamera: CameraSource?,
    onCameraSelected: (CameraSource) -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Column {

        OutlinedButton(
            onClick = {
                expanded = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                selectedCamera?.name ?: "Select camera"
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
            }
        ) {

            cameras.forEach { camera ->

                DropdownMenuItem(
                    text = {
                        Text(camera.name)
                    },
                    onClick = {

                        onCameraSelected(camera)

                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun MicrophoneSelector(
    microphones: List<AudioSource>,
    selectedMicrophone: AudioSource?,
    onMicrophoneSelected: (AudioSource) -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Column {

        OutlinedButton(
            onClick = {
                expanded = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                selectedMicrophone?.name ?: "Select microphone"
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
            }
        ) {

            microphones.forEach { microphone ->

                DropdownMenuItem(
                    text = {
                        Text(microphone.name)
                    },
                    onClick = {

                        onMicrophoneSelected(microphone)

                        expanded = false
                    }
                )
            }
        }
    }
}