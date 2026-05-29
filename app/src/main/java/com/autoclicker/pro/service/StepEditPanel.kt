package com.autoclicker.pro.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import android.widget.*
import com.autoclicker.pro.R
import com.autoclicker.pro.model.Step
import com.autoclicker.pro.model.StepType

class StepEditPanel(private val context: Context, private val wm: WindowManager) {

    private var view: View? = null

    fun show(step: Step) {
        remove()
        val ctx = android.view.ContextThemeWrapper(context, com.autoclicker.pro.R.style.Theme_AutoClickerPro)
        view = LayoutInflater.from(ctx).inflate(R.layout.layout_step_edit, null)
        val v = view!!

        val title = v.findViewById<TextView>(R.id.tv_title)
        val etWaitMin = v.findViewById<EditText>(R.id.et_wait_min)
        val etWaitMax = v.findViewById<EditText>(R.id.et_wait_max)
        val etCount = v.findViewById<EditText>(R.id.et_count)
        val etDuration = v.findViewById<EditText>(R.id.et_duration)
        val labelDuration = v.findViewById<TextView>(R.id.label_duration)
        val labelSwipe = v.findViewById<TextView>(R.id.label_swipe_duration)
        val etSwipeDuration = v.findViewById<EditText>(R.id.et_swipe_duration)
        val etRemark = v.findViewById<EditText>(R.id.et_remark)
        val btnCancel = v.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = v.findViewById<Button>(R.id.btn_confirm)

        title.text = "编辑${step.type.name}步骤"
        etWaitMin.setText(step.params.waitMin.toString())
        etWaitMax.setText(step.params.waitMax.toString())
        etCount.setText(step.params.count.toString())
        etDuration.setText(step.params.duration.toString())
        etRemark.setText(step.remark)

        if (step.type == StepType.SWIPE) {
            labelSwipe.visibility = View.VISIBLE
            etSwipeDuration.visibility = View.VISIBLE
            etSwipeDuration.setText(step.params.swipeDuration.toString())
            labelDuration.text = "按下时长 (毫秒)"
        }

        if (step.type == StepType.BACK || step.type == StepType.HOME) {
            labelDuration.visibility = View.GONE
            etDuration.visibility = View.GONE
            etCount.visibility = View.GONE
            v.findViewById<TextView>(R.id.et_count)?.visibility = View.GONE
        }

        btnCancel.setOnClickListener { remove() }
        btnConfirm.setOnClickListener {
            step.params.waitMin = etWaitMin.text.toString().toLongOrNull() ?: 500L
            step.params.waitMax = etWaitMax.text.toString().toLongOrNull() ?: 800L
            step.params.count = etCount.text.toString().toIntOrNull() ?: 1
            step.params.duration = etDuration.text.toString().toLongOrNull() ?: 50L
            step.remark = etRemark.text.toString()
            if (step.type == StepType.SWIPE) {
                step.params.swipeDuration = etSwipeDuration.text.toString().toLongOrNull() ?: 300L
            }
            remove()
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        wm.addView(v, params)
    }

    fun remove() {
        view?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        view = null
    }
}
