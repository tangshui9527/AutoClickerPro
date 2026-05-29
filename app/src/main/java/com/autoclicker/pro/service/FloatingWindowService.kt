package com.autoclicker.pro.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.autoclicker.pro.App
import com.autoclicker.pro.R
import com.autoclicker.pro.data.RuleRepository
import com.autoclicker.pro.engine.StepExecutor
import com.autoclicker.pro.model.*

class FloatingWindowService : Service() {

    companion object {
        var instance: FloatingWindowService? = null
            private set
        const val EXTRA_RULE_ID = "rule_id"
    }

    private lateinit var windowManager: WindowManager
    private lateinit var consoleView: View
    private val crosshairManager by lazy { CrosshairManager(this, windowManager) }
    val executor by lazy { StepExecutor() }
    private lateinit var repo: RuleRepository
    private var currentRuleId: String? = null
    private var expanded = true
    private var logWindow: LogWindow? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        repo = RuleRepository(this)
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showConsole()
        logWindow = LogWindow(this, windowManager)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra(EXTRA_RULE_ID)?.let { ruleId ->
            loadRule(ruleId)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        saveCurrentRule()
        executor.stop()
        crosshairManager.removeAll()
        logWindow?.remove()
        windowManager.removeView(consoleView)
        instance = null
        super.onDestroy()
    }

    fun loadRule(ruleId: String) {
        saveCurrentRule()
        val rule = repo.loadAll().find { it.id == ruleId } ?: return
        currentRuleId = rule.id
        executor.loadRule(rule)
        crosshairManager.removeAll()
        rule.steps.forEach { step ->
            if (step.type == StepType.SWIPE) crosshairManager.addSwipeCrosshairs(step)
            else crosshairManager.addCrosshair(step)
        }
    }

    fun saveCurrentRule() {
        val rule = executor.toRule(currentRuleId)
        currentRuleId = rule.id
        repo.save(rule)
    }

    private fun startForegroundNotification() {
        val notification = NotificationCompat.Builder(this, App.CHANNEL_ID)
            .setContentTitle("自动点击器运行中")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        startForeground(1, notification)
    }

    private fun showConsole() {
        val ctx = android.view.ContextThemeWrapper(this, R.style.Theme_AutoClickerPro)
        consoleView = LayoutInflater.from(ctx).inflate(R.layout.layout_console, null)
        val params = createLayoutParams()
        setupDrag(consoleView, params)
        setupButtons()
        windowManager.addView(consoleView, params)
    }

    private fun setupButtons() {
        val panelExpanded = consoleView.findViewById<LinearLayout>(R.id.panel_expanded)
        val panelExtra = consoleView.findViewById<LinearLayout>(R.id.panel_extra)
        val btnToggle = consoleView.findViewById<ImageButton>(R.id.btn_toggle)
        val btnPlay = consoleView.findViewById<ImageButton>(R.id.btn_play)
        val btnClose = consoleView.findViewById<ImageButton>(R.id.btn_close)
        val btnAddClick = consoleView.findViewById<ImageButton>(R.id.btn_add_click)
        val btnAddSwipe = consoleView.findViewById<ImageButton>(R.id.btn_add_swipe)
        val btnAddLongPress = consoleView.findViewById<ImageButton>(R.id.btn_add_longpress)
        val btnAddBack = consoleView.findViewById<ImageButton>(R.id.btn_add_back)
        val btnRecord = consoleView.findViewById<ImageButton>(R.id.btn_record)
        val btnDelete = consoleView.findViewById<ImageButton>(R.id.btn_delete)
        val btnSave = consoleView.findViewById<ImageButton>(R.id.btn_save)
        val btnSettings = consoleView.findViewById<ImageButton>(R.id.btn_settings)

        btnToggle.setOnClickListener {
            expanded = !expanded
            panelExpanded.visibility = if (expanded) View.VISIBLE else View.GONE
            panelExtra?.visibility = if (expanded) View.VISIBLE else View.GONE
            btnToggle.setImageResource(if (expanded) R.drawable.ic_collapse else R.drawable.ic_expand)
            crosshairManager.setAllVisible(expanded && !executor.isRunning)
        }

        btnPlay.setOnClickListener {
            if (executor.isRunning) {
                executor.stop()
                btnPlay.setImageResource(R.drawable.ic_play)
                crosshairManager.setAllVisible(expanded)
                logWindow?.log("已停止")
            } else {
                if (executor.steps.isEmpty()) {
                    toast("请先添加步骤")
                    return@setOnClickListener
                }
                executor.onStepExecuted = { idx, step ->
                    logWindow?.log("循环${executor.currentLoop} 步骤${idx+1}/${executor.steps.size} ${step.type.name}")
                }
                executor.onComplete = {
                    btnPlay.setImageResource(R.drawable.ic_play)
                    crosshairManager.setAllVisible(expanded)
                    logWindow?.log("执行完成")
                }
                executor.start()
                btnPlay.setImageResource(R.drawable.ic_pause)
                logWindow?.log("开始执行 ${executor.steps.size}个步骤")
            }
        }

        btnClose.setOnClickListener {
            saveCurrentRule()
            stopSelf()
        }

        btnAddClick.setOnClickListener {
            val step = executor.addClickStep()
            crosshairManager.addCrosshair(step)
            toast("添加点击步骤 #${executor.steps.size}")
        }

        btnAddSwipe.setOnClickListener {
            val step = executor.addSwipeStep()
            crosshairManager.addSwipeCrosshairs(step)
            toast("添加滑动步骤 #${executor.steps.size}")
        }

        btnAddLongPress?.setOnClickListener {
            val step = executor.addStep(StepType.LONG_PRESS)
            crosshairManager.addCrosshair(step)
            toast("添加长按步骤 #${executor.steps.size}")
        }

        btnAddBack?.setOnClickListener {
            executor.addStep(StepType.BACK)
            toast("添加返回键步骤 #${executor.steps.size}")
        }

        btnRecord?.setOnClickListener {
            RecordOverlay.toggle(this, windowManager) { x, y, isSwipe, x2, y2 ->
                if (isSwipe) {
                    val step = executor.addSwipeStep(x, y, x2, y2)
                    crosshairManager.addSwipeCrosshairs(step)
                } else {
                    val step = executor.addClickAt(x, y)
                    crosshairManager.addCrosshair(step)
                }
            }
        }

        btnDelete.setOnClickListener {
            val removed = executor.removeLastStep()
            if (removed != null) {
                crosshairManager.removeCrosshair(removed.id)
                toast("删除步骤 剩余${executor.steps.size}个")
            }
        }

        btnDelete.setOnLongClickListener {
            executor.steps.clear()
            crosshairManager.removeAll()
            toast("已清空所有步骤")
            true
        }

        btnSave?.setOnClickListener {
            saveCurrentRule()
            toast("规则已保存")
        }

        btnSettings?.setOnClickListener {
            SettingsPanel.show(this, windowManager, executor)
        }
    }

    private fun setupDrag(view: View, params: WindowManager.LayoutParams) {
        var initX = 0; var initY = 0
        var initTouchX = 0f; var initTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x; initY = params.y
                    initTouchX = event.rawX; initTouchY = event.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initTouchX
                    val dy = event.rawY - initTouchY
                    if (dx * dx + dy * dy > 100) moved = true
                    if (moved) {
                        params.x = initX + dx.toInt()
                        params.y = initY + dy.toInt()
                        windowManager.updateViewLayout(view, params)
                    }
                    moved
                }
                else -> false
            }
        }
    }

    private fun createLayoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 0; y = 200
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
