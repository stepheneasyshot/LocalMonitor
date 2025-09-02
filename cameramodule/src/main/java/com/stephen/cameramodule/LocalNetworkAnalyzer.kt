package com.stephen.cameramodule

import android.annotation.SuppressLint
import android.media.Image
import android.media.MediaCodec
import android.media.MediaFormat
import androidx.camera.core.ImageProxy
import androidx.camera.core.ImageAnalysis
import android.media.MediaCodecInfo
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class LocalNetworkAnalyzer(
    private val targetIp: String,
    private val targetPort: Int
) : ImageAnalysis.Analyzer {
    private lateinit var mediaCodec: MediaCodec
    private lateinit var socket: DatagramSocket
    private val lock = Any()

    init {
        initMediaCodec()
        initNetwork()
    }

    private fun initMediaCodec() {
        mediaCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIMETYPE_VIDEO_AVC,
            640, 480 // 根据实际分辨率调整
        ).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, 500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            )
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        mediaCodec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        mediaCodec.start()
    }

    private fun initNetwork() {
        socket = DatagramSocket()
    }

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        synchronized(lock) {
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                try {
                    // 转换为 NV12 格式
                    val nv12Data = YUV_420_888_to_NV12(mediaImage)

                    // 3. 将完整的 NV12 数据送入 MediaCodec
                    val inputBufferIndex = mediaCodec.dequeueInputBuffer(10_000)
                    if (inputBufferIndex >= 0) {
                        val inputBuffer = mediaCodec.getInputBuffer(inputBufferIndex)
                        inputBuffer?.clear()
                        inputBuffer?.put(nv12Data)
                        mediaCodec.queueInputBuffer(
                            inputBufferIndex,
                            0,
                            nv12Data.size,
                            System.nanoTime() / 1000,
                            0
                        )
                    }
                    // 获取编码后的数据
                    val bufferInfo = MediaCodec.BufferInfo()
                    val outputBufferIndex = mediaCodec.dequeueOutputBuffer(bufferInfo, 10_000)
                    if (outputBufferIndex >= 0) {
                        val outputBuffer = mediaCodec.getOutputBuffer(outputBufferIndex)
                        outputBuffer?.let {
                            // 通过网络发送H.264数据
                            val packetData = ByteArray(it.remaining())
                            it.get(packetData)
                            val packet = DatagramPacket(
                                packetData,
                                packetData.size,
                                InetAddress.getByName(targetIp),
                                targetPort
                            )
                            socket.send(packet)
                            mediaCodec.releaseOutputBuffer(outputBufferIndex, false)
                        }
                    }
                } finally {
                    imageProxy.close()
                }
            }
        }
    }

    private fun YUV_420_888_to_NV12(image: Image): ByteArray {
        val planes = image.planes
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer

        val ySize = image.width * image.height
        val uvSize = ySize / 2
        val nv12Data = ByteArray(ySize + uvSize)

        val yRowStride = planes[0].rowStride
        val uRowStride = planes[1].rowStride
        val vRowStride = planes[2].rowStride

        val uPixelStride = planes[1].pixelStride
        val vPixelStride = planes[2].pixelStride

        // 1. 拷贝 Y 平面
        var yBufferPosition = 0
        var nv12Offset = 0
        // 按行拷贝，跳过行末的 padding
        for (i in 0 until image.height) {
            yBuffer.position(yBufferPosition)
            yBuffer.get(nv12Data, nv12Offset, image.width)
            yBufferPosition += yRowStride
            nv12Offset += image.width
        }

        // 2. 拷贝 U 和 V 平面并交错
        var uBufferPosition = 0
        var vBufferPosition = 0
        // NV12 的 UV 平面交错存储
        for (i in 0 until image.height / 2) {
            for (j in 0 until image.width / 2) {
                // U/V 平面的像素可能不连续，需要根据 pixelStride 来获取
                nv12Data[nv12Offset++] = vBuffer.get(vBufferPosition)
                nv12Data[nv12Offset++] = uBuffer.get(uBufferPosition)

                uBufferPosition += uPixelStride
                vBufferPosition += vPixelStride
            }
            // 跳过行末的 padding
            uBufferPosition += uRowStride - (image.width / 2 * uPixelStride)
            vBufferPosition += vRowStride - (image.width / 2 * vPixelStride)
        }

        return nv12Data
    }

    fun release() {
        synchronized(lock) {
            try {
                mediaCodec.stop()
                mediaCodec.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            socket.close()
        }
    }
}