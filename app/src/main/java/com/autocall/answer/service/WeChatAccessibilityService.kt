package com.autocall.answer.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.autocall.answer.data.PreferenceManager
import com.autocall.answer.utils.ContactHelper

class WeChatAccessibilityService : AccessibilityService() {
    
    companion object {
        var isServiceEnabled = false
        private const val WECHAT_PACKAGE = "com.tencent.mm"
        private const val TAG = "WeChatAccessibilityService"
    }

    private lateinit var preferenceManager: PreferenceManager
    private var isProcessing = false

    override fun onCreate() {
        super.onCreate()
        preferenceManager = PreferenceManager.getInstance(this)
        isServiceEnabled = true
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceEnabled = false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        
        if (!preferenceManager.isAutoAnswerEnabled()) {
            return
        }

        if (!isWithinSchedule()) {
            return
        }

        if (event.packageName != WECHAT_PACKAGE) {
            return
        }

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                handleWeChatCall()
            }
        }
    }

    override fun onInterrupt() {
    }

    private fun handleWeChatCall() {
        if (isProcessing) return
        
        val rootNode = rootInActiveWindow ?: return
        
        try {
            if (isIncomingCall(rootNode)) {
                val callerName = extractCallerName(rootNode)
                
                if (shouldAutoAnswer(callerName)) {
                    if (findAndClickAnswerButton(rootNode)) {
                        isProcessing = true
                        showToast("已自动接听${callerName ?: "微信"}通话")
                        
                        rootInActiveWindow?.refresh()
                        isProcessing = false
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun isIncomingCall(node: AccessibilityNodeInfo): Boolean {
        val callIndicators = listOf(
            "邀请你视频通话",
            "邀请你语音通话",
            "视频通话",
            "语音通话",
            "来电",
            "邀请视频聊天"
        )
        
        return findTextInNode(node, callIndicators)
    }

    private fun findTextInNode(node: AccessibilityNodeInfo, texts: List<String>): Boolean {
        for (text in texts) {
            val nodes = node.findAccessibilityNodeInfosByText(text)
            if (nodes.isNotEmpty()) {
                return true
            }
        }
        
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (findTextInNode(child, texts)) {
                return true
            }
        }
        
        return false
    }

    private fun extractCallerName(node: AccessibilityNodeInfo): String? {
        val possibleNames = mutableListOf<String>()
        
        fun traverseNode(n: AccessibilityNodeInfo) {
            if (n.text != null && n.text.isNotEmpty()) {
                val text = n.text.toString()
                if (text.length in 2..20 && !text.contains("邀请") && !text.contains("通话")) {
                    possibleNames.add(text)
                }
            }
            
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { traverseNode(it) }
            }
        }
        
        traverseNode(node)
        
        return possibleNames.firstOrNull()
    }

    private fun shouldAutoAnswer(callerName: String?): Boolean {
        val whitelistEnabled = preferenceManager.isWhitelistEnabled()
        
        if (!whitelistEnabled) {
            return true
        }
        
        if (callerName == null) {
            return preferenceManager.isAnswerUnknownContacts()
        }
        
        val whitelist = preferenceManager.getWhitelist()
        return whitelist.any { 
            it.contains(callerName, ignoreCase = true) || 
            callerName.contains(it, ignoreCase = true) 
        }
    }

    private fun findAndClickAnswerButton(rootNode: AccessibilityNodeInfo): Boolean {
        val buttonTexts = listOf(
            "接听",
            "接听视频",
            "接听语音",
            "接受",
            "绿色按钮"
        )
        
        for (text in buttonTexts) {
            val nodes = rootNode.findAccessibilityNodeInfosByText(text)
            for (node in nodes) {
                if (clickNode(node)) {
                    return true
                }
            }
        }
        
        if (findAndClickByDescription(rootNode)) {
            return true
        }
        
        return findAndClickByPosition(rootNode)
    }

    private fun findAndClickByDescription(node: AccessibilityNodeInfo): Boolean {
        val descriptions = listOf("接听", "接受", "answer")
        
        fun findNodeWithDescription(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            n.contentDescription?.let { desc ->
                if (descriptions.any { desc.toString().contains(it, ignoreCase = true) }) {
                    return n
                }
            }
            
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { child ->
                    findNodeWithDescription(child)?.let { return it }
                }
            }
            return null
        }
        
        return findNodeWithDescription(node)?.let { clickNode(it) } ?: false
    }

    private fun findAndClickByPosition(rootNode: AccessibilityNodeInfo): Boolean {
        val bounds = Rect()
        rootNode.getBoundsInScreen(bounds)
        
        val leftButtonX = bounds.width() * 0.25f
        val rightButtonX = bounds.width() * 0.75f
        val buttonY = bounds.height() * 0.7f
        
        if (performClick(rightButtonX, rightButtonX + 100, buttonY, buttonY + 100)) {
            return true
        }
        
        return performClick(leftButtonX, leftButtonX + 100, buttonY, buttonY + 100)
    }

    private fun clickNode(node: AccessibilityNodeInfo): Boolean {
        return when {
            node.isClickable -> {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                true
            }
            node.isCheckable -> {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                true
            }
            else -> {
                var parent = node.parent
                while (parent != null) {
                    if (parent.isClickable) {
                        parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        return true
                    }
                    parent = parent.parent
                }
                false
            }
        }
    }

    private fun performClick(x: Float, endX: Float, y: Float, endY: Float): Boolean {
        val path = Path()
        path.moveTo(x, y)
        path.lineTo(endX, endY)
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        
        return dispatchGesture(gesture, null, null)
    }

    private fun isWithinSchedule(): Boolean {
        val scheduleEnabled = preferenceManager.isScheduleEnabled()
        
        if (!scheduleEnabled) {
            return true
        }
        
        val startHour = preferenceManager.getScheduleStartHour()
        val startMinute = preferenceManager.getScheduleStartMinute()
        val endHour = preferenceManager.getScheduleEndHour()
        val endMinute = preferenceManager.getScheduleEndMinute()
        
        val calendar = java.util.Calendar.getInstance()
        val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(java.util.Calendar.MINUTE)
        
        val currentMinutes = currentHour * 60 + currentMinute
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute
        
        return if (startMinutes <= endMinutes) {
            currentMinutes in startMinutes..endMinutes
        } else {
            currentMinutes >= startMinutes || currentMinutes <= endMinutes
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}