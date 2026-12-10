package com.example.callblocker

/**
 * Number handling for US/Canada (+1) numbers. Pure Kotlin, no Android
 * dependencies, so it can be unit tested on any machine.
 */
object NumberRules {

    /**
     * Turns any written form of a US/Canada number into its 10 digits.
     * "+1 (555) 123-4567", "15551234567" and "555.123.4567" all become "5551234567".
     * Returns null for empty/hidden numbers and numbers that are not 10 digits
     * (international, short codes, etc.).
     */
    fun toNational(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var digits = raw.filter { it.isDigit() }
        if (digits.length == 11 && digits.startsWith("1")) digits = digits.substring(1)
        return if (digits.length == 10) digits else null
    }

    /** Cleans what the user typed as a prefix. Returns 6 digits, or null if invalid. */
    fun cleanPrefix(input: String): String? {
        var digits = input.filter { it.isDigit() }
        if (digits.length == 7 && digits.startsWith("1")) digits = digits.substring(1)
        return if (digits.length == 6) digits else null
    }

    /** Cleans a full number the user typed. Returns 10 digits, or null if invalid. */
    fun cleanNumber(input: String): String? = toNational(input)

    /**
     * Decides whether a (normalised) incoming number should be blocked.
     * Returns a short reason when blocked, or null to let the call through.
     */
    fun blockReason(national: String, numbers: Set<String>, prefixes: Set<String>): String? {
        if (national in numbers) return "Blocked number"
        val prefix = prefixes.firstOrNull { national.startsWith(it) }
        if (prefix != null) return "Prefix ${formatPrefix(prefix)}"
        return null
    }

    fun formatNumber(d: String): String =
        if (d.length == 10) "(${d.substring(0, 3)}) ${d.substring(3, 6)}-${d.substring(6)}" else d

    fun formatPrefix(p: String): String =
        if (p.length == 6) "(${p.substring(0, 3)}) ${p.substring(3)}-xxxx" else p
}
