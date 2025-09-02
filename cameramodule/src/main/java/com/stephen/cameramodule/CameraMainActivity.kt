package com.stephen.cameramodule

import android.Manifest
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraMainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "CameraMainActivity"
    }

    private lateinit var previewView: PreviewView

    private lateinit var analyzer: LocalNetworkAnalyzer

    // 在类或对象的某个地方定义
    private lateinit var cameraExecutor: ExecutorService

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            // 所有权限都已授予
            Log.d(TAG, "onCreate: 所有权限都已授予")
            startCamera()
        } else {
            // 至少有一个权限被拒绝
            Log.d(TAG, "onCreate: 至少有一个权限被拒绝")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: ")
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)

        requestPermissions()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun requestPermissions() {
        val permissions = arrayOf(Manifest.permission.CAMERA)
        requestPermissionLauncher.launch(permissions)
    }

    // 伪代码示例
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        // 在 onCreate() 或类似的方法中初始化
        cameraExecutor = Executors.newSingleThreadExecutor()

        analyzer = LocalNetworkAnalyzer(
            targetIp = "172.20.10.3",
            targetPort = 5000
        )

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // 绑定预览用例
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            // 绑定图像分析用例
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build().also {
                    it.setAnalyzer(cameraExecutor, analyzer)
                }

            // 选择摄像头，这里以默认后置摄像头为例
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                // 在重新绑定用例前解绑
                cameraProvider.unbindAll()

                // 绑定用例到生命周期
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
            } catch (exc: Exception) {
                // 错误处理
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestory")
        cameraExecutor.shutdown()
        analyzer.release()
    }
}