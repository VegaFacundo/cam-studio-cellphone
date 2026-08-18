package com.example.camstudio.connection

import android.content.Context
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.io.IOException


class ConnectionController(
    private val context: Context,
) {

    var onClientConnected: (() -> Unit)? = null
    var onClientDisconnected: (() -> Unit)? = null
    private var port: Int = 5000

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    @Volatile private var output: DataOutputStream? = null
    private fun getPort():Int{
        return port
    }
    private fun setNewPort(newPort:Int):Int{
        port = newPort
        return newPort
    }
    val ip: String
        get() = getLocalIp()

    fun start() {
        if (serverSocket != null) {
            return
        }

        Thread {
            try {
                serverSocket = ServerSocket(port)
                println("Cam Studio: Servidor escuchando en puerto $port")

                while (serverSocket != null && !serverSocket!!.isClosed) {
                    try {
                        val client = serverSocket!!.accept()

                        // Configuración del Socket para evitar latencia de buffer
                        client.tcpNoDelay = true
                        client.sendBufferSize = 64 * 1024

                        clientSocket = client
                        output = DataOutputStream(client.getOutputStream())

                        println("Cam Studio: cliente conectado desde ${client.inetAddress.hostAddress}")

                        // Notificar la conexión del cliente
                        onClientConnected?.invoke()

                    } catch (e: Exception) {
                        if (serverSocket != null && !serverSocket!!.isClosed) {
                            println("Cam Studio: error en accept: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                println("Cam Studio: no se pudo iniciar el servidor $e")
            }
        }.start()
    }

    fun sendVideo(
        data: ByteArray,
        presentationTimeUs: Long,
        flags: Int
    ) {
        val stream = output ?: return

        try {
            synchronized(stream) {
                stream.writeInt(data.size)
                stream.writeLong(presentationTimeUs)
                stream.writeInt(flags)
                stream.write(data)
                stream.flush()
            }
        } catch (e: IOException) {
            println("Cam Studio: error enviando datos (conexión perdida)")
            closeClient()
        }
    }

    fun closeClient() {
        try {
            clientSocket?.close()
        } catch (_: Exception) {}

        clientSocket = null
        output = null
        onClientDisconnected?.invoke()
    }

    fun stop() {
        closeClient()
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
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