package com.gamecontroller.receiver

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI

class MainActivity : Activity() {
    private lateinit var info: TextView
    private lateinit var testInfo: TextView
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }

        val title = TextView(this).apply {
            text = "GAME CONTROLLER"
            textSize = 25f
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "WI-FI RECEIVER"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 12)
        }

        info = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 12)
        }

        testInfo = TextView(this).apply {
            text = "Проверка соединения ещё не выполнялась"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 12)
        }

        val start = Button(this).apply {
            text = "ЗАПУСТИТЬ WI-FI ПРИЁМНИК"
            setOnClickListener {
                ReceiverServer.start()
                refresh()
            }
        }

        val stop = Button(this).apply {
            text = "ОСТАНОВИТЬ ПРИЁМНИК"
            setOnClickListener { ReceiverServer.stop(); refresh() }
        }

        val test = Button(this).apply {
            text = "ПРОВЕРИТЬ СОЕДИНЕНИЕ"
            setOnClickListener { runSelfTest() }
        }

        val note = TextView(this).apply {
            text = "Проверка подключает приложение само к себе и отправляет тестовую команду. Успех означает, что Wi-Fi-приёмник принимает сообщения. Управление игровыми касаниями в этой версии пока не реализовано."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(info)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(test)
        layout.addView(testInfo)
        layout.addView(note)
        setContentView(layout)

        ReceiverServer.onStatusChanged = { status ->
            mainHandler.post { if (::info.isInitialized) refresh(status) }
        }
        refresh()
    }

    private fun runSelfTest() {
        if (!ReceiverServer.running) {
            testInfo.text = "Сначала нажми «Запустить Wi-Fi приёмник»"
            return
        }
        testInfo.text = "Проверяем соединение…"
        val client = object : WebSocketClient(URI("ws://127.0.0.1:8765")) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                send(JSONObject().put("type", "input").put("kind", "self_test").put("key", "ping").put("pressed", true).toString())
            }

            override fun onMessage(message: String?) {
                val msg = message ?: ""
                if (msg.contains("Команда принята")) {
                    mainHandler.post { testInfo.text = "✓ УСПЕХ! Приёмник получил тестовую команду." }
                    close()
                }
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                // The test result is displayed when the server acknowledges the test command.
            }

            override fun onError(ex: Exception?) {
                mainHandler.post {
                    testInfo.text = "Ошибка проверки: ${ex?.localizedMessage ?: "нет ответа"}"
                }
            }
        }
        try {
            client.connect()
            mainHandler.postDelayed({
                if (!client.isOpen && testInfo.text == "Проверяем соединение…") {
                    testInfo.text = "Не удалось подключиться. Проверь, что приёмник запущен."
                    try { client.close() } catch (_: Exception) {}
                } else if (client.isOpen && testInfo.text == "Проверяем соединение…") {
                    testInfo.text = "Подключено, ждём ответ приёмника…"
                }
            }, 2500)
            mainHandler.postDelayed({
                if (testInfo.text == "Подключено, ждём ответ приёмника…") {
                    testInfo.text = "Соединение установлено, но ответ не получен."
                    try { client.close() } catch (_: Exception) {}
                }
            }, 6000)
        } catch (e: Exception) {
            testInfo.text = "Ошибка проверки: ${e.localizedMessage ?: e.javaClass.simpleName}"
        }
    }

    private fun refresh(status: String = ReceiverServer.status) {
        info.text = "Адрес WebSocket: ws://${localIp()}:8765\nПриёмник: $status"
    }

    private fun localIp(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .first { it is Inet4Address && !it.isLoopbackAddress }
                .hostAddress ?: "IP неизвестен"
        } catch (_: Exception) {
            "IP неизвестен"
        }
    }

    override fun onResume() {
        super.onResume()
        if (::info.isInitialized) refresh()
    }

    override fun onDestroy() {
        ReceiverServer.onStatusChanged = null
        super.onDestroy()
    }
}
