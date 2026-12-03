package com.gamecontroller.receiver

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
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
            text = "GAME CONTROLLER\nANDROID RECEIVER"
            textSize = 22f
            gravity = Gravity.CENTER
        }
        info = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        val enable = Button(this).apply {
            text = "Открыть настройки специальных возможностей"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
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
        layout.addView(title); layout.addView(info); layout.addView(enable); layout.addView(start); layout.addView(stop)
        setContentView(layout)
        refresh()
    }
    private fun refresh() {
        info.text = "Адрес приёмника: ws://${localIp()}:8765\n" +
            "Сервер: ${if (ReceiverServer.running) "запущен" else "остановлен"}\n" +
            "Сервис управления: ${if (GameInputAccessibilityService.instance != null) "доступен" else "не включён"}"
    }
    private fun localIp(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .first { it is Inet4Address && !it.isLoopbackAddress }.hostAddress ?: "IP неизвестен"
        } catch (_: Exception) { "IP неизвестен" }
    }
    override fun onResume() { super.onResume(); if (::info.isInitialized) refresh() }
}
