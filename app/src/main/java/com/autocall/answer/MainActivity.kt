package com.autocall.answer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.autocall.answer.data.PreferenceManager
import com.autocall.answer.databinding.ActivityMainBinding
import com.autocall.answer.service.WeChatAccessibilityService
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferenceManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        preferenceManager = PreferenceManager.getInstance(this)
        
        setupViews()
        checkPermissions()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
    }

    private fun setupViews() {
        binding.switchAutoAnswer.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !isAccessibilityServiceEnabled()) {
                showEnableServiceDialog()
                binding.switchAutoAnswer.isChecked = false
            } else {
                preferenceManager.setAutoAnswerEnabled(isChecked)
                updateStatusText()
            }
        }

        binding.switchWhitelist.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setWhitelistEnabled(isChecked)
            binding.cardWhitelist.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }

        binding.btnManageWhitelist.setOnClickListener {
            startActivity(Intent(this, WhitelistActivity::class.java))
        }

        binding.switchSchedule.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setScheduleEnabled(isChecked)
            binding.cardSchedule.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }

        binding.textStartTime.setOnClickListener {
            showTimePickerDialog(true)
        }

        binding.textEndTime.setOnClickListener {
            showTimePickerDialog(false)
        }

        binding.btnOpenAccessibility.setOnClickListener {
            openAccessibilitySettings()
        }

        binding.btnOverlayPermission.setOnClickListener {
            requestOverlayPermission()
        }

        updateViewsFromPreferences()
    }

    private fun updateViewsFromPreferences() {
        binding.switchAutoAnswer.isChecked = preferenceManager.isAutoAnswerEnabled()
        binding.switchWhitelist.isChecked = preferenceManager.isWhitelistEnabled()
        binding.switchSchedule.isChecked = preferenceManager.isScheduleEnabled()
        
        binding.cardWhitelist.visibility = 
            if (preferenceManager.isWhitelistEnabled()) android.view.View.VISIBLE else android.view.View.GONE
        binding.cardSchedule.visibility = 
            if (preferenceManager.isScheduleEnabled()) android.view.View.VISIBLE else android.view.View.GONE
        
        updateScheduleDisplay()
        updateStatusText()
    }

    private fun updateStatusText() {
        val isEnabled = preferenceManager.isAutoAnswerEnabled() && isAccessibilityServiceEnabled()
        binding.textStatus.text = if (isEnabled) "服务运行中" else "服务未启用"
        binding.textStatus.setTextColor(
            if (isEnabled) getColor(android.R.color.holo_green_dark)
            else getColor(android.R.color.holo_red_dark)
        )
    }

    private fun updateScheduleDisplay() {
        val startHour = preferenceManager.getScheduleStartHour()
        val startMinute = preferenceManager.getScheduleStartMinute()
        val endHour = preferenceManager.getScheduleEndHour()
        val endMinute = preferenceManager.getScheduleEndMinute()
        
        binding.textStartTime.text = String.format("%02d:%02d", startHour, startMinute)
        binding.textEndTime.text = String.format("%02d:%02d", endHour, endMinute)
    }

    private fun showTimePickerDialog(isStart: Boolean) {
        val hour = if (isStart) preferenceManager.getScheduleStartHour() else preferenceManager.getScheduleEndHour()
        val minute = if (isStart) preferenceManager.getScheduleStartMinute() else preferenceManager.getScheduleEndMinute()
        
        val dialog = android.app.TimePickerDialog(
            this,
            { _, selectedHour, selectedMinute ->
                if (isStart) {
                    preferenceManager.setScheduleTime(
                        selectedHour, selectedMinute,
                        preferenceManager.getScheduleEndHour(),
                        preferenceManager.getScheduleEndMinute()
                    )
                } else {
                    preferenceManager.setScheduleTime(
                        preferenceManager.getScheduleStartHour(),
                        preferenceManager.getScheduleStartMinute(),
                        selectedHour, selectedMinute
                    )
                }
                updateScheduleDisplay()
            },
            hour, minute, true
        )
        dialog.show()
    }

    private fun checkPermissions() {
        if (!Settings.canDrawOverlays(this)) {
            showOverlayPermissionDialog()
        }
        
        if (!isAccessibilityServiceEnabled()) {
            showEnableServiceDialog()
        }
    }

    private fun showOverlayPermissionDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("需要悬浮窗权限")
            .setMessage("为了能够自动接听微信通话，应用需要悬浮窗权限")
            .setPositiveButton("去设置") { _, _ ->
                requestOverlayPermission()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showEnableServiceDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("需要开启无障碍服务")
            .setMessage("请开启AutoCallAnswer无障碍服务，以便自动接听微信通话")
            .setPositiveButton("去设置") { _, _ ->
                openAccessibilitySettings()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityManager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val serviceName = "$packageName/${WeChatAccessibilityService::class.java.canonicalName}"
        return enabledServices.contains(serviceName)
    }

    private fun updateServiceStatus() {
        val isEnabled = isAccessibilityServiceEnabled()
        binding.textServiceStatus.text = if (isEnabled) "已启用" else "未启用"
        binding.textServiceStatus.setTextColor(
            if (isEnabled) getColor(android.R.color.holo_green_dark)
            else getColor(android.R.color.holo_red_dark)
        )
    }
}