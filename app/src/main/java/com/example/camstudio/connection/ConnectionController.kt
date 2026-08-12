package com.example.camstudio.connection

import android.content.Context
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket

class ConnectionController(
    private val context: Context,
    private val port: Int = 8080
) {

    private var serverSocket: ServerSocket? = null

    val ip: String
        get() = getLocalIp()

    fun start() {

        if (serverSocket != null) {
            return
        }

        serverSocket = ServerSocket(port)

        Thread {
            while (serverSocket != null) {

                try {
                    val client = serverSocket!!.accept()

                    println(
                        "Cam Studio: conexión recibida desde ${client.inetAddress.hostAddress}"
                    )

                    client.close()

                } catch (e: Exception) {

                    if (serverSocket != null) {
                        println(
                            "Cam Studio: error ${e.message}"
                        )
                    }
                }
            }
        }.start()
    }

    fun stop() {

        serverSocket?.close()
        serverSocket = null
    }

    private fun getLocalIp(): String {

        val interfaces = NetworkInterface.getNetworkInterfaces()
            ?: return "Unknown"

        for (networkInterface in interfaces) {

            val addresses = networkInterface.inetAddresses
                ?: continue

            for (address in addresses) {

                if (
                    !address.isLoopbackAddress &&
                    address is Inet4Address &&
                    address.isSiteLocalAddress
                ) {
                    return address.hostAddress ?: "Unknown"
                }
            }
        }

        return "Unknown"
    }
}