package com.example.media

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.util.Log
import android.view.Surface
import java.nio.ByteBuffer

class HardwareAvcEncoder(
    private val width: Int = 1280,
    private val height: Int = 720,
    private val bitrate: Int = 2000000, // 2 Mbps optimized for low-end devices
    private val framerate: Int = 30
) {
    private var mediaCodec: MediaCodec? = null
    var inputSurface: Surface? = null
        private set
    private var isRunning = false

    fun start(): Surface? {
        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, framerate)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2) // Key frame every 2 seconds
                // Profile level setting for maximum compatibility on low-end mobile devices
                setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline)
                setInteger(MediaFormat.KEY_LEVEL, MediaCodecInfo.CodecProfileLevel.AVCLevel31)
            }

            mediaCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                inputSurface = createInputSurface()
                start()
            }
            isRunning = true
            Log.d("HardwareAvcEncoder", "H.264/AVC hardware encoder started successfully (${width}x${height} @ ${framerate}fps)")
            return inputSurface
        } catch (e: Exception) {
            Log.e("HardwareAvcEncoder", "Failed to start H.264 hardware encoder", e)
            return null
        }
    }

    fun pollEncodedData(onDataAvailable: (ByteBuffer, MediaCodec.BufferInfo) -> Unit) {
        if (!isRunning || mediaCodec == null) return
        try {
            val bufferInfo = MediaCodec.BufferInfo()
            val outputBufferIndex = mediaCodec?.dequeueOutputBuffer(bufferInfo, 10000) ?: -1
            if (outputBufferIndex >= 0) {
                val encodedData = mediaCodec?.getOutputBuffer(outputBufferIndex)
                if (encodedData != null && bufferInfo.size > 0) {
                    onDataAvailable(encodedData, bufferInfo)
                }
                mediaCodec?.releaseOutputBuffer(outputBufferIndex, false)
            }
        } catch (e: Exception) {
            Log.e("HardwareAvcEncoder", "Error polling encoded H.264 data", e)
        }
    }

    fun stop() {
        isRunning = false
        try {
            mediaCodec?.stop()
            mediaCodec?.release()
            mediaCodec = null
            inputSurface?.release()
            inputSurface = null
            Log.d("HardwareAvcEncoder", "H.264 hardware encoder stopped")
        } catch (e: Exception) {
            Log.e("HardwareAvcEncoder", "Error stopping encoder", e)
        }
    }
}
