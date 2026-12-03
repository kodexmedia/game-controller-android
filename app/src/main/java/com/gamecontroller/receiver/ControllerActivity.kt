package com.gamecontroller.receiver

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI
import kotlin.math.hypot

class ControllerActivity : Activity() {
    private var socket: WebSocketClient? = null
    private lateinit var connection: TextView
    private lateinit var address: EditText
    private val navy = Color.rgb(7, 13, 27)
    private val panel = Color.rgb(16, 29, 52)
    private val cyan = Color.rgb(42, 205, 238)
    private val blue = Color.rgb(45, 111, 245)
    private val muted = Color.rgb(157, 176, 204)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = Color.rgb(4, 8, 18)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(14), dp(16), dp(18))
            background = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        }
        val title = label("GAME CONTROLLER", 23f, Color.WHITE, true)
        root.addView(title)
        root.addView(label("ВИРТУАЛЬНЫЙ ПУЛЬТ", 11f, cyan, true), params(0, 5, 0, 12))

        address = EditText(this).apply {
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            hint = "IP приёмника:8765"
            setText("127.0.0.1:8765")
            setPadding(dp(14), 0, dp(14), 0)
            background = rounded(panel, 12, Color.rgb(40, 66, 103))
        }
        root.addView(address, LinearLayout.LayoutParams(-1, dp(48)))
        val connect = button("ПОДКЛЮЧИТЬСЯ", blue, Color.WHITE)
        connect.setOnClickListener { connect() }
        root.addView(connect, params(0, 8, 0, 4))
        connection = label("Не подключено", 12f, muted, false)
        root.addView(connection, params(0, 2, 0, 12))

        val sticks = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val left = JoystickView("MOVE") { x, y -> send("joystick", "move", true, x, y) }
        val right = JoystickView("LOOK") { x, y -> send("joystick", "look", true, x, y) }
        sticks.addView(left, LinearLayout.LayoutParams(0, dp(154), 1f))
        sticks.addView(right, LinearLayout.LayoutParams(0, dp(154), 1f))
        root.addView(sticks, params(0, 0, 0, 12))

        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row1 = buttonRow(grid, listOf("ОГОНЬ" to "fire", "ПРИЦЕЛ" to "aim", "ПРЫЖОК" to "jump"))
        val row2 = buttonRow(grid, listOf("ПРИСЕСТЬ" to "crouch", "ПЕРЕЗАРЯДКА" to "reload", "БЕГ" to "run"))
        root.addView(grid, LinearLayout.LayoutParams(-1, -2))
        root.addView(label("Удерживай кнопку для непрерывного действия. Джойстики реагируют на движение пальца.", 11f, muted, false),
            params(4, 14, 4, 0))
        val scene = FrameLayout(this)
        scene.addView(SpaceBackdropView(this), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        scene.addView(root, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(scene)
    }

    private fun buttonRow(parent: LinearLayout, items: List<Pair<String, String>>) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        items.forEach { (caption, key) ->
            val b = button(caption, panel, Color.WHITE)
            b.textSize = 11f
            b.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> { send("button", key, true); b.alpha = 0.65f }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { send("button", key, false); b.alpha = 1f }
                }
                true
            }
            row.addView(b, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                setMargins(dp(3), dp(4), dp(3), dp(4))
            })
        }
        parent.addView(row)
    }

    private fun connect() {
        try {
            socket?.close()
            val raw = address.text.toString().trim().let { if (it.startsWith("ws://")) it else "ws://$it" }
            val client = object : WebSocketClient(URI(raw)) {
                override fun onOpen(handshakedata: ServerHandshake?) { runOnUiThread { this@ControllerActivity.connection.text = "● Подключено"; this@ControllerActivity.connection.setTextColor(Color.rgb(58,218,158)) } }
                override fun onMessage(message: String?) { runOnUiThread { this@ControllerActivity.connection.text = "● Связь активна · команда принята" } }
                override fun onClose(code: Int, reason: String?, remote: Boolean) { runOnUiThread { this@ControllerActivity.connection.text = "Соединение закрыто"; this@ControllerActivity.connection.setTextColor(muted) } }
                override fun onError(ex: Exception?) { runOnUiThread { this@ControllerActivity.connection.text = "Ошибка подключения: ${ex?.localizedMessage ?: "проверь IP"}"; this@ControllerActivity.connection.setTextColor(Color.rgb(255,115,125)) } }
            }
            socket = client
            this@ControllerActivity.connection.text = "Подключаемся…"
            client.connect()
        } catch (e: Exception) {
            this@ControllerActivity.connection.text = "Неверный адрес: ${e.localizedMessage}"
        }
    }

    private fun send(kind: String, key: String, pressed: Boolean, x: Float = 0f, y: Float = 0f) {
        val data = JSONObject().put("type", "input").put("kind", kind)
            .put("key", key).put("pressed", pressed).put("x", x).put("y", y)
        try { if (socket?.isOpen == true) socket?.send(data.toString()) } catch (_: Exception) {}
    }

    private inner class JoystickView(private val name: String, private val move: (Float, Float) -> Unit) : View(this@ControllerActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var dx = 0f
        private var dy = 0f
        private var active = false
        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val cx = width / 2f; val cy = height / 2f
            val radius = minOf(width, height) * 0.37f
            p.color = Color.rgb(20, 39, 68); c.drawCircle(cx, cy, radius, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = dp(2).toFloat(); p.color = Color.rgb(42, 205, 238)
            c.drawCircle(cx, cy, radius, p); p.style = Paint.Style.FILL
            p.color = Color.rgb(49, 105, 166)
            c.drawCircle(cx + dx * radius * 0.58f, cy + dy * radius * 0.58f, radius * 0.38f, p)
            p.color = muted; p.textSize = dp(10).toFloat(); p.typeface = Typeface.DEFAULT_BOLD
            val w = p.measureText(name); c.drawText(name, cx - w / 2, height - dp(5).toFloat(), p)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            val radius = minOf(width, height) * 0.37f
            val cx = width / 2f; val cy = height / 2f
            when (e.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    var x = (e.x - cx) / radius
                    var y = (e.y - cy) / radius
                    val len = hypot(x.toDouble(), y.toDouble()).toFloat()
                    if (len > 1f) { x /= len; y /= len }
                    dx = x; dy = y; active = true
                    move(dx, dy); invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dx = 0f; dy = 0f; active = false
                    move(0f, 0f); invalidate()
                }
            }
            return true
        }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun button(value: String, color: Int, textColor: Int) = Button(this).apply {
        text = value; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor); background = rounded(color, 13, Color.rgb(38,61,96))
        stateListAnimator = null; minHeight = dp(48)
    }
    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun params(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
    }
    override fun onDestroy() { socket?.close(); super.onDestroy() }
}
