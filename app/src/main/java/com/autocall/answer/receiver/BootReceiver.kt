package com.autocall.answer.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autocall.answer.data.PreferenceManager
import com.autocall.answer.service.AutoAnswerService

class BootReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val preferenceManager = PreferenceManager.getInstance(context)
            if (preferenceManager.isAutoAnswerEnabled()) {
                AutoAnswerService.start(context)
            }
        }
    }
}