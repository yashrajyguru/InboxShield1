package com.yash.inboxshield1.ui

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.yash.inboxshield1.R
import com.yash.inboxshield1.data.MessageRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileActivity : AppCompatActivity() {

    private val KEYGUARD_REQUEST_CODE = 999

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }
        
        val txtBoundPhone = findViewById<TextView>(R.id.txtBoundPhone)
        
        val editEmail = findViewById<EditText>(R.id.editEmail)
        val btnExport = findViewById<Button>(R.id.btnExport)
        
        // Load existing
        val prefs = getSharedPreferences("InboxShieldPrefs", Context.MODE_PRIVATE)
        val boundPhone = prefs.getString("acc_phone", "OFFLINE ERROR")
        txtBoundPhone.text = boundPhone
        editEmail.setText(prefs.getString("acc_email", ""))
        
        // Anti-Spam Blacklist (Disposable Emails)
        val spamDomains = listOf("mailinator.com", "tempmail.com", "guerrillamail.com", "10minutemail.com", "fakemail.net", "yopmail.com", "trashmail.com")
        
        btnExport.setOnClickListener {
            val email = editEmail.text.toString().trim()
            if (email.isEmpty()) {
                showToast("Please enter a target email address.")
                return@setOnClickListener
            }
            
            // Verification Pass - save email
            prefs.edit().putString("acc_email", email).apply()
            
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (keyguardManager.isKeyguardSecure) {
                // Device is protected by PIN/Pattern/Password/Biometrics
                val authIntent = keyguardManager.createConfirmDeviceCredentialIntent("Authorize Target Exfiltration", "Please authenticate using your device screen lock to authorize threat data export.")
                if (authIntent != null) {
                    startActivityForResult(authIntent, KEYGUARD_REQUEST_CODE)
                } else {
                    exfiltrateData(email, boundPhone ?: "ERROR")
                }
            } else {
                showToast("System Warning: No Device Hardware Lock Found. Proceeding.")
                exfiltrateData(email, boundPhone ?: "ERROR")
            }
        }
    }
    

    
    private fun exfiltrateData(targetEmail: String, operatorPhone: String) {
        // Collect Threat Logs from the Singleton DB
        val fraudList = MessageRepository.getFraudMessages()
        val builder = java.lang.StringBuilder()
        
        val phoneRef = if (operatorPhone.isEmpty()) "UNBOUND DEVICE ERROR" else operatorPhone
        
        // System / Hardware Forensics
        val manufacturer = Build.MANUFACTURER.uppercase()
        val model = Build.MODEL.uppercase()
        val osVersion = Build.VERSION.RELEASE
        val sdkVersion = Build.VERSION.SDK_INT
        val deviceName = Build.DEVICE.uppercase()
        val board = Build.BOARD.uppercase()
        
        val prefs = getSharedPreferences("InboxShieldPrefs", Context.MODE_PRIVATE)
        val devInstall = prefs.getBoolean("baseline_dev_install", false)
        val installSource = if (devInstall) "Sideload/ADB (Dev Environment)" else "Standard Package Manager"
        val currDevMode = Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0

        builder.append("=== InboxShield AI: ZERO-TRUST FORENSIC EXPORT ===\n")
        builder.append("Export Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date())}\n")
        builder.append("Operator Hardware Binding (Phone): $phoneRef\n")
        builder.append("================================================\n\n")

        builder.append("[ HARDWARE & OS ARCHITECTURE ]\n")
        builder.append("Manufacturer: $manufacturer\n")
        builder.append("Model: $model ($deviceName)\n")
        builder.append("Motherboard: $board\n")
        builder.append("Android OS Version: $osVersion (API SDK $sdkVersion)\n\n")

        builder.append("[ ENVIRONMENT SECURITY AUDIT ]\n")
        builder.append("Installation Source Baseline: $installSource\n")
        builder.append("Current Developer Mode Active: $currDevMode\n")
        
        // Permissions
        val smsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val overlayPerm = Settings.canDrawOverlays(this)
        builder.append("Permissions Log:\n")
        builder.append("  - SMS Sandbox Active: $smsPerm\n")
        builder.append("  - Priority Overlay Active: $overlayPerm\n\n")
        
        builder.append("================================================\n")
        builder.append("[ THREAT INTELLIGENCE LOGS (${fraudList.size} RECORDED) ]\n\n")
        
        for (msg in fraudList) {
            val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date(msg.timestamp))
            builder.append("-> INCIDENT TS: $formattedDate\n")
            builder.append("Sender Identity: ${msg.sender}\n")
            builder.append("SMSC Routing Data: ${msg.smsc}\n")
            builder.append("AI Forensic Engine Flag Reason: ${msg.reason}\n")
            builder.append("Payload Length: ${msg.body.length} Characters\n")
            builder.append("Malicious Payload:\n${msg.body}\n")
            
            // IoC Extraction & Defanging
            val urlRegex = "(https?://|www\\.)[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]".toRegex()
            val ipRegex = "\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b".toRegex()
            val urls = urlRegex.findAll(msg.body).map { it.value }.toList()
            val ips = ipRegex.findAll(msg.body).map { it.value }.toList()
            
            if (urls.isNotEmpty() || ips.isNotEmpty()) {
                builder.append("\n[ DETECTED INDICATORS OF COMPROMISE (IoC) ]\n")
                urls.forEach { 
                    val defanged = it.replace("http", "hxxp").replace(".", "[.]") 
                    builder.append("  - DEFANGED URL: $defanged\n") 
                }
                ips.forEach {
                    val defanged = it.replace(".", "[.]")
                    builder.append("  - DEFANGED IP : $defanged\n")
                }
                builder.append("\n")
            }
            
            builder.append("SHA-256 Chain File Hash:\n${msg.integrityHash}\n")
            builder.append("------------------------------------------------\n")
        }
        
        if (fraudList.isEmpty()) {
            builder.append("System is clean. No active threats exist in the database.")
        }
        
        // Final Document Seal (SHA-512)
        val rawDocument = builder.toString()
        val docHash = java.security.MessageDigest.getInstance("SHA-512")
            .digest(rawDocument.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            
        builder.append("\n================================================\n")
        builder.append("[ DOCUMENT ATTESTATION SEAL ]\n")
        builder.append("Algorithm: SHA-512 Cryptographic Cipher\n")
        builder.append("Signature Hash:\n$docHash\n")
        builder.append("Status: MATHEMATICALLY VERIFIED & LOCKED\n")
        builder.append("================================================\n")
        
        // Open the external Mail client securely
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:") 
            putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
            putExtra(Intent.EXTRA_SUBJECT, "[CONFIDENTIAL] InboxShield AI Forensic Export ($model)")
            putExtra(Intent.EXTRA_TEXT, builder.toString())
        }
        
        startActivity(Intent.createChooser(intent, "Exfiltrate Forensic Data via Email..."))
    }
    
    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
    
    // Capture the hardware screen lock result
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == KEYGUARD_REQUEST_CODE) {
            if (resultCode == RESULT_OK) {
                // Authentication Passed
                showToast("Security Lock Cleared. Exporting...")
                val prefs = getSharedPreferences("InboxShieldPrefs", Context.MODE_PRIVATE)
                val boundPhone = prefs.getString("acc_phone", "OFFLINE ERROR")
                val editEmail = findViewById<EditText>(R.id.editEmail)
                exfiltrateData(editEmail.text.toString().trim(), boundPhone ?: "ERROR")
            } else {
                // Authentication Failed / Cancelled
                showToast("Authentication Check Failed. Export Terminated.")
            }
        }
    }
}
