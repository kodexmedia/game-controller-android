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
