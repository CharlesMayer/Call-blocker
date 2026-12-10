package com.example.callblocker

import android.content.Context

/** Saves block rules and the blocked-call log on the phone. */
class BlockStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("call_blocker", Context.MODE_PRIVATE)

    var numbers: Set<String>
        get() = prefs.getStringSet(KEY_NUMBERS, emptySet())!!.toSet()
        private set(value) = prefs.edit().putStringSet(KEY_NUMBERS, value).apply()

    var prefixes: Set<String>
        get() = prefs.getStringSet(KEY_PREFIXES, emptySet())!!.toSet()
        private set(value) = prefs.edit().putStringSet(KEY_PREFIXES, value).apply()

    var blockHidden: Boolean
        get() = prefs.getBoolean(KEY_HIDDEN, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDDEN, value).apply()

    fun addNumber(n: String) { numbers = numbers + n }
    fun removeNumber(n: String) { numbers = numbers - n }
    fun addPrefix(p: String) { prefixes = prefixes + p }
    fun removePrefix(p: String) { prefixes = prefixes - p }

    /** Log entries, newest first. Each is "timeMillis|number|reason". */
    fun log(): List<String> =
        prefs.getString(KEY_LOG, "")!!.split("\n").filter { it.isNotBlank() }

    @Synchronized
    fun addLog(number: String, reason: String) {
        val entry = "${System.currentTimeMillis()}|${number.replace("|", "")}|$reason"
        val updated = (listOf(entry) + log()).take(MAX_LOG)
        prefs.edit().putString(KEY_LOG, updated.joinToString("\n")).apply()
    }

    fun clearLog() = prefs.edit().remove(KEY_LOG).apply()

    private companion object {
        const val KEY_NUMBERS = "numbers"
        const val KEY_PREFIXES = "prefixes"
        const val KEY_HIDDEN = "block_hidden"
        const val KEY_LOG = "log"
        const val MAX_LOG = 200
    }
}
