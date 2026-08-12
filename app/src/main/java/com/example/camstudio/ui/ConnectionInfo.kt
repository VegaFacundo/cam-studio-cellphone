package com.example.camstudio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun ConnectionInfo(
    ip: String,
    port: Int,
    connected: Boolean
) {

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Text("Connection")

        Text("IP: $ip")

        Text("Port: $port")

        Text(
            if (connected) {
                "Status: Listening"
            } else {
                "Status: Offline"
            }
        )
    }
}