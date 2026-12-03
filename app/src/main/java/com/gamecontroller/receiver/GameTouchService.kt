package com.gamecontroller.receiver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * User-authorized Android accessibility bridge for simple touch gestures.
 * Coordinates are normalized to the active display (0.0..1.0).
 */
class GameTouchService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun tapNormalized(x: Float, y: Float, durationMs: Long = 65L): Boolean {
        val size = displaySize()
        val px = (x.coerceIn(0f, 1f) * size.first).coerceIn(1f, size.first - 1f)
        val py = (y.coerceIn(0f, 1f) * size.second).coerceIn(1f, size.second - 1f)
        val path = Path().apply { moveTo(px, py) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs.coerceIn(40L, 500L)))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun swipeNormalized(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long = 180L): Boolean {
        val size = displaySize()
        val path = Path().apply {
            moveTo(x1.coerceIn(0f, 1f) * size.first, y1.coerceIn(0f, 1f) * size.second)
            lineTo(x2.coerceIn(0f, 1f) * size.first, y2.coerceIn(0f, 1f) * size.second)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs.coerceIn(60L, 1000L)))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performGameButton(key: String): Boolean {
        val point = when (key.lowercase()) {
            "fire" -> 0.93f to 0.55f
            "aim" -> 0.91f to 0.75f
            "jump" -> 0.88f to 0.34f
            "crouch" -> 0.77f to 0.86f
            "reload" -> 0.68f to 0.43f
            "run" -> 0.25f to 0.67f
            else -> return false
        }
        return tapNormalized(point.first, point.second)
    }

    /**
     * Directional drag prototype. This uses Android accessibility gestures,
     * not a hardware gamepad axis. New gesture updates can replace an active
     * gesture; simultaneous multi-touch is not guaranteed by this bridge.
     */
    fun performJoystick(key: String, x: Float, y: Float): Boolean {
        val center = when (key.lowercase()) {
            "move" -> 0.15f to 0.78f
            "look" -> 0.78f to 0.78f
            else -> return false
        }
        val magnitude = kotlin.math.hypot(x.toDouble(), y.toDouble()).toFloat()
        if (magnitude < 0.06f) return true
        val nx = x.coerceIn(-1f, 1f)
        val ny = y.coerceIn(-1f, 1f)
        val scale = if (key.equals("move", true)) 0.085f else 0.13f
        val targetX = (center.first + nx * scale).coerceIn(0.02f, 0.98f)
        val targetY = (center.second + ny * scale).coerceIn(0.02f, 0.98f)
        return swipeNormalized(center.first, center.second, targetX, targetY, 420L)
    }

    fun releaseJoystick(key: String): Boolean =
        key.equals("move", true) || key.equals("look", true)

    private fun displaySize(): Pair<Float, Float> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        return Pair(metrics.widthPixels.toFloat(), metrics.heightPixels.toFloat())
    }

    companion object {
        @Volatile var instance: GameTouchService? = null
            private set
    }
}
