package com.example.camstudio.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.camstudio.R
import com.example.camstudio.connection.MAX_PORT
import com.example.camstudio.connection.MIN_PORT
import com.example.camstudio.connection.PortState

@Composable
fun ConnectionInfo(
    ip: String,
    state: PortState,
    permission: Boolean,
    onEdit: (Int) -> Unit,
    onRetry: () -> Unit
) {
    val active = state.listening
    val batch = state.searching
    val editable = permission && !state.connected && batch == null
    var editing by rememberSaveable { mutableStateOf(false) }
    val status = when {
        !permission -> "Falta permiso de cámara"
        state.connected -> "PC conectada"
        batch != null -> "Buscando puerto · ${batch.first}–${batch.last}"
        active == null -> "Sin conexión"
        ip == "Unknown" -> "Sin dirección de red"
        else -> "Esperando conexión"
    }

    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(status, style = MaterialTheme.typography.labelLarge)
            if (ip != "Unknown") {
                Text(ip, style = MaterialTheme.typography.headlineSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (active != null) "Puerto $active" else "Puerto solicitado ${state.requested}",
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium
                )
                if (editable) {
                    IconButton(onClick = { editing = true }) {
                        Icon(painterResource(R.drawable.ic_port_edit), "Editar puerto")
                    }
                    IconButton(onClick = onRetry) {
                        Icon(painterResource(R.drawable.ic_port_retry),
                            if (active == null) "Reintentar" else "Buscar el siguiente puerto libre")
                    }
                }
            }
            if (state.error != null) {
                Text(state.error, style = MaterialTheme.typography.bodySmall)
            } else if (active != null && active != state.requested && batch == null) {
                Text("El puerto ${state.requested} estaba ocupado. Se guardó el $active.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    LaunchedEffect(editable) { if (!editable) editing = false }
    if (editing && editable) {
        var value by rememberSaveable { mutableStateOf((active ?: state.requested).toString()) }
        val port = value.toIntOrNull()?.takeIf { it in MIN_PORT..MAX_PORT }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Elegir puerto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { if (it.all(Char::isDigit)) value = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        label = { Text("Puerto TCP") },
                        isError = port == null,
                        supportingText = { Text("Entre $MIN_PORT y $MAX_PORT") }
                    )
                    Text("Si está ocupado, se usará el siguiente libre. La app recordará el puerto que abra.")
                }
            },
            confirmButton = {
                TextButton(enabled = port != null, onClick = {
                    editing = false
                    port?.let(onEdit)
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Cancelar") }
            }
        )
    }
}
