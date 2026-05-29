package com.autoclicker.pro.service

import android.content.Context
import android.graphics.*
import android.os.Build
import android.util.TypedValue
import android.view.*
import android.widget.*
import com.autoclicker.pro.R
import com.autoclicker.pro.model.Step
import com.autoclicker.pro.model.StepType

class CrosshairManager(private val context: Context, private val wm: WindowManager) {

    private data class SwipeGroup(val viewA: View, val viewB: View, val line: LineView,
                                  val paramsA: WindowManager.LayoutParams, val paramsB: WindowManager.LayoutParams,
                                  val lineParams: WindowManager.LayoutParams)

    private val views = mutableMapOf<String, View>()
    private val swipeGroups = mutableMapOf<String, SwipeGroup>()
    private var swipeColorIndex = 0

    private val swipeColors = intArrayOf(
        0xFF4CAF50.toInt(), 0xFF2196F3.toInt(), 0xFFFF9800.toInt(),
        0xFF9C27B0.toInt(), 0xFFE91E63.toInt(), 0xFF00BCD4.toInt(),
        0xFFFFEB3B.toInt(), 0xFF8BC34A.toInt()
    )

    fun addCrosshair(step: Step) {
        val index = getStepIndex(step)
        val view = createCrosshairView("$index", 0xFFFF5722.toInt())
        val params = createParams(step.params.x.toInt(), step.params.y.toInt())
        setupDrag(view, params, step.id, isPointB = false)
        wm.addView(view, params)
        views[step.id] = view
    }

    fun addSwipeCrosshairs(step: Step) {
        val index = getStepIndex(step)
        val color = swipeColors[swipeColorIndex % swipeColors.size]
        swipeColorIndex++

        val lineView = LineView(context, color)
        val lineParams = createFullscreenParams()
        wm.addView(lineView, lineParams)

        val viewA = createCrosshairView("$index", color)
        val paramsA = createParams(step.params.x.toInt(), step.params.y.toInt())
        setupDrag(viewA, paramsA, step.id, isPointB = false)
        wm.addView(viewA, paramsA)
        views[step.id] = viewA

        val viewB = createCrosshairView("$index", color)
        val paramsB = createParams(step.params.x2.toInt(), step.params.y2.toInt())
        setupDrag(viewB, paramsB, step.id, isPointB = true)
        wm.addView(viewB, paramsB)
        views["${step.id}_b"] = viewB

        val group = SwipeGroup(viewA, viewB, lineView, paramsA, paramsB, lineParams)
        swipeGroups[step.id] = group
        updateLine(group)
    }

    fun removeCrosshair(stepId: String) {
        views.remove(stepId)?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        views.remove("${stepId}_b")?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        swipeGroups.remove(stepId)?.let { try { wm.removeView(it.line) } catch (_: Exception) {} }
        refreshNumbers()
    }

    fun removeAll() {
        views.values.forEach { try { wm.removeView(it) } catch (_: Exception) {} }
        views.clear()
        swipeGroups.values.forEach { try { wm.removeView(it.line) } catch (_: Exception) {} }
        swipeGroups.clear()
        swipeColorIndex = 0
    }

    fun setAllVisible(visible: Boolean) {
        val v = if (visible) View.VISIBLE else View.GONE
        views.values.forEach { it.visibility = v }
        swipeGroups.values.forEach { it.line.visibility = v }
    }

    private fun getStepIndex(step: Step): Int {
        val steps = FloatingWindowService.instance?.executor?.steps ?: return 1
        return steps.indexOf(step) + 1
    }

    private fun refreshNumbers() {
        val steps = FloatingWindowService.instance?.executor?.steps ?: return
        for ((idx, step) in steps.withIndex()) {
            val num = "${idx + 1}"
            views[step.id]?.let { (it as? FrameLayout)?.let { f -> (f.getChildAt(1) as? TextView)?.text = num } }
            views["${step.id}_b"]?.let { (it as? FrameLayout)?.let { f -> (f.getChildAt(1) as? TextView)?.text = num } }
        }
    }

    private fun updateLine(group: SwipeGroup) {
        val half = dpToPx(20)
        val x1 = (group.paramsA.x + half).toFloat()
        val y1 = (group.paramsA.y + half).toFloat()
        val x2 = (group.paramsB.x + half).toFloat()
        val y2 = (group.paramsB.y + half).toFloat()
        group.line.setPoints(x1, y1, x2, y2)
    }

