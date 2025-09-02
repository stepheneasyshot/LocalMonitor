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
                val buffer = ByteArray(65535) // UDP 数据包最大大小
                val packet = DatagramPacket(buffer, buffer.size)

                while (isReceiving) {
                    socket.receive(packet)
                    // 使用 copyOfRange 避免数据不完整
                    val receivedData = packet.data.copyOfRange(0, packet.length)
                    listener.onDataReceived(receivedData, receivedData.size)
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