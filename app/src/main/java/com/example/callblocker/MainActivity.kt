package com.example.callblocker

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.text.format.DateFormat
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

/** One simple screen: status, add rules, list of rules, blocked-call log. */
class MainActivity : AppCompatActivity() {

    private lateinit var store: BlockStore
    private lateinit var root: LinearLayout

    private val roleRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { render() }

    private val contactsRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = BlockStore(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        setContentView(ScrollView(this).apply { addView(root) })

        if (!hasContacts()) contactsRequest.launch(Manifest.permission.READ_CONTACTS)
    }

    override fun onResume() {
        super.onResume()
        render()  // refresh the log when coming back to the app
    }

    private fun render() {
        root.removeAllViews()
        heading("Call Blocker", 24f)

        // --- Status ---
        val roleManager = getSystemService(RoleManager::class.java)
        val active = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        text(if (active) "✅ Blocking is ON" else "⚠️ Blocking is OFF. Set this app as your call screening app.")
        if (!active) button("Turn on blocking") {
            roleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        }
        if (!hasContacts()) {
            text("⚠️ Contacts permission is off, so contacts are not protected from prefix blocks.")
            button("Allow contacts") { contactsRequest.launch(Manifest.permission.READ_CONTACTS) }
        }

        // --- Add rules ---
        heading("Add a block")
        val input = EditText(this).apply {
            hint = "Full number or first 6 digits"
            inputType = InputType.TYPE_CLASS_PHONE
        }
        root.addView(input)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(Button(this).apply {
            text = "Block number"
            setOnClickListener {
                val n = NumberRules.cleanNumber(input.text.toString())
                if (n == null) toast("Enter a 10-digit number") else { store.addNumber(n); render() }
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Button(this).apply {
            text = "Block prefix"
            setOnClickListener {
                val p = NumberRules.cleanPrefix(input.text.toString())
                if (p == null) toast("Enter exactly 6 digits (area code + next 3)") else { store.addPrefix(p); render() }
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row)

        root.addView(MaterialSwitch(this).apply {
            text = "Block hidden / private numbers"
            isChecked = store.blockHidden
            setOnCheckedChangeListener { _, on -> store.blockHidden = on }
        })
        text("Your contacts always get through.", small = true)

        // --- Rules ---
        heading("Blocked prefixes")
        if (store.prefixes.isEmpty()) text("None", small = true)
        store.prefixes.sorted().forEach { p ->
            removable(NumberRules.formatPrefix(p)) { store.removePrefix(p) }
        }

        heading("Blocked numbers")
        if (store.numbers.isEmpty()) text("None", small = true)
        store.numbers.sorted().forEach { n ->
            removable(NumberRules.formatNumber(n)) { store.removeNumber(n) }
        }

        // --- Log ---
        heading("Blocked calls")
        val log = store.log()
        if (log.isEmpty()) text("No calls blocked yet", small = true)
        log.forEach { line ->
            val parts = line.split("|")
            if (parts.size == 3) {
                val time = DateFormat.format("MMM d, h:mm a", parts[0].toLongOrNull() ?: 0L)
                text("$time · ${NumberRules.formatNumber(parts[1])} · ${parts[2]}", small = true)
            }
        }
        if (log.isNotEmpty()) button("Clear log") { store.clearLog(); render() }
    }

    // ---------- small UI helpers ----------

    private fun removable(label: String, onRemove: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(TextView(this).apply { text = label; textSize = 16f },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Button(this).apply {
            text = "Remove"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage("Stop blocking $label?")
                    .setPositiveButton("Remove") { _, _ -> onRemove(); render() }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        })
        root.addView(row)
    }

    private fun heading(t: String, size: Float = 18f) = root.addView(TextView(this).apply {
        text = t; textSize = size; setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(20), 0, dp(6))
    })

    private fun text(t: String, small: Boolean = false) = root.addView(TextView(this).apply {
        text = t; textSize = if (small) 14f else 16f; setPadding(0, dp(4), 0, dp(4))
    })

    private fun button(label: String, onClick: () -> Unit) = root.addView(Button(this).apply {
        text = label; setOnClickListener { onClick() }
    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

    private fun hasContacts() =
        checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
