package com.gamecontroller.receiver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class GameInputAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: GameInputAccessibilityService? = null }
    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun tapNormalized(x: Float, y: Float) {
        val dm = resources.displayMetrics
        val path = Path().apply {
            moveTo(x.coerceIn(0f, 1f) * dm.widthPixels, y.coerceIn(0f, 1f) * dm.heightPixels)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 65))
            .build()
        dispatchGesture(gesture, null, null)
    }

    // Demo swipe only. Continuous multi-touch FPS sticks are not implemented.
    fun swipeNormalized(x1: Float, y1: Float, x2: Float, y2: Float, duration: Long = 120) {
        val dm = resources.displayMetrics
        val path = Path().apply {
            moveTo(x1.coerceIn(0f, 1f) * dm.widthPixels, y1.coerceIn(0f, 1f) * dm.heightPixels)
            lineTo(x2.coerceIn(0f, 1f) * dm.widthPixels, y2.coerceIn(0f, 1f) * dm.heightPixels)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration.coerceIn(60, 500)))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
