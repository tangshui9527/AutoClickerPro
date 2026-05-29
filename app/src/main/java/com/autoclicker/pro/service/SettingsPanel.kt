package com.autoclicker.pro.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import android.widget.Button
import android.widget.EditText
import com.autoclicker.pro.R
import com.autoclicker.pro.engine.StepExecutor

object SettingsPanel {

    private var view: View? = null

    fun show(context: Context, wm: WindowManager, executor: StepExecutor) {
        remove(wm)
        val ctx = android.view.ContextThemeWrapper(context, com.autoclicker.pro.R.style.Theme_AutoClickerPro)
        val v = LayoutInflater.from(ctx).inflate(R.layout.layout_settings, null)
        view = v

        val etLoopCount = v.findViewById<EditText>(R.id.et_loop_count)
        val etLoopInterval = v.findViewById<EditText>(R.id.et_loop_interval)
        val btnCancel = v.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = v.findViewById<Button>(R.id.btn_confirm)

        etLoopCount.setText(executor.loopCount.toString())
        etLoopInterval.setText(executor.loopInterval.toString())

        btnCancel.setOnClickListener { remove(wm) }
        btnConfirm.setOnClickListener {
            executor.loopCount = etLoopCount.text.toString().toIntOrNull() ?: 0
            executor.loopInterval = etLoopInterval.text.toString().toLongOrNull() ?: 0L
            remove(wm)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        wm.addView(v, params)
    }

    private fun remove(wm: WindowManager) {
        view?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        view = null
    }
}
