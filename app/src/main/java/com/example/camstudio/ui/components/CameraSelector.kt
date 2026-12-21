import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.camstudio.model.CameraSource

private fun CameraSource.label() = when (name) {
    "front" -> "Cámara frontal"
    "back" -> "Cámara trasera"
    "ext" -> "Cámara externa"
    else -> name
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
                selectedCamera?.label() ?: "Elegir cámara"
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
                        Text(camera.label())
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
