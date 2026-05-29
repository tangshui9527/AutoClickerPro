package com.autoclicker.pro.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.*
import kotlin.coroutines.resume

class GestureService : AccessibilityService() {

    companion object {
        var instance: GestureService? = null
            private set

        val isRunning get() = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    suspend fun click(x: Float, y: Float, duration: Long = 50L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        return dispatchGestureAsync(path, duration)
    }

    suspend fun longPress(x: Float, y: Float, duration: Long = 500L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        return dispatchGestureAsync(path, duration)
    }

    suspend fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, duration: Long = 300L): Boolean {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        return dispatchGestureAsync(path, duration)
    }

    fun pressBack() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun pressHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    fun pressRecents() {
        performGlobalAction(GLOBAL_ACTION_RECENTS)
    }

    private suspend fun dispatchGestureAsync(path: Path, duration: Long): Boolean =
        suspendCancellableCoroutine { cont ->
            val stroke = GestureDescription.StrokeDescription(path, 0, duration)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            val callback = object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(true)
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(false)
                }
            }
            dispatchGesture(gesture, callback, null)
        }
}
