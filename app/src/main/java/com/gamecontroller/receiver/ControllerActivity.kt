package com.gamecontroller.receiver

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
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
    private val landscape get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        window.statusBarColor = navy
        window.navigationBarColor = Color.rgb(4, 8, 18)
        if (landscape) buildLandscape() else buildPortrait()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::connection.isInitialized) {
            if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) buildLandscape()
            else buildPortrait()
        }
    }

    private fun makeRoot(): FrameLayout = FrameLayout(this).apply {
        setBackgroundColor(navy)
        addView(SpaceBackdropView(this@ControllerActivity),
            FrameLayout.LayoutParams(-1, -1))
    }

    private fun makeHeader(compact: Boolean): LinearLayout {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        header.addView(label("GAME CONTROLLER", if (compact) 18f else 23f, Color.WHITE, true))
        header.addView(label("ВИРТУАЛЬНЫЙ ПУЛЬТ", if (compact) 9f else 11f, cyan, true),
            LinearLayout.LayoutParams(-1, dp(if (compact) 18 else 24)))
        return header
    }

    private fun makeConnectionPanel(compact: Boolean): LinearLayout {
        val panelRow = LinearLayout(this).apply {
            orientation = if (compact) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            setSingleLine(true)
            textSize = if (compact) 12f else 14f
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            hint = "IP приёмника:8765"
            setText("127.0.0.1:8765")
            setPadding(dp(14), 0, dp(14), 0)
            background = rounded(this@ControllerActivity.panel, 12, Color.rgb(40, 66, 103))
        }
        val connect = button("ПОДКЛЮЧИТЬСЯ", blue, Color.WHITE).apply {
            textSize = if (compact) 10f else 12f
            setOnClickListener { connect() }
        }
        connection = label("Не подключено", if (compact) 10f else 12f, muted, false)
        if (compact) {
            panelRow.addView(address, LinearLayout.LayoutParams(0, dp(42), 1.1f).apply {
                setMargins(0, 0, dp(6), 0)
            })
            panelRow.addView(connect, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                setMargins(dp(4), 0, dp(6), 0)
            })
            panelRow.addView(connection, LinearLayout.LayoutParams(0, dp(42), 0.9f))
        } else {
            panelRow.addView(address, LinearLayout.LayoutParams(-1, dp(48)))
            panelRow.addView(connect, params(0, 8, 0, 4))
            panelRow.addView(connection, params(0, 2, 0, 8))
        }
        return panelRow
    }

    private fun buildPortrait() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(14), dp(16), dp(18))
        }
        root.addView(makeHeader(false))
        root.addView(makeConnectionPanel(false))
        root.addView(makeSticks(154, false), params(0, 0, 0, 12))
        root.addView(makeButtonGrid(false), LinearLayout.LayoutParams(-1, -2))
        root.addView(label("Удерживай кнопку для непрерывного действия. Джойстики реагируют на движение пальца.",
            11f, muted, false), params(4, 14, 4, 0))
        val scene = makeRoot()
        scene.addView(root, FrameLayout.LayoutParams(-1, -1))
        setContentView(scene)
    }

    private fun buildLandscape() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(makeHeader(true), LinearLayout.LayoutParams(dp(175), dp(48)))
        top.addView(makeConnectionPanel(true), LinearLayout.LayoutParams(0, dp(44), 1f).apply {
            setMargins(dp(8), 0, 0, 0)
        })
        root.addView(top, LinearLayout.LayoutParams(-1, dp(50)))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        playArea.addView(makeJoystick("MOVE"), LinearLayout.LayoutParams(0, -1, 1.05f))
        playArea.addView(makeButtonGrid(true), LinearLayout.LayoutParams(0, -1, 1.15f))
        playArea.addView(makeJoystick("LOOK"), LinearLayout.LayoutParams(0, -1, 1.05f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))
        val scene = makeRoot()
        scene.addView(root, FrameLayout.LayoutParams(-1, -1))
        setContentView(scene)
    }

    private fun makeSticks(heightDp: Int, horizontal: Boolean): LinearLayout {
        val sticks = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        sticks.addView(makeJoystick("MOVE"), LinearLayout.LayoutParams(0, dp(heightDp), 1f))
        sticks.addView(makeJoystick("LOOK"), LinearLayout.LayoutParams(0, dp(heightDp), 1f))
        return sticks
    }

    private fun makeJoystick(name: String): JoystickView =
        JoystickView(name) { x, y, active -> send("joystick", name.lowercase(), active, x, y) }

    private fun makeButtonGrid(compact: Boolean): LinearLayout {
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val h = if (compact) 0 else 58
        val row1 = listOf("ОГОНЬ" to "fire", "ПРИЦЕЛ" to "aim", "ПРЫЖОК" to "jump")
        val row2 = listOf("ПРИСЕСТЬ" to "crouch", "ПЕРЕЗАРЯДКА" to "reload", "БЕГ" to "run")
        addButtonRow(grid, row1, compact, h)
        addButtonRow(grid, row2, compact, h)
        return grid
    }

    private fun addButtonRow(parent: LinearLayout, items: List<Pair<String, String>>, compact: Boolean, height: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        items.forEach { (caption, key) ->
            val b = button(caption, panel, Color.WHITE).apply {
                textSize = if (compact) 10f else 11f
                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> { send("button", key, true); alpha = 0.68f }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { send("button", key, false); alpha = 1f }
                    }
                    true
                }
            }
            val lp = if (compact) LinearLayout.LayoutParams(0, dp(54), 1f).apply {
                setMargins(dp(3), dp(5), dp(3), dp(5))
            } else LinearLayout.LayoutParams(0, dp(height), 1f).apply {
                setMargins(dp(3), dp(4), dp(3), dp(4))
            }
            row.addView(b, lp)
        }
        parent.addView(row, LinearLayout.LayoutParams(-1, if (compact) 0 else -2).apply {
            if (compact) weight = 1f
        })
    }

    private fun connect() {
        try {
            socket?.close()
            val raw = address.text.toString().trim().let { if (it.startsWith("ws://")) it else "ws://$it" }
            val client = object : WebSocketClient(URI(raw)) {
                override fun onOpen(handshakedata: ServerHandshake?) {
                    runOnUiThread { this@ControllerActivity.connection.text = "● Подключено"; this@ControllerActivity.connection.setTextColor(Color.rgb(58,218,158)) }
                }
                override fun onMessage(message: String?) {
                    runOnUiThread { this@ControllerActivity.connection.text = "● Связь активна · команда принята" }
                }
                override fun onClose(code: Int, reason: String?, remote: Boolean) {
                    runOnUiThread { this@ControllerActivity.connection.text = "Соединение закрыто"; this@ControllerActivity.connection.setTextColor(muted) }
                }
                override fun onError(ex: Exception?) {
                    runOnUiThread { this@ControllerActivity.connection.text = "Ошибка подключения: ${ex?.localizedMessage ?: "проверь IP"}"; this@ControllerActivity.connection.setTextColor(Color.rgb(255,115,125)) }
                }
            }
            socket = client
            connection.text = "Подключаемся…"
            client.connect()
        } catch (e: Exception) {
            connection.text = "Неверный адрес: ${e.localizedMessage}"
        }
    }

    private fun send(kind: String, key: String, pressed: Boolean, x: Float = 0f, y: Float = 0f) {
        val data = JSONObject().put("type", "input").put("kind", kind)
            .put("key", key).put("pressed", pressed).put("x", x).put("y", y)
        try { if (socket?.isOpen == true) socket?.send(data.toString()) } catch (_: Exception) {}
    }

    private inner class JoystickView(private val name: String, private val move: (Float, Float, Boolean) -> Unit) : View(this@ControllerActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var dx = 0f
        private var dy = 0f
        private var pointerDown = false

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.39f
            // Soft outer guide ring and dark fixed base.
            p.style = Paint.Style.FILL
            p.color = Color.argb(34, 42, 205, 238)
            c.drawCircle(cx, cy, radius * 1.16f, p)
            p.color = Color.rgb(17, 34, 61)
            c.drawCircle(cx, cy, radius, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = dp(2).toFloat()
            p.color = cyan
            c.drawCircle(cx, cy, radius, p)
            p.strokeWidth = dp(1).toFloat()
            p.color = Color.argb(95, 119, 177, 216)
            c.drawCircle(cx, cy, radius * 0.66f, p)
            c.drawLine(cx - radius * 0.72f, cy, cx + radius * 0.72f, cy, p)
            c.drawLine(cx, cy - radius * 0.72f, cx, cy + radius * 0.72f, p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(36, 70, 108)
            c.drawCircle(cx, cy, radius * 0.34f, p)
            // Thumb knob moves inside the base and springs back to center on release.
            val knobX = cx + dx * radius * 0.56f
            val knobY = cy + dy * radius * 0.56f
            p.color = if (pointerDown) Color.rgb(88, 178, 238) else Color.rgb(57, 126, 190)
            c.drawCircle(knobX, knobY, radius * 0.31f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = dp(2).toFloat()
            p.color = Color.argb(180, 148, 221, 255)
            c.drawCircle(knobX, knobY, radius * 0.31f, p)
            p.style = Paint.Style.FILL
            p.color = muted
            p.textSize = dp(if (landscape) 9 else 10).toFloat()
            p.typeface = Typeface.DEFAULT_BOLD
            val labelWidth = p.measureText(name)
            c.drawText(name, cx - labelWidth / 2f, height - dp(3).toFloat(), p)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val radius = minOf(width, height) * 0.39f
            val cx = width / 2f
            val cy = height / 2f
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    var x = (e.x - cx) / (radius * 0.72f)
                    var y = (e.y - cy) / (radius * 0.72f)
                    val len = hypot(x.toDouble(), y.toDouble()).toFloat()
                    if (len > 1f) { x /= len; y /= len }
                    dx = x
                    dy = y
                    pointerDown = true
                    move(dx, dy, true)
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dx = 0f
                    dy = 0f
                    pointerDown = false
                    move(0f, 0f, false)
                    invalidate()
                }
            }
            return true
        }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(value: String, color: Int, textColor: Int) = Button(this).apply {
        text = value
        textSize = 12f
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = rounded(color, 13, Color.rgb(38,61,96))
        stateListAnimator = null
        minHeight = dp(42)
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun params(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
    }

    override fun onDestroy() {
        socket?.close()
        super.onDestroy()
    }
}
