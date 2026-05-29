package com.autoclicker.pro.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import android.widget.FrameLayout
import android.widget.Toast

class RecordOverlay {

    companion object {
        private var overlay: View? = null
        private var isRecording = false

        fun toggle(
            context: Context,
            wm: WindowManager,
            onRecord: (x: Float, y: Float, isSwipe: Boolean, x2: Float, y2: Float) -> Unit
        ) {
            if (isRecording) {
                stop(wm, context)
            } else {
                start(context, wm, onRecord)
            }
        }

        private fun start(
            context: Context,
            wm: WindowManager,
            onRecord: (Float, Float, Boolean, Float, Float) -> Unit
        ) {
            isRecording = true
            val view = FrameLayout(context).apply {
                setBackgroundColor(0x33FF0000) // semi-transparent red
            }

            var downX = 0f; var downY = 0f
            var moved = false

            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX; downY = event.rawY
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (dx * dx + dy * dy > 400) moved = true
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (moved) {
                            onRecord(downX, downY, true, event.rawX, event.rawY)
                            Toast.makeText(context, "录制滑动 (${downX.toInt()},${downY.toInt()})→(${event.rawX.toInt()},${event.rawY.toInt()})", Toast.LENGTH_SHORT).show()
                        } else {
                            onRecord(event.rawX, event.rawY, false, 0f, 0f)
                            Toast.makeText(context, "录制点击 (${event.rawX.toInt()},${event.rawY.toInt()})", Toast.LENGTH_SHORT).show()
                        }
                        true
                    }
                    else -> false
                }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )

            wm.addView(view, params)
            overlay = view
            Toast.makeText(context, "录制模式开启 - 点击/滑动屏幕录制步骤\n再次点击录制按钮停止", Toast.LENGTH_LONG).show()
        }

        private fun stop(wm: WindowManager, context: Context) {
            overlay?.let {
                try { wm.removeView(it) } catch (_: Exception) {}
            }
            overlay = null
            isRecording = false
            Toast.makeText(context, "录制模式已关闭", Toast.LENGTH_SHORT).show()
        }
    }
}
