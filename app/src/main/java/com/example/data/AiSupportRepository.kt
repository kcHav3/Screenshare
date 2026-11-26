package com.example.data

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AiSupportRepository {
    private val generativeModel: GenerativeModel? by lazy {
        try {
            if (FirebaseApp.getApps(android.app.Application()).isNotEmpty() || hasFirebaseInitialized()) {
                Firebase.ai.generativeModel("gemini-3.8-flash")
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("AiSupportRepository", "Error initializing FirebaseAI model", e)
            null
        }
    }

    private fun hasFirebaseInitialized(): Boolean {
        return try {
            FirebaseApp.getInstance() != null
        } catch (_: Exception) {
            false
        }
    }

    suspend fun getTroubleshootingAdvice(userQuery: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val model = generativeModel ?: throw IllegalStateException("Firebase not initialized")
                val prompt = "You are CastLink Pro's expert IT support assistant for screen mirroring and Miracast-alternative streaming. " +
                        "Help the user troubleshoot casting issues, network lag, hardware acceleration, or low-end device optimization. " +
                        "Keep your answer concise, practical, and formatted clearly.\n\nUser Question: $userQuery"
                
                val response = model.generateContent(prompt)
                response.text ?: fallbackAdvice(userQuery)
            } catch (e: Exception) {
                Log.e("AiSupportRepository", "AI generation failed, using expert fallback", e)
                fallbackAdvice(userQuery)
            }
        }
    }

    private fun fallbackAdvice(query: String): String {
        val q = query.lowercase()
        return when {
            q.contains("lag") || q.contains("slow") || q.contains("delay") ->
                "To reduce latency and lag:\n1. Switch resolution to 720p or 480p.\n2. Lower framerate to 30fps.\n3. Enable Hardware Acceleration in settings.\n4. Ensure both devices are on the same 5GHz Wi-Fi network."
            q.contains("connect") || q.contains("peer") || q.contains("ip") ->
                "Connection troubleshooting:\n1. Verify the receiver IP address is correct.\n2. Make sure AP isolation is disabled on your Wi-Fi router.\n3. Try connecting via QR code pairing."
            q.contains("low-end") || q.contains("battery") || q.contains("ram") ->
                "Low-end device optimization:\n1. Turn on Eco / Low-End Mode in CastLink settings.\n2. Limit background apps.\n3. Use adaptive bitrate to prevent frame drops."
            else ->
                "CastLink Pro Support Tips:\n- Use local HTTP streaming (port 8080) for cross-platform viewing without Miracast hardware.\n- Enable Hardware Acceleration for smooth 60fps rendering.\n- For assistance, ask specific questions about lag, connection, or resolution."
        }
    }
}
