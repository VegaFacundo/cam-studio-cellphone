package com.example.camstudio.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.camstudio.model.AudioSource
import com.example.camstudio.model.CameraSource

@Composable
fun CamStudioForm(
    cameras: List<CameraSource>,
    microphones: List<AudioSource>
) {

    var selectedCamera by remember {
        mutableStateOf<CameraSource?>(null)
    }

    var selectedMicrophone by remember {
        mutableStateOf<AudioSource?>(null)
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

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Button(
            onClick = {
                // DEBUG:
                // acá posteriormente iniciaremos la cámara
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start")
        }

        OutlinedButton(
            onClick = {
                // DEBUG:
                // acá posteriormente detenemos la cámara
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Stop")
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