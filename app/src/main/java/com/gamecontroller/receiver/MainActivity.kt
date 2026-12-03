package com.gamecontroller.receiver

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {
    private lateinit var info: TextView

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
            text = "Запустить Wi-Fi приёмник"
            setOnClickListener {
                ReceiverServer.start(this@MainActivity)
                refresh()
            }
        }

        val stop = Button(this).apply {
            text = "Остановить приёмник"
            setOnClickListener {
                ReceiverServer.stop()
                refresh()
            }
        }

        val note = TextView(this).apply {
            text = "Приёмник получает команды по локальной сети и отображает их в журнале. Автоматическое управление игрой в этой версии пока не реализовано."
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
        refresh()
    }

    private fun refresh() {
        info.text = "Адрес WebSocket: ws://${localIp()}:8765\n" +
            "Приёмник: ${if (ReceiverServer.running) "запущен" else "остановлен"}"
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
}
