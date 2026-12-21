package com.example.camstudio.connection

import android.content.Context
import java.io.DataOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PortState(
    val requested: Int,
    val listening: Int? = null,
    val searching: IntRange? = null,
    val connected: Boolean = false,
    val error: String? = null
)

class ConnectionController(context: Context) {
    @Volatile var onClientConnected: (() -> Unit)? = null
    @Volatile var onClientDisconnected: (() -> Unit)? = null
    private val prefs = context.getSharedPreferences("connection", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(PortState(
        prefs.getInt("last_port", DEFAULT_PORT).takeIf { it in MIN_PORT..MAX_PORT } ?: DEFAULT_PORT
    ))
    val portState = state.asStateFlow()
    private var search: Thread? = null
    @Volatile private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    @Volatile private var output: DataOutputStream? = null

    val ip: String
        get() = getLocalIp()

    fun start() = selectPort(state.value.requested)

    fun retry() {
        val current = state.value
        selectPort(current.listening?.let(::nextPort) ?: current.requested)
    }

    @Synchronized
    fun selectPort(first: Int) {
        if (first !in MIN_PORT..MAX_PORT || clientSocket != null || search != null) return
        val active = serverSocket?.localPort
        if (active == first) {
            state.value = PortState(first, active)
            return
        }
        state.value = PortState(first, active, first..first)
        search = Thread({
            try {
                val listener = bindFirstFree(first, active, onBatch = { batch ->
                    synchronized(this) {
                        if (search === Thread.currentThread()) {
                            state.value = state.value.copy(searching = batch)
                        }
                    }
                })
                if (listener == null) {
                    failed("No se encontró otro puerto libre.")
                } else {
                    activate(listener, first)
                }
            } catch (e: IOException) {
                failed("No se pudo abrir el puerto. Volvé a intentar.")
            }
        }, "CamStudio-port")
        search!!.start()
    }

    @Synchronized
    private fun failed(message: String) {
        if (search !== Thread.currentThread()) return
        search = null
        state.value = state.value.copy(searching = null, error = message)
    }

    @Synchronized
    private fun activate(listener: ServerSocket, first: Int) {
        if (search !== Thread.currentThread() || clientSocket != null) {
            listener.close()
            return
        }
        search = null
        val old = serverSocket
        serverSocket = listener
        val port = listener.localPort
        prefs.edit().putInt("last_port", port).apply()
        state.value = PortState(first, port)
        runCatching { old?.close() }
        Thread({ acceptClients(listener) }, "CamStudio-listen").start()
    }

    private fun acceptClients(listener: ServerSocket) {
        while (serverSocket === listener) {
            val client = try {
                listener.accept()
            } catch (_: IOException) {
                synchronized(this) {
                    if (serverSocket === listener) {
                        serverSocket = null
                        runCatching { listener.close() }
                        state.value = PortState(state.value.listening ?: DEFAULT_PORT,
                            connected = clientSocket != null, error = "Se cerró el puerto.")
                    }
                }
                return
            }
            try {
                client.tcpNoDelay = true
                client.sendBufferSize = 64 * 1024
                val stream = DataOutputStream(client.getOutputStream())
                synchronized(this) {
                    if (serverSocket !== listener || clientSocket != null || search != null) {
                        client.close()
                    } else {
                        clientSocket = client
                        output = stream
                        state.value = state.value.copy(connected = true)
                        onClientConnected?.invoke()
                    }
                }
            } catch (e: Exception) {
                runCatching { client.close() }
                synchronized(this) {
                    if (clientSocket === client) closeClient()
                }
            }
        }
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
            synchronized(this) { if (output === stream) closeClient() }
        }
    }

    private fun closeClient() {
        if (clientSocket == null) return
        try {
            clientSocket?.close()
        } catch (_: Exception) {}

        clientSocket = null
        output = null
        state.value = state.value.copy(connected = false)
        onClientDisconnected?.invoke()
    }

    @Synchronized
    fun stop() {
        search?.interrupt()
        search = null
        val old = serverSocket
        serverSocket = null
        runCatching { old?.close() }
        closeClient()
        state.value = PortState(state.value.listening ?: state.value.requested)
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
