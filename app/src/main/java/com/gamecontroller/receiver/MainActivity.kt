package com.gamecontroller.receiver

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {
    private lateinit var info: TextView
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
            setPadding(0, 20, 0, 20)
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

        val note = TextView(this).apply {
            text = "После запуска статус изменится на «Запущен». Если порт занят или возникнет ошибка, она появится здесь. Эта версия принимает команды по Wi-Fi, но пока не управляет игровыми касаниями."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(info)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(note)
        setContentView(layout)

        ReceiverServer.onStatusChanged = { status ->
            mainHandler.post { if (::info.isInitialized) refresh(status) }
        }
        refresh()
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
