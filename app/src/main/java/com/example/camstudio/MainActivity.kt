package com.example.camstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.camstudio.audio.AudioController
import com.example.camstudio.ui.theme.CamStudioTheme


import com.example.camstudio.camera.CameraController
import com.example.camstudio.ui.CamStudioForm


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val cameraController = CameraController(this)
        val audioController = AudioController(this)

        val cameras = cameraController.getAvailableCameras()
        val microphones = audioController.getAvailableMicrophones()
        setContent {
            CamStudioTheme {
                CamStudioForm(
                    cameras = cameras,
                    microphones = microphones
                )
            }

        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CamStudioTheme {
        Greeting("Android")
    }
}

