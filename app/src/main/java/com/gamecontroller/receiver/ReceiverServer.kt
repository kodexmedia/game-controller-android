package com.gamecontroller.receiver

import android.content.Context
import android.util.Log
import org.java_websocket.server.WebSocketServer
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.json.JSONObject
import java.net.InetSocketAddress

object ReceiverServer {
    @Volatile var running = false
        private set
    private var server: WebSocketServer? = null

    @Synchronized fun start(context: Context) {
        if (running) return
        server = object : WebSocketServer(InetSocketAddress("0.0.0.0", 8765)) {
            override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
                conn.send(JSONObject().put("type","status").put("message","Android receiver connected").toString())
                Log.i("GameReceiver", "Client connected: ${conn.remoteSocketAddress}")
            }
            override fun onClose(conn: WebSocket, code: Int, reason: String, remote: Boolean) {
                Log.i("GameReceiver", "Client disconnected")
            }
            override fun onMessage(conn: WebSocket, message: String) {
                try {
                    val json = JSONObject(message)
                    if (json.optString("type") != "input") return
                    val kind = json.optString("kind")
                    val key = json.optString("key")
                    val pressed = json.optBoolean("pressed")
                    Log.d("GameReceiver", "input kind=$kind key=$key pressed=$pressed payload=$message")
                    conn.send(JSONObject().put("type","status").put("message","Команда принята: $kind").toString())
                } catch (e: Exception) {
                    Log.e("GameReceiver", "Bad input", e)
                }
            }
            override fun onError(conn: WebSocket?, ex: Exception) { Log.e("GameReceiver", "WebSocket error", ex) }
            override fun onStart() { running = true; Log.i("GameReceiver", "Listening on 8765") }
        }
        server?.start()
    }
    @Synchronized fun stop() {
        try { server?.stop(500) } catch (_: Exception) {}
        server = null
        running = false
    }
}
