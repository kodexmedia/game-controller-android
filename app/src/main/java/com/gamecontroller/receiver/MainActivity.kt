package com.gamecontroller.receiver

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI

class MainActivity : Activity() {
    private lateinit var statusTitle: TextView
    private lateinit var statusSubtitle: TextView
    private lateinit var statusDot: View
    private lateinit var addressText: TextView
    private lateinit var testInfo: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var contentScroll: ScrollView
    private val handler = Handler(Looper.getMainLooper())
    private val navy = Color.rgb(3, 8, 23)
    private val panel = Color.rgb(10, 19, 40)
    private val cyan = Color.rgb(53, 232, 255)
    private val violet = Color.rgb(166, 77, 255)
    private val muted = Color.rgb(157, 174, 202)
    private val green = Color.rgb(70, 225, 160)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = Color.rgb(3, 7, 18)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(4, 15, 38), navy, Color.rgb(13, 5, 35)))
        }
        contentScroll = ScrollView(this).apply {
            clipToPadding = false
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        contentScroll.addView(body)
        body.addView(makeHeader(), margin(-1, 0, 0, 0, 18))

        val statusCard = glassCard().apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(15)) }
        val statusRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val wifi = text("⌁", 38f, cyan, true).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(13, 42, 67), 16, cyan)
        }
        statusRow.addView(wifi, LinearLayout.LayoutParams(dp(58), dp(58)))
        val statusTexts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        statusDot = View(this).apply { background = rounded(green, 20) }
        titleRow.addView(statusDot, LinearLayout.LayoutParams(dp(8), dp(8)))
        statusTitle = text("Приёмник остановлен", 14f, Color.WHITE, true).apply { setPadding(dp(7), 0, 0, 0) }
        titleRow.addView(statusTitle)
        statusTexts.addView(titleRow)
        statusSubtitle = text("Ожидает запуска", 12f, muted)
        statusTexts.addView(statusSubtitle, margin(-1, 5, 0, 0, 0))
        statusRow.addView(statusTexts, LinearLayout.LayoutParams(0, -2, 1f))
        statusRow.addView(text("🎮", 42f, Color.WHITE), LinearLayout.LayoutParams(dp(66), dp(58)))
        statusCard.addView(statusRow)

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(5, 13, 29), 12, Color.rgb(36, 67, 102))
            setPadding(dp(12), dp(10), dp(10), dp(10))
        }
        val addressColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addressColumn.addView(text("АДРЕС ПОДКЛЮЧЕНИЯ", 9f, muted, true))
        addressText = text("ws://…:8765", 13f, cyan, true)
        addressColumn.addView(addressText, margin(-1, 4, 0, 0, 0))
        addressRow.addView(addressColumn, LinearLayout.LayoutParams(0, -2, 1f))
        addressRow.addView(text("▢", 23f, cyan, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Game Controller address", addressText.text))
                testInfo.text = "Адрес скопирован"; testInfo.setTextColor(green)
            }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        statusCard.addView(addressRow, margin(-1, 14, 0, 0, 0))
        body.addView(statusCard, margin(-1, 0, 0, 0, 20))

        body.addView(section("УПРАВЛЕНИЕ ПРИЁМНИКОМ"), margin(-1, 0, 0, 0, 10))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startButton = actionButton("▶  ЗАПУСТИТЬ", true).apply { setOnClickListener { ReceiverServer.start(); refresh() } }
        stopButton = actionButton("■  ОСТАНОВИТЬ", false).apply { setOnClickListener { ReceiverServer.stop(); refresh() } }
        controls.addView(startButton, LinearLayout.LayoutParams(0, dp(54), 1f).apply { setMargins(0, 0, dp(6), 0) })
        controls.addView(stopButton, LinearLayout.LayoutParams(0, dp(54), 1f).apply { setMargins(dp(6), 0, 0, 0) })
        body.addView(controls, margin(-1, 0, 0, 0, 20))

        val testCard = glassCard().apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(15)) }
        val testHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        testHeader.addView(text("🚀", 28f, Color.WHITE), LinearLayout.LayoutParams(dp(42), dp(40)))
        testHeader.addView(text("Тест соединения", 17f, Color.WHITE, true))
        testCard.addView(testHeader)
        testCard.addView(text("Проверим, что приёмник принимает команды", 12f, muted), margin(-1, 7, 0, 14, 0))
        testCard.addView(actionButton("ПРОВЕРИТЬ СОЕДИНЕНИЕ", true).apply { setOnClickListener { runSelfTest() } },
            LinearLayout.LayoutParams(-1, dp(50)))
        testInfo = text("Проверка ещё не выполнялась", 12f, muted).apply { gravity = Gravity.CENTER }
        testCard.addView(testInfo, margin(-1, 12, 0, 0, 0))
        body.addView(testCard, margin(-1, 0, 0, 16, 0))
        body.addView(text("Для отправки игровых касаний включи службу Game Controller Touch Service в настройках специальных возможностей.", 11f, muted).apply {
            gravity = Gravity.CENTER; setPadding(dp(8), dp(3), dp(8), dp(8))
        })
        page.addView(contentScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(makeBottomNavigation(), LinearLayout.LayoutParams(-1, dp(66)))
        setContentView(page)
        ReceiverServer.onStatusChanged = { handler.post { refresh(it) } }
        refresh()
    }

    private fun makeHeader(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(text("🎮", 27f, Color.WHITE).apply {
            gravity = Gravity.CENTER; background = rounded(Color.rgb(10, 34, 61), 14, cyan)
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        names.addView(text("GAME CONTROLLER", 17f, Color.WHITE, true).apply { letterSpacing = .07f })
        names.addView(text("WI-FI RECEIVER  •  VERSION 0.5", 9f, cyan, true).apply { letterSpacing = .08f },
            margin(-1, 3, 0, 0, 0))
        row.addView(names, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("⚙", 25f, muted).apply {
            gravity = Gravity.CENTER; setOnClickListener { openAccessibilitySettings() }
        }, LinearLayout.LayoutParams(dp(42), dp(44)))
        return row
    }

    private fun makeBottomNavigation(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(9, 17, 36), Color.rgb(5, 10, 25))).apply {
                setStroke(dp(1), Color.rgb(27, 50, 83))
            }
        }
        val items = listOf("⌂" to "Главная", "◉" to "Контроллер", "⌁" to "Подключение", "⚙" to "Настройки")
        items.forEachIndexed { index, item ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setOnClickListener {
                    when (index) {
                        0 -> contentScroll.smoothScrollTo(0, 0)
                        1 -> startActivity(Intent(this@MainActivity, ControllerActivity::class.java))
                        2 -> contentScroll.smoothScrollTo(0, dp(120))
                        3 -> openAccessibilitySettings()
                    }
                }
            }
            val tint = if (index == 0) cyan else muted
            cell.addView(text(item.first, 20f, tint, true))
            cell.addView(text(item.second, 9f, tint))
            bar.addView(cell, LinearLayout.LayoutParams(0, -1, 1f))
        }
        return bar
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun runSelfTest() {
        if (!ReceiverServer.running) {
            testInfo.text = "Сначала запусти Wi-Fi-приёмник"
            testInfo.setTextColor(Color.rgb(255, 190, 90)); return
        }
        testInfo.text = "Проверяем соединение…"; testInfo.setTextColor(cyan)
        val client = object : WebSocketClient(URI("ws://127.0.0.1:8765")) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                send(JSONObject().put("type", "input").put("kind", "self_test").put("key", "ping").put("pressed", true).toString())
            }
            override fun onMessage(message: String?) {
                if (message?.contains("Тестовая команда принята") == true) handler.post {
                    testInfo.text = "✓ УСПЕХ! Приёмник получил тестовую команду."
                    testInfo.setTextColor(green); close()
                }
            }
            override fun onClose(code: Int, reason: String?, remote: Boolean) {}
            override fun onError(ex: Exception?) {
                handler.post { testInfo.text = "Ошибка: ${ex?.localizedMessage ?: "нет ответа"}"; testInfo.setTextColor(Color.rgb(255, 115, 125)) }
            }
        }
        try {
            client.connect()
            handler.postDelayed({
                if (!client.isOpen && testInfo.text == "Проверяем соединение…") {
                    testInfo.text = "Не удалось подключиться. Проверь запуск приёмника."
                    testInfo.setTextColor(Color.rgb(255, 115, 125))
                    try { client.close() } catch (_: Exception) {}
                }
            }, 4000)
        } catch (e: Exception) {
            testInfo.text = "Ошибка: ${e.localizedMessage ?: e.javaClass.simpleName}"
            testInfo.setTextColor(Color.rgb(255, 115, 125))
        }
    }

    private fun refresh(status: String = ReceiverServer.status) {
        val active = status == "Запущен"
        statusTitle.text = if (active) "Приёмник активен" else "Приёмник остановлен"
        statusSubtitle.text = if (active) "Готов к подключению" else "Запусти приёмник для подключения"
        statusDot.background = rounded(if (active) green else Color.rgb(255, 190, 90), 20)
        addressText.text = "ws://${localIp()}:8765"
        startButton.isEnabled = !active; startButton.alpha = if (active) .48f else 1f
        stopButton.isEnabled = active; stopButton.alpha = if (active) 1f else .48f
    }

    private fun glassCard() = LinearLayout(this).apply {
        background = rounded(panel, 22, Color.rgb(35, 75, 116)); elevation = dp(5).toFloat()
    }
    private fun section(value: String) = text(value, 11f, cyan, true).apply { letterSpacing = .13f }
    private fun actionButton(value: String, primary: Boolean) = Button(this).apply {
        text = value; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; letterSpacing = .035f
        setTextColor(if (primary) Color.rgb(3, 12, 30) else Color.WHITE)
        background = if (primary) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(cyan, violet)).apply {
            cornerRadius = dp(15).toFloat()
        } else rounded(Color.rgb(13, 23, 43), 15, Color.rgb(57, 77, 111))
        stateListAnimator = null; minHeight = dp(48); setPadding(dp(8), dp(5), dp(8), dp(5))
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun margin(width: Int, l: Int, t: Int, r: Int, b: Int) =
        LinearLayout.LayoutParams(width, -2).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }
    private fun localIp(): String = try {
        NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .first { it is Inet4Address && !it.isLoopbackAddress }.hostAddress ?: "IP неизвестен"
    } catch (_: Exception) { "IP неизвестен" }
    override fun onResume() { super.onResume(); if (::addressText.isInitialized) refresh() }
    override fun onDestroy() { ReceiverServer.onStatusChanged = null; super.onDestroy() }
}