    private fun createCrosshairView(label: String, color: Int): FrameLayout {
        val size = dpToPx(40)
        val frame = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(size, size)
        }
        val img = ImageView(context).apply {
            setImageResource(R.drawable.ic_crosshair)
            setColorFilter(color, PorterDuff.Mode.SRC_IN)
            layoutParams = FrameLayout.LayoutParams(size, size)
        }
        val tv = TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        frame.addView(img)
        frame.addView(tv)
        return frame
    }

    private fun setupDrag(view: View, params: WindowManager.LayoutParams, stepId: String, isPointB: Boolean) {
        var initX = 0; var initY = 0
        var initTouchX = 0f; var initTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x; initY = params.y
                    initTouchX = event.rawX; initTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initTouchX
                    val dy = event.rawY - initTouchY
                    if (dx * dx + dy * dy > 100) moved = true
                    if (moved) {
                        params.x = initX + dx.toInt()
                        params.y = initY + dy.toInt()
                        wm.updateViewLayout(view, params)
                        val centerX = params.x + dpToPx(20)
                        val centerY = params.y + dpToPx(20)
                        updateStepPosition(stepId, centerX.toFloat(), centerY.toFloat(), isPointB)
                        swipeGroups[stepId]?.let { updateLine(it) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val step = FloatingWindowService.instance?.executor?.steps?.find { it.id == stepId }
                        step?.let { showWaitTimeMenu(it) }
                    }
                    true
                }
                else -> true
            }
        }
    }

    private fun showWaitTimeMenu(step: Step) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(20), dpToPx(16), dpToPx(20), dpToPx(12))
            setBackgroundColor(0xF0222222.toInt())
        }
        val label = TextView(context).apply {
            text = "等待时间 (秒)"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val etMin = EditText(context).apply {
            setText(String.format("%.1f", step.params.waitMin / 1000.0))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setHintTextColor(0xAAFFFFFF.toInt())
            hint = "最小"
            layoutParams = LinearLayout.LayoutParams(dpToPx(80), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val dash = TextView(context).apply { text = " ~ "; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f) }
        val etMax = EditText(context).apply {
            setText(String.format("%.1f", step.params.waitMax / 1000.0))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setHintTextColor(0xAAFFFFFF.toInt())
            hint = "最大"
            layoutParams = LinearLayout.LayoutParams(dpToPx(80), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        row.addView(etMin); row.addView(dash); row.addView(etMax)
        container.addView(label); container.addView(row)

        val btn = Button(context).apply { text = "确定"; setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f) }
        container.addView(btn)

        val dialogParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        wm.addView(container, dialogParams)

        btn.setOnClickListener {
            val minSec = etMin.text.toString().toDoubleOrNull()
            val maxSec = etMax.text.toString().toDoubleOrNull()
            if (minSec != null) step.params.waitMin = (minSec * 1000).toLong()
            if (maxSec != null) step.params.waitMax = (maxSec * 1000).toLong()
            try { wm.removeView(container) } catch (_: Exception) {}
        }
    }

    private fun updateStepPosition(stepId: String, x: Float, y: Float, isPointB: Boolean) {
        val executor = FloatingWindowService.instance?.executor ?: return
        val step = executor.steps.find { it.id == stepId } ?: return
        if (isPointB) { step.params.x2 = x; step.params.y2 = y }
        else { step.params.x = x; step.params.y = y }
    }

    private fun createParams(x: Int, y: Int) = WindowManager.LayoutParams(
        dpToPx(40), dpToPx(40),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        this.x = x - dpToPx(20); this.y = y - dpToPx(20)
    }

    private fun createFullscreenParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )

    private fun dpToPx(dp: Int): Int = (dp * context.resources.displayMetrics.density).toInt()

    private class LineView(context: Context, private val color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = this@LineView.color
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = this@LineView.color
            style = Paint.Style.FILL
        }
        private var x1 = 0f; private var y1 = 0f; private var x2 = 0f; private var y2 = 0f

        fun setPoints(x1: Float, y1: Float, x2: Float, y2: Float) {
            this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawLine(x1, y1, x2, y2, paint)
            // 画箭头
            val dx = x2 - x1; val dy = y2 - y1
            val len = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
            if (len < 20f) return
            val ux = dx / len; val uy = dy / len
            val arrowSize = 24f
            val ax = x2 - ux * arrowSize; val ay = y2 - uy * arrowSize
            val px = -uy * arrowSize * 0.4f; val py = ux * arrowSize * 0.4f
            val path = android.graphics.Path().apply {
                moveTo(x2, y2)
                lineTo(ax + px, ay + py)
                lineTo(ax - px, ay - py)
                close()
            }
            canvas.drawPath(path, arrowPaint)
        }
    }
}
