package com.autocall.answer.data

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager private constructor(context: Context) {
    
    companion object {
        private const val PREF_NAME = "auto_call_answer_prefs"
        private const val KEY_AUTO_ANSWER_ENABLED = "auto_answer_enabled"
        private const val KEY_WHITELIST_ENABLED = "whitelist_enabled"
        private const val KEY_WHITELIST = "whitelist"
        private const val KEY_ANSWER_UNKNOWN = "answer_unknown_contacts"
        private const val KEY_SCHEDULE_ENABLED = "schedule_enabled"
        private const val KEY_SCHEDULE_START_HOUR = "schedule_start_hour"
        private const val KEY_SCHEDULE_START_MINUTE = "schedule_start_minute"
        private const val KEY_SCHEDULE_END_HOUR = "schedule_end_hour"
        private const val KEY_SCHEDULE_END_MINUTE = "schedule_end_minute"
        
        @Volatile
        private var instance: PreferenceManager? = null
        
        fun getInstance(context: Context): PreferenceManager {
            return instance ?: synchronized(this) {
                instance ?: PreferenceManager(context.applicationContext).also { 
                    instance = it 
                }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isAutoAnswerEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUTO_ANSWER_ENABLED, false)
    }

    fun setAutoAnswerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ANSWER_ENABLED, enabled).apply()
    }

    fun isWhitelistEnabled(): Boolean {
        return prefs.getBoolean(KEY_WHITELIST_ENABLED, false)
    }

    fun setWhitelistEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WHITELIST_ENABLED, enabled).apply()
    }

    fun getWhitelist(): Set<String> {
        return prefs.getStringSet(KEY_WHITELIST, emptySet()) ?: emptySet()
    }

    fun setWhitelist(whitelist: Set<String>) {
        prefs.edit().putStringSet(KEY_WHITELIST, whitelist).apply()
    }

    fun addToWhitelist(name: String) {
        val whitelist = getWhitelist().toMutableSet()
        whitelist.add(name)
        setWhitelist(whitelist)
    }

    fun removeFromWhitelist(name: String) {
        val whitelist = getWhitelist().toMutableSet()
        whitelist.remove(name)
        setWhitelist(whitelist)
    }

    fun isAnswerUnknownContacts(): Boolean {
        return prefs.getBoolean(KEY_ANSWER_UNKNOWN, true)
    }

    fun setAnswerUnknownContacts(answer: Boolean) {
        prefs.edit().putBoolean(KEY_ANSWER_UNKNOWN, answer).apply()
    }

    fun isScheduleEnabled(): Boolean {
        return prefs.getBoolean(KEY_SCHEDULE_ENABLED, false)
    }

    fun setScheduleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCHEDULE_ENABLED, enabled).apply()
    }

    fun getScheduleStartHour(): Int {
        return prefs.getInt(KEY_SCHEDULE_START_HOUR, 8)
    }

    fun getScheduleStartMinute(): Int {
        return prefs.getInt(KEY_SCHEDULE_START_MINUTE, 0)
    }

    fun getScheduleEndHour(): Int {
        return prefs.getInt(KEY_SCHEDULE_END_HOUR, 22)
    }

    fun getScheduleEndMinute(): Int {
        return prefs.getInt(KEY_SCHEDULE_END_MINUTE, 0)
    }

    fun setScheduleTime(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) {
        prefs.edit()
            .putInt(KEY_SCHEDULE_START_HOUR, startHour)
            .putInt(KEY_SCHEDULE_START_MINUTE, startMinute)
            .putInt(KEY_SCHEDULE_END_HOUR, endHour)
            .putInt(KEY_SCHEDULE_END_MINUTE, endMinute)
            .apply()
    }
}