package com.stephen.localmonitor

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MonitorMainActivity : AppCompatActivity() , SurfaceHolder.Callback, NetworkReceiver.DataListener {

    private lateinit var surfaceView: SurfaceView
    private lateinit var surfaceHolder: SurfaceHolder
    private lateinit var networkReceiver: NetworkReceiver
    private var mediaCodec: MediaCodec? = null
    private var isPlaying = false
    private val width = 1080
    private val height = 1920

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        surfaceView = findViewById(R.id.video_surface_view)
        surfaceHolder = surfaceView.holder
        surfaceHolder.addCallback(this)
    }

    // `SurfaceHolder.Callback` 方法
    override fun surfaceCreated(holder: SurfaceHolder) {
        // 当 Surface 创建时，配置 MediaCodec
        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height)
            mediaCodec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            mediaCodec?.configure(format, holder.surface, null, 0)
            mediaCodec?.start()
            isPlaying = true

            // 启动网络接收
            networkReceiver = NetworkReceiver(this)
            networkReceiver.startReceiving()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // 通常不需要在这里做太多，除非需要响应 Surface 大小变化
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // 当 Surface 销毁时，释放资源
        isPlaying = false
        mediaCodec?.stop()
        mediaCodec?.release()
        networkReceiver.stopReceiving()
    }

    // `NetworkReceiver.DataListener` 方法
    override fun onDataReceived(data: ByteArray, size: Int) {
        if (!isPlaying) return

        mediaCodec?.let { codec ->
            try {
                // 将接收到的数据送入解码器的输入缓冲区
                val inputBufferIndex = codec.dequeueInputBuffer(10_000)
                if (inputBufferIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputBufferIndex)
                    inputBuffer?.put(data, 0, size)
                    codec.queueInputBuffer(inputBufferIndex, 0, size, 0, 0)
                }

                // 从解码器获取解码后的数据，并渲染到 Surface
                val bufferInfo = MediaCodec.BufferInfo()
                var outputBufferIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                while (outputBufferIndex >= 0) {
                    // 第二个参数为 true，表示将解码后的图像渲染到 Surface 上
                    codec.releaseOutputBuffer(outputBufferIndex, true)
                    outputBufferIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}