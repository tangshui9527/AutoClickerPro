package com.autoclicker.pro.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.autoclicker.pro.R
import com.autoclicker.pro.data.RuleRepository
import com.autoclicker.pro.model.Rule
import com.autoclicker.pro.service.FloatingWindowService
import com.autoclicker.pro.service.GestureService
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var repo: RuleRepository
    private lateinit var adapter: RuleAdapter
    private val rules = mutableListOf<Rule>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = RuleRepository(this)
        rules.addAll(repo.loadAll())

        setupRecyclerView()
        setupButtons()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }

    private fun setupRecyclerView() {
        adapter = RuleAdapter(rules) { rule ->
            repo.delete(rule.id)
            rules.remove(rule)
            adapter.notifyDataSetChanged()
        }
        findViewById<RecyclerView>(R.id.rv_rules).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupButtons() {
        findViewById<MaterialButton>(R.id.btn_accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<MaterialButton>(R.id.btn_overlay).setOnClickListener {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        findViewById<MaterialButton>(R.id.btn_start_service).setOnClickListener {
            if (!isAccessibilityEnabled()) {
                Toast.makeText(this, "请先开启辅助功能权限", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, FloatingWindowService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            Toast.makeText(this, "控制台已启动", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePermissionStatus() {
        val accessibilityOn = isAccessibilityEnabled()
        val overlayOn = Settings.canDrawOverlays(this)

        findViewById<TextView>(R.id.tv_accessibility_status).apply {
            text = if (accessibilityOn) "已开启" else "未开启"
            setTextColor(if (accessibilityOn) 0xFF4CAF50.toInt() else 0xFFF44336.toInt())
        }
        findViewById<TextView>(R.id.tv_overlay_status).apply {
            text = if (overlayOn) "已开启" else "未开启"
            setTextColor(if (overlayOn) 0xFF4CAF50.toInt() else 0xFFF44336.toInt())
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.name == GestureService::class.java.name }
    }

    class RuleAdapter(
        private val rules: List<Rule>,
        private val onDelete: (Rule) -> Unit
    ) : RecyclerView.Adapter<RuleAdapter.VH>() {

        class VH(parent: ViewGroup) : RecyclerView.ViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_rule, parent, false)
        )

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(parent)
        override fun getItemCount() = rules.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val rule = rules[position]
            holder.itemView.findViewById<TextView>(R.id.tv_rule_name).text = rule.name
            holder.itemView.findViewById<TextView>(R.id.tv_rule_info).text =
                "${rule.steps.size}个步骤 · 循环${if (rule.loopCount == 0) "∞" else rule.loopCount.toString()}次"
            holder.itemView.findViewById<ImageButton>(R.id.btn_delete_rule).setOnClickListener {
                onDelete(rule)
            }
        }
    }
}
