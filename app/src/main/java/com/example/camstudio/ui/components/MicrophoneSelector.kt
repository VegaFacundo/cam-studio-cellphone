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
import com.example.camstudio.model.AudioSource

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