package com.gamecontroller.receiver

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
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
    private lateinit var info: TextView
    private lateinit var statusTitle: TextView
    private lateinit var statusDot: TextView
    private lateinit var testInfo: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private val mainHandler = Handler(Looper.getMainLooper())

    private val bg = Color.rgb(7, 13, 27)
    private val panel = Color.rgb(15, 27, 49)
    private val muted = Color.rgb(151, 170, 198)
    private val cyan = Color.rgb(42, 205, 238)
    private val blue = Color.rgb(45, 111, 245)
    private val green = Color.rgb(58, 218, 158)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = Color.rgb(4, 8, 18)
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(24))
            background = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        val brand = TextView(this).apply {
            text = "GAME CONTROLLER"
            textSize = 25f
            letterSpacing = 0.12f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(brand, matchWrap())

        val subtitle = TextView(this).apply {
            text = "WI-FI RECEIVER  •  VERSION 0.3"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        root.addView(subtitle, margin(matchWrap(), 6, 0, 0, 24))

        val statusCard = card()
        statusCard.orientation = LinearLayout.VERTICAL
        statusCard.setPadding(dp(18), dp(18), dp(18), dp(18))
        val statusHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = TextView(this).apply {
            text = "●"
            textSize = 18f
            setTextColor(green)
        }
        statusHeader.addView(statusDot, wrap())
        statusTitle = TextView(this).apply {
            text = "ПРИЁМНИК ОСТАНОВЛЕН"
            textSize = 13f
            letterSpacing = 0.06f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(9), 0, 0, 0)
        }
        statusHeader.addView(statusTitle, wrap())
        statusCard.addView(statusHeader)

        info = TextView(this).apply {
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }
        statusCard.addView(info, matchWrap())
        root.addView(statusCard, margin(matchWrap(), 0, 0, 0, 18))

        val controllerButton = actionButton("ОТКРЫТЬ ИГРОВОЙ ПУЛЬТ", blue, Color.WHITE)
        controllerButton.setOnClickListener {
            startActivity(android.content.Intent(this, ControllerActivity::class.java))
        }
        root.addView(controllerButton, margin(matchWidth(), 0, 0, 0, 10))

        val accessibilityButton = actionButton("ВКЛЮЧИТЬ УПРАВЛЕНИЕ КАСАНИЯМИ", Color.rgb(31, 48, 76), Color.WHITE)
        accessibilityButton.setOnClickListener {
            startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(accessibilityButton, margin(matchWidth(), 0, 0, 0, 18))

        val actionsLabel = sectionLabel("УПРАВЛЕНИЕ ПРИЁМНИКОМ")
        root.addView(actionsLabel, margin(matchWrap(), 0, 0, 0, 10))

        startButton = actionButton("ЗАПУСТИТЬ ПРИЁМНИК", cyan, Color.rgb(3, 22, 42))
        startButton.setOnClickListener {
            ReceiverServer.start()
            refresh()
        }
        root.addView(startButton, margin(matchWidth(), 0, 0, 0, 10))

        stopButton = actionButton("ОСТАНОВИТЬ ПРИЁМНИК", Color.rgb(31, 48, 76), Color.WHITE)
        stopButton.setOnClickListener { ReceiverServer.stop(); refresh() }
        root.addView(stopButton, margin(matchWidth(), 0, 0, 0, 22))

        val testCard = card()
        testCard.orientation = LinearLayout.VERTICAL
        testCard.setPadding(dp(18), dp(18), dp(18), dp(18))
        testCard.addView(sectionLabel("ТЕСТ СОЕДИНЕНИЯ"), matchWrap())
        val testDescription = TextView(this).apply {
            text = "Проверим, что приёмник принимает команды."
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(7), 0, dp(14))
        }
        testCard.addView(testDescription, matchWrap())
        val test = actionButton("ПРОВЕРИТЬ СОЕДИНЕНИЕ", blue, Color.WHITE)
        test.setOnClickListener { runSelfTest() }
        testCard.addView(test, matchWidth())
        testInfo = TextView(this).apply {
            text = "Проверка ещё не выполнялась"
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(13), 0, 0)
        }
        testCard.addView(testInfo, matchWrap())
        root.addView(testCard, margin(matchWrap(), 0, 0, 0, 18))

        val note = TextView(this).apply {
            text = "ВАЖНО\nДля отправки касаний включи службу Game Controller Touch Service в настройках специальных возможностей. Сейчас доступны пробные одиночные касания и свайпы; точность зависит от расположения кнопок в игре."
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(8), dp(5), dp(8), 0)
        }
        root.addView(note, matchWrap())

        val scene = FrameLayout(this)
        scene.addView(SpaceBackdropView(this), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        scene.addView(scroll, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(scene)
        ReceiverServer.onStatusChanged = { status ->
            mainHandler.post { if (::info.isInitialized) refresh(status) }
        }
        refresh()
    }

    private fun runSelfTest() {
        if (!ReceiverServer.running) {
            testInfo.text = "Сначала запусти Wi-Fi-приёмник"
            testInfo.setTextColor(Color.rgb(255, 190, 90))
            return
        }
        testInfo.text = "Проверяем соединение…"
        testInfo.setTextColor(cyan)
        val client = object : WebSocketClient(URI("ws://127.0.0.1:8765")) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                send(JSONObject().put("type", "input").put("kind", "self_test").put("key", "ping").put("pressed", true).toString())
            }

            override fun onMessage(message: String?) {
                val msg = message ?: ""
                if (msg.contains("Тестовая команда принята")) {
                    mainHandler.post {
                        testInfo.text = "✓ УСПЕХ! Приёмник получил тестовую команду."
                        testInfo.setTextColor(green)
                    }
                    close()
                }
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {}

            override fun onError(ex: Exception?) {
                mainHandler.post {
                    testInfo.text = "Ошибка: ${ex?.localizedMessage ?: "нет ответа"}"
                    testInfo.setTextColor(Color.rgb(255, 115, 125))
                }
            }
        }
        try {
            client.connect()
            mainHandler.postDelayed({
                if (!client.isOpen && testInfo.text == "Проверяем соединение…") {
                    testInfo.text = "Не удалось подключиться. Проверь запуск приёмника."
                    testInfo.setTextColor(Color.rgb(255, 115, 125))
                    try { client.close() } catch (_: Exception) {}
                } else if (client.isOpen && testInfo.text == "Проверяем соединение…") {
                    testInfo.text = "Подключено, ждём ответ…"
                }
            }, 2500)
            mainHandler.postDelayed({
                if (testInfo.text == "Подключено, ждём ответ…") {
                    testInfo.text = "Соединение есть, но ответ не получен."
                    testInfo.setTextColor(Color.rgb(255, 190, 90))
                    try { client.close() } catch (_: Exception) {}
                }
            }, 6000)
        } catch (e: Exception) {
            testInfo.text = "Ошибка: ${e.localizedMessage ?: e.javaClass.simpleName}"
            testInfo.setTextColor(Color.rgb(255, 115, 125))
        }
    }

    private fun refresh(status: String = ReceiverServer.status) {
        info.text = "АДРЕС ДЛЯ ПОДКЛЮЧЕНИЯ\nws://${localIp()}:8765"
        val active = status == "Запущен"
        statusTitle.text = if (active) "ПРИЁМНИК АКТИВЕН" else status.uppercase()
        statusDot.setTextColor(if (active) green else Color.rgb(255, 190, 90))
        startButton.isEnabled = !active
        startButton.alpha = if (active) 0.55f else 1f
        stopButton.isEnabled = active
        stopButton.alpha = if (active) 1f else 0.55f
    }

    private fun card() = LinearLayout(this).apply {
        background = rounded(panel, 22, Color.rgb(29, 54, 88), 1)
        elevation = dp(3).toFloat()
    }

    private fun sectionLabel(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        letterSpacing = 0.12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(cyan)
    }

    private fun actionButton(label: String, color: Int, textColor: Int) = Button(this).apply {
        text = label
        textSize = 13f
        letterSpacing = 0.04f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        isAllCaps = false
        background = rounded(color, 15)
        minHeight = dp(54)
        stateListAnimator = null
        elevation = dp(2).toFloat()
        setPadding(dp(12), dp(8), dp(12), dp(8))
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null, strokeWidth: Int = 1) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(strokeWidth), stroke)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun wrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private fun matchWrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private fun matchWidth() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(54))
    private fun margin(p: LinearLayout.LayoutParams, l: Int, t: Int, r: Int, b: Int) = p.apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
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
