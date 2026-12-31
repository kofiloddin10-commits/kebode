package com.example.data.remote

import android.util.Log
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.MediaAction
import com.example.data.model.ModifierKey
import com.example.data.model.MouseButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

class WifiSocketController {
    private val writeMutex = Mutex()
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    suspend fun connect(host: String, port: Int) = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) {
            _connectionStatus.value = ConnectionStatus.Error("ল্যাপটপের IP অ্যাড্রেস লিখুন।")
            return@withContext
        }
        if (port !in 1024..65535) {
            _connectionStatus.value = ConnectionStatus.Error("সঠিক পোর্ট নাম্বার দিন (1024–65535)।")
            return@withContext
        }

        disconnectInternal()
        _connectionStatus.value = ConnectionStatus.Connecting("$cleanHost:$port")

        try {
            val newSocket = Socket()
            newSocket.tcpNoDelay = true
            newSocket.connect(InetSocketAddress(cleanHost, port), 4500)
            val newWriter = BufferedWriter(OutputStreamWriter(newSocket.getOutputStream(), Charsets.UTF_8))
            socket = newSocket
            writer = newWriter
            _connectionStatus.value = ConnectionStatus.Connected(
                "$cleanHost:$port",
                ConnectionMode.WIFI
            )
            sendJson(JSONObject().put("t", "ping"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("WifiSocket", "Connect failed: ${e.message}")
            disconnectInternal()
            _connectionStatus.value = ConnectionStatus.Error(
                "সংযোগ ব্যর্থ হয়েছে ($cleanHost:$port)। ল্যাপটপে KeyLink সার্ভার চালু আছে কি না এবং একই Wi-Fi তে আছেন কি না দেখুন।"
            )
        }
    }

    suspend fun sendKey(keyName: String, modifiers: Set<ModifierKey>) {
        val payload = JSONObject().apply {
            put("t", "key")
            put("k", keyName)
            if (modifiers.isNotEmpty()) {
                val arr = JSONArray()
                modifiers.forEach { arr.put(it.wireName) }
                put("m", arr)
            }
        }
        sendJson(payload)
    }

    suspend fun sendText(text: String) {
        if (text.isEmpty()) return
        val payload = JSONObject().apply {
            put("t", "text")
            put("v", text)
        }
        sendJson(payload)
    }

    suspend fun sendMouseMove(dx: Int, dy: Int) {
        val payload = JSONObject().apply {
            put("t", "move")
            put("dx", dx)
            put("dy", dy)
        }
        sendJson(payload)
    }

    suspend fun sendMouseClick(button: MouseButton) {
        val payload = JSONObject().apply {
            put("t", "click")
            put("b", button.wireName)
        }
        sendJson(payload)
    }

    suspend fun sendScroll(dy: Int) {
        val payload = JSONObject().apply {
            put("t", "scroll")
            put("dy", dy)
        }
        sendJson(payload)
    }

    suspend fun sendMedia(action: MediaAction) {
        val payload = JSONObject().apply {
            put("t", "media")
            put("k", action.wireName)
        }
        sendJson(payload)
    }

    private suspend fun sendJson(json: JSONObject) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val out = writer ?: return@withLock
            try {
                out.write(json.toString())
                out.newLine()
                out.flush()
            } catch (e: Exception) {
                Log.w("WifiSocket", "Write failed: ${e.message}")
                disconnectInternal()
                _connectionStatus.value = ConnectionStatus.Error("Wi-Fi সংযোগ বিচ্ছিন্ন হয়েছে।")
            }
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            disconnectInternal()
            _connectionStatus.value = ConnectionStatus.Disconnected
        }
    }

    private fun disconnectInternal() {
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        writer = null
        socket = null
    }
}
