package com.example.callblocker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

/**
 * Android hands every incoming call to this service before the phone rings.
 * Order of checks: contacts always allowed -> blocked numbers -> blocked prefixes.
 */
class CallBlockerService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val allow = CallResponse.Builder().build()

        if (details.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(details, allow)
            return
        }

        val reason = try {
            decide(details.handle?.schemeSpecificPart)
        } catch (e: Exception) {
            Log.e(TAG, "Screening failed, letting call through", e)
            null
        }

        if (reason == null) {
            respondToCall(details, allow)
        } else {
            val block = CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)      // still shows in the phone's call history
                .setSkipNotification(true)  // no missed-call notification
                .build()
            respondToCall(details, block)
        }
    }

    /** Returns why the call should be blocked, or null to allow it. */
    private fun decide(raw: String?): String? {
        val store = BlockStore(this)
        val national = NumberRules.toNational(raw)

        if (raw.isNullOrBlank()) {
            return if (store.blockHidden) "Hidden number".also { store.addLog("Hidden", it) } else null
        }
        if (isContact(this, raw)) return null
        if (national == null) return null  // not a US/Canada number: leave it alone

        val reason = NumberRules.blockReason(national, store.numbers, store.prefixes)
        if (reason != null) store.addLog(national, reason)
        return reason
    }

    private fun isContact(context: Context, number: String): Boolean {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)
        )
        context.contentResolver.query(
            uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null
        )?.use { return it.count > 0 }
        return false
    }

    private companion object { const val TAG = "CallBlocker" }
}
