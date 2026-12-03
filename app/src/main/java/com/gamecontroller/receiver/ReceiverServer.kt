package com.gamecontroller.receiver

import android.util.Log
import org.java_websocket.server.WebSocketServer
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.json.JSONObject
import java.net.InetSocketAddress

object ReceiverServer {
    @Volatile var running = false
        private set
    @Volatile var status: String = "Остановлен"
        private set
    @Volatile var onStatusChanged: ((String) -> Unit)? = null
    private var server: WebSocketServer? = null

    private fun updateStatus(value: String) {
        status = value
        onStatusChanged?.invoke(value)
    }

    @Synchronized fun start() {
        if (running || status == "Запускается…") return
        updateStatus("Запускается…")
        try {
            val newServer = object : WebSocketServer(InetSocketAddress("0.0.0.0", 8765)) {
                override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
                    conn.send(JSONObject().put("type", "status").put("message", "Android receiver connected").toString())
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
                        val x = json.optDouble("x", 0.0).toFloat().coerceIn(-1f, 1f)
                        val y = json.optDouble("y", 0.0).toFloat().coerceIn(-1f, 1f)

                        val touch = GameTouchService.instance
                        val isSelfTest = kind == "self_test"
                        val executed = if (isSelfTest) {
                            true
                        } else if (touch == null) {
                            false
                        } else {
                            when {
                                kind == "button" && pressed -> touch.performGameButton(key)
                                kind == "joystick" && pressed -> touch.performJoystick(key, x, y)
                                kind == "joystick" && !pressed -> touch.releaseJoystick(key)
                                else -> true
                            }
                        }

                        val messageText = when {
                            isSelfTest -> "Тестовая команда принята"
                            touch == null -> "Команда получена; включи службу касаний"
                            kind == "joystick" && !pressed -> "Стик отпущен: $key"
                            executed -> "Жест отправлен: $key"
                            else -> "Не удалось отправить касание"
                        }
                        Log.d("GameReceiver", "input kind=$kind key=$key pressed=$pressed x=$x y=$y executed=$executed")
                        conn.send(JSONObject()
                            .put("type", "status")
                            .put("message", messageText)
                            .put("executed", executed)
                            .toString())
                    } catch (e: Exception) {
                        Log.e("GameReceiver", "Bad input", e)
                        try {
                            conn.send(JSONObject().put("type", "error").put("message", e.localizedMessage ?: "Bad input").toString())
                        } catch (_: Exception) {}
                    }
                }

                override fun onError(conn: WebSocket?, ex: Exception) {
                    Log.e("GameReceiver", "WebSocket error", ex)
                    updateStatus("Ошибка: ${ex.localizedMessage ?: "не удалось запустить сервер"}")
                }

                override fun onStart() {
                    running = true
                    Log.i("GameReceiver", "Listening on 8765")
                    updateStatus("Запущен")
                }
            }
            server = newServer
            newServer.start()
        } catch (e: Exception) {
            running = false
            server = null
            Log.e("GameReceiver", "Cannot start WebSocket server", e)
            updateStatus("Ошибка: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    @Synchronized fun stop() {
        val oldServer = server
        server = null
        running = false
        try {
            oldServer?.stop(500)
            updateStatus("Остановлен")
        } catch (e: Exception) {
            Log.e("GameReceiver", "Cannot stop server", e)
            updateStatus("Ошибка остановки: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }
}
