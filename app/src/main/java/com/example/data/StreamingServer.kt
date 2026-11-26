package com.example.data

import android.util.Log
import kotlinx.coroutines.*
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class StreamingServer(private val port: Int = 8080) {
    private var serverSocket: ServerSocket? = null
    private val isRunning = AtomicBoolean(false)
    private var serverJob: Job? = null
    private val clients = mutableListOf<Socket>()

    fun start(onClientConnected: (String) -> Unit) {
        if (isRunning.get()) return
        serverJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                serverSocket = ServerSocket(port)
                isRunning.set(true)
                Log.d("StreamingServer", "Server started on port $port")
                while (isRunning.get()) {
                    try {
                        val client = serverSocket?.accept() ?: break
                        synchronized(clients) {
                            clients.add(client)
                        }
                        val clientIp = client.inetAddress?.hostAddress ?: "Unknown"
                        withContext(Dispatchers.Main) {
                            onClientConnected(clientIp)
                        }
                        launch(Dispatchers.IO) {
                            handleClient(client)
                        }
                    } catch (e: Exception) {
                        if (!isRunning.get()) break
                        Log.e("StreamingServer", "Accept error", e)
                    }
                }
            } catch (e: Exception) {
                Log.e("StreamingServer", "Server start error", e)
                isRunning.set(false)
            }
        }
    }

    private fun handleClient(client: Socket) {
        try {
            val output = client.getOutputStream()
            val writer = output.bufferedWriter()
            writer.write("HTTP/1.1 200 OK\r\n")
            writer.write("Content-Type: multipart/x-mixed-replace; boundary=CastLinkBoundary\r\n\r\n")
            writer.flush()

            while (client.isConnected && isRunning.get()) {
                val frameData = getPlaceholderMJPEGFrame()
                output.write("--CastLinkBoundary\r\n".toByteArray())
                output.write("Content-Type: image/jpeg\r\n".toByteArray())
                output.write("Content-Length: ${frameData.size}\r\n\r\n".toByteArray())
                output.write(frameData)
                output.write("\r\n\r\n".toByteArray())
                output.flush()
                Thread.sleep(100)
            }
        } catch (e: Exception) {
            Log.d("StreamingServer", "Client disconnected: ${e.message}")
        } finally {
            try {
                client.close()
            } catch (_: Exception) {}
            synchronized(clients) {
                clients.remove(client)
            }
        }
    }

    private fun getPlaceholderMJPEGFrame(): ByteArray {
        return ByteArray(1024) { 0xFF.toByte() }
    }

    fun stop() {
        isRunning.set(false)
        try {
            synchronized(clients) {
                for (client in clients) {
                    try { client.close() } catch (_: Exception) {}
                }
                clients.clear()
            }
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e("StreamingServer", "Stop error", e)
        }
        serverJob?.cancel()
        serverJob = null
    }

    fun getActiveClientCount(): Int {
        synchronized(clients) {
            return clients.size
        }
    }
}
