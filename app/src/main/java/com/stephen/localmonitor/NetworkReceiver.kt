package com.stephen.localmonitor

// NetworkReceiver.kt
import java.net.DatagramPacket
import java.net.DatagramSocket
import kotlin.concurrent.thread

class NetworkReceiver(private val listener: DataListener) {

    private val port = 5000 // 确保端口与发送端一致
    private var isReceiving = false

    interface DataListener {
        fun onDataReceived(data: ByteArray, size: Int)
    }

    fun startReceiving() {
        isReceiving = true
        thread(start = true) {
            try {
                val socket = DatagramSocket(port)
                val buffer = ByteArray(65535) // 预分配的缓冲区
                val packet = DatagramPacket(buffer, buffer.size)

                while (isReceiving) {
                    socket.receive(packet)
                    val receivedLength = packet.length

                    // 直接将缓冲区数据传递给监听器
                    listener.onDataReceived(packet.data, receivedLength)
                }
                socket.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stopReceiving() {
        isReceiving = false
    }
}