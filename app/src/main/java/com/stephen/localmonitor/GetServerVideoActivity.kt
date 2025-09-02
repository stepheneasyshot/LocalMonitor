package com.stephen.localmonitor

import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class GetServerVideoActivity : AppCompatActivity(), SurfaceHolder.Callback {
    private lateinit var serverVideoSurfaceView: SurfaceView
    private lateinit var serverVideoSurfaceHolder: SurfaceHolder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_get_server_video)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        serverVideoSurfaceView = findViewById(R.id.server_video_surface_view)
        serverVideoSurfaceHolder = serverVideoSurfaceView.holder
        serverVideoSurfaceHolder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        // 当 SurfaceView 准备好接收视频数据时调用
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // 当 SurfaceView 的格式或尺寸发生变化时调用
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // 当 SurfaceView 被销毁时调用
    }
}