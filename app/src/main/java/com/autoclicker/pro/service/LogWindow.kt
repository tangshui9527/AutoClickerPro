package com.autoclicker.pro.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class LogWindow(context: Context, private val wm: WindowManager) {

    private val textView: TextView = TextView(context).apply {
        setBackgroundColor(0xAA000000.toInt())
        setTextColor(0xFF00FF00.toInt())
        textSize = 11f
        setPadding(8, 4, 8, 4)
        text = "就绪"
        maxLines = 4
    }

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.BOTTOM or Gravity.START
        x = 0; y = 100
    }

    init {
        wm.addView(textView, params)
    }

    fun log(msg: String) {
        textView.post { textView.text = msg }
    }

    fun remove() {
        try { wm.removeView(textView) } catch (_: Exception) {}
    }
}
