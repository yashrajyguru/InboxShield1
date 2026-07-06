package com.yash.inboxshield1.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.yash.inboxshield1.R
import com.yash.inboxshield1.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    
    // ViewBinding Instance
    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            // Initialize ViewBinding
            binding = ActivitySettingsBinding.inflate(layoutInflater)
            setContentView(binding.root)
            
            
            setupMasterSwitch()
            setupPermissions()
            setupAlertPreviews()
            setupEnvironmentAudit()
        } catch (e: Exception) {
            // CRASH CATCHER: Display error to user
            val sw = java.io.StringWriter()
            e.printStackTrace(java.io.PrintWriter(sw))
            val stackTrace = sw.toString()
            
            android.app.AlertDialog.Builder(this)
                .setTitle("Crash Detected")
                .setMessage("Error in onCreate:\n${e.message}\n\n$stackTrace")
                .setPositiveButton("Close") { _, _ -> finish() }
                .setCancelable(false)
                .show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        // CRITICAL FIX: Only check permissions if the view loaded successfully.
        // If onCreate failed (crash), binding will be null, and accessing it would cause another crash.
        if (::binding.isInitialized) {
            checkPermissionStatus()
            setupEnvironmentAudit()
        }
    }

    private fun checkPermissionStatus() {
        // 1. SMS (Receive + Read)
        val hasSms = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
                     ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        updatePermissionUI(binding.statusSms, binding.btnRequestSms, hasSms)

        // 2. Overlay
        val hasOverlay = Settings.canDrawOverlays(this)
        updatePermissionUI(binding.statusOverlay, binding.btnRequestOverlay, hasOverlay)

        // 3. Notifications (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val hasNotif = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            updatePermissionUI(binding.statusNotif, binding.btnRequestNotif, hasNotif)
        } else {
            // Not required
            binding.statusNotif.text = "AUTO-ENABLED"
            binding.statusNotif.setTextColor(getColor(R.color.safe_green))
            binding.btnRequestNotif.isEnabled = false
            binding.btnRequestNotif.text = "Active"
            binding.btnRequestNotif.alpha = 0.5f
        }
        
        // 4. Background Service (Auto Check)
        binding.statusService.text = "ENABLED"
        binding.statusService.setTextColor(getColor(R.color.safe_green))
    }

    private fun updatePermissionUI(txt: TextView, btn: Button, isGranted: Boolean) {
        if (isGranted) {
            txt.text = "ENABLED"
            txt.setTextColor(getColor(R.color.safe_green))
            btn.text = "REVOKE" 
            btn.isEnabled = true
            btn.alpha = 1.0f
            btn.setBackgroundColor(getColor(R.color.surface_dark)) 
        } else {
            txt.text = "DISABLED"
            txt.setTextColor(getColor(R.color.alert_red))
            btn.text = "ENABLE"
            btn.isEnabled = true
            btn.alpha = 1.0f
            btn.setBackgroundColor(getColor(R.color.purple_500)) 
        }
    }

    private fun setupPermissions() {
        // SMS Button Logic
        binding.btnRequestSms.setOnClickListener {
            val hasSms = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
            if (hasSms) {
                openAppSettings()
                showToast("Tap 'Permissions' to disable SMS access.")
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS), 101)
            }
        }
        
        // Overlay Button Logic
        binding.btnRequestOverlay.setOnClickListener {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        // Notification Button Logic
        binding.btnRequestNotif.setOnClickListener {
             if (android.os.Build.VERSION.SDK_INT >= 33) {
                 val hasNotif = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                 if (hasNotif) {
                     openAppSettings() 
                     showToast("Tap 'Permissions' to disable Notifications.")
                 } else {
                     ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 102)
                 }
             }
        }
    }
    
    private fun showToast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        val uri = Uri.fromParts("package", packageName, null)
        intent.data = uri
        startActivity(intent)
    }

    private fun setupMasterSwitch() {
        val prefs = getSharedPreferences("InboxShieldPrefs", android.content.Context.MODE_PRIVATE)
        binding.switchMasterToggle.isChecked = prefs.getBoolean("isAppEnabled", true)
        
        binding.switchMasterToggle.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("isAppEnabled", isChecked).apply()
            if (isChecked) {
                showToast("Protection Enabled: Monitoring SMS")
                binding.switchMasterToggle.thumbTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.safe_green))
            } else {
                showToast("Protection Disabled: App is now sleeping")
                binding.switchMasterToggle.thumbTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.alert_red))
            }
        }
        
        // Initial color setup
        if (binding.switchMasterToggle.isChecked) {
            binding.switchMasterToggle.thumbTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.safe_green))
        } else {
            binding.switchMasterToggle.thumbTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.alert_red))
        }
    }
    
    private fun setupAlertPreviews() {
        binding.btnPreviewFraud.setOnClickListener {
            val channelId = "InboxShieldChannel"
            val notificationManager = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(channelId, "Spam Warnings", android.app.NotificationManager.IMPORTANCE_HIGH)
                notificationManager.createNotificationChannel(channel)
            }
            val intent = Intent(this, MainActivity::class.java)
            val pendingIntent = android.app.PendingIntent.getActivity(
                this, 0, intent,
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0
            )
            val notification = androidx.core.app.NotificationCompat.Builder(this, channelId)
                .setContentTitle("Suspicious Text Logged (Preview)")
                .setContentText("From: Test Bank")
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            notificationManager.notify(101, notification)
        }
        
        binding.btnPreviewSafe.setOnClickListener {
            android.widget.Toast.makeText(this, "Safe messages are logged silently in the safe inbox.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun setupEnvironmentAudit() {
        val prefs = getSharedPreferences("InboxShieldPrefs", android.content.Context.MODE_PRIVATE)
        val isFirstAudit = prefs.getBoolean("isFirstAudit", true)
        
        val isDevMode = Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0
        val isAdbEnabled = Settings.Global.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) != 0
        
        if (isFirstAudit) {
            // Establish baseline on very first run
            prefs.edit()
                 .putBoolean("isFirstAudit", false)
                 .putBoolean("baseline_dev_install", isDevMode || isAdbEnabled)
                 .apply()
        }
        
        val installedViaDevMode = prefs.getBoolean("baseline_dev_install", false)
        
        val details = StringBuilder()
        var statusType = 0 // 0=Secure, 1=Yellow, 2=Red

        if (isDevMode || isAdbEnabled) {
            if (installedViaDevMode) {
                statusType = 1 // Yellow
                details.append("[!] Active Developer/ADB Environment\n")
                details.append("Status: Permitted (Baseline established during side-load installation).")
            } else {
                statusType = 2 // Red
                details.append("[!] ENVIRONMENT CHANGE DETECTED\n")
                details.append("Status: ADB/Developer Options were enabled AFTER a secure installation!")
            }
        } else {
            statusType = 0 // Green
            details.append("[✔] Environment Baseline Secured\n")
            details.append("[✔] USB Debugging Disabled\n")
        }

        binding.txtAuditDetails.text = details.toString().trim()

        when (statusType) {
            0 -> {
                binding.statusAudit.text = "SECURE"
                binding.statusAudit.setTextColor(getColor(R.color.safe_green))
                binding.imgAuditStatus.setImageResource(android.R.drawable.ic_secure)
                binding.imgAuditStatus.setColorFilter(getColor(R.color.safe_green))
            }
            1 -> {
                binding.statusAudit.text = "DEV INSTALL"
                binding.statusAudit.setTextColor(android.graphics.Color.parseColor("#FFBB33"))
                binding.imgAuditStatus.setImageResource(android.R.drawable.ic_dialog_info)
                binding.imgAuditStatus.setColorFilter(android.graphics.Color.parseColor("#FFBB33"))
            }
            2 -> {
                binding.statusAudit.text = "COMPROMISED"
                binding.statusAudit.setTextColor(getColor(R.color.alert_red))
                binding.imgAuditStatus.setImageResource(android.R.drawable.ic_dialog_alert)
                binding.imgAuditStatus.setColorFilter(getColor(R.color.alert_red))
            }
        }
    }
}
