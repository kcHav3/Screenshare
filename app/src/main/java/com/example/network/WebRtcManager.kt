package com.example.network

import android.util.Log
import kotlinx.coroutines.*
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class WebRtcManager(
    private val signalingServerUrl: String = "wss://signaling.castlink.pro/ws",
    private val stunServers: List<String> = listOf("stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302"),
    private val turnServerUrl: String = "turn:turn.castlink.pro:3478",
    private val turnUsername: String = "castlink_user",
    private val turnCredential: String = "secure_token_123"
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
    private var webSocket: WebSocket? = null
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    data class IceServerConfig(
        val urls: List<String>,
        val username: String?,
        val credential: String?
    )

    val rtcConfiguration = mapOf(
        "iceServers" to listOf(
            mapOf("urls" to stunServers),
            mapOf(
                "urls" to listOf(turnServerUrl),
                "username" to turnUsername,
                "credential" to turnCredential
            )
        ),
        "iceTransportPolicy" to "all",
        "bundlePolicy" to "max-bundle",
        "rtcpMuxPolicy" to "require"
    )

    fun connectSignaling(roomId: String, onMessageReceived: (JSONObject) -> Unit) {
        val request = Request.Builder().url("$signalingServerUrl?room=$roomId").build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d("WebRtcManager", "Signaling WebSocket connected for room: $roomId")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    onMessageReceived(json)
                } catch (e: Exception) {
                    Log.e("WebRtcManager", "Failed to parse signaling message", e)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("WebRtcManager", "Signaling connection failure", t)
            }
        })
    }

    fun sendSdpOffer(sdp: String, targetPeerId: String) {
        val payload = JSONObject().apply {
            put("type", "offer")
            put("sdp", sdp)
            put("target", targetPeerId)
            put("natConfig", JSONObject(rtcConfiguration))
        }
        webSocket?.send(payload.toString())
        Log.d("WebRtcManager", "Sent WebRTC SDP Offer with STUN/TURN NAT traversal configuration")
    }

    fun sendSdpAnswer(sdp: String, targetPeerId: String) {
        val payload = JSONObject().apply {
            put("type", "answer")
            put("sdp", sdp)
            put("target", targetPeerId)
        }
        webSocket?.send(payload.toString())
        Log.d("WebRtcManager", "Sent WebRTC SDP Answer")
    }

    fun sendIceCandidate(candidate: String, sdpMid: String, sdpMLineIndex: Int, targetPeerId: String) {
        val payload = JSONObject().apply {
            put("type", "candidate")
            put("candidate", candidate)
            put("sdpMid", sdpMid)
            put("sdpMLineIndex", sdpMLineIndex)
            put("target", targetPeerId)
        }
        webSocket?.send(payload.toString())
    }

    fun disconnect() {
        webSocket?.close(1000, "Client disconnected")
        webSocket = null
        coroutineScope.cancel()
    }
}
