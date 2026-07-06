package com.yash.inboxshield1.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.yash.inboxshield1.R
import com.yash.inboxshield1.databinding.ActivityHomeBinding
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import java.security.MessageDigest

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val PREFS_NAME = "InboxShieldPrefs"
    private val KEY_FIRST_RUN = "isFirstRun"
    
    private var generatedOtpHash: String = ""
    private var pendingPhoneNumber: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Repository
        com.yash.inboxshield1.data.MessageRepository.initialize(this)
        
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Programmatically clip the sharp corners of the welcome logo PNG to the background shape outline
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            binding.logo.clipToOutline = true
        }

        // 1. Check if First Run
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isFirstRun = prefs.getBoolean(KEY_FIRST_RUN, true)

        if (!isFirstRun) {
            // Not first run -> Go straight to Dashboard
            launchDashboard()
            return
        }

        // 2. Setup Wizard Buttons
        setupWizard()
    }

    private fun setupWizard() {
        // Step 0: Welcome Screen
        binding.btnGetStarted.setOnClickListener {
            binding.viewFlipper.showNext() // Move to SMS Step
        }

        // Step 1: SMS Access
        binding.btnGrantSms.setOnClickListener {
            if (hasSmsPermission()) {
                binding.viewFlipper.showNext() // Move to Overlay Step
            } else {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS), 101)
            }
        }

        // Step 2: Overlay Access
        binding.btnGrantOverlay.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                binding.viewFlipper.showNext() // Move to Notification Step
            } else {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivityForResult(intent, 202)
            }
        }

        // Step 3: Notification Access
        binding.btnGrantNotif.setOnClickListener {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                     advanceToPhoneSetup()
                } else {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 103)
                }
            } else {
                // Not required for older Android
                advanceToPhoneSetup()
            }
        }
    }
    
    // Handle Permission Results (User clicked Allow/Deny)
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            101 -> { // SMS
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    binding.viewFlipper.showNext()
                } else {
                     showToast("SMS permission is critical for protection. Please allow it.")
                }
            }
            103 -> { // Notifications
                // Whether granted or denied, we finish onboarding since it's the last step
                advanceToPhoneSetup()
            }
        }
    }

    // Handle Overlay Result (Coming back from Settings)
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 202) {
            if (Settings.canDrawOverlays(this)) {
                binding.viewFlipper.showNext()
            } else {
                showToast("Overlay permission is required for Red Alerts.")
            }
        }
    }

    private fun advanceToPhoneSetup() {
        binding.viewFlipper.showNext() // Show Step 4 (Phone Identity)
        setupPhoneHardwareBinding()
    }
    
    private fun setupPhoneHardwareBinding() {
        val spinner = findViewById<android.widget.TextView>(R.id.spinnerCountry)
        val editPhone = findViewById<EditText>(R.id.editSetupPhone)
        
        val countries = arrayOf(
            "🇺🇸 +1", "🇬🇧 +44", "🇮🇳 +91", "🇨🇦 +1", "🇦🇺 +61", "🇩🇪 +49"
        )
        
        var currentMaxLength = 10
        spinner.text = "${countries[0]} ▼"
        editPhone.filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(10))
        
        spinner.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Select Region")
                .setItems(countries) { _, which ->
                    val selected = countries[which]
                    spinner.text = "$selected ▼"
                    
                    val maxLength = when {
                        selected.contains("+91") -> 10 // India
                        selected.contains("+44") -> 10 // UK
                        selected.contains("+61") -> 9  // Australia
                        selected.contains("+49") -> 11 // Germany
                        else -> 10 // Default
                    }
                    
                    if (currentMaxLength != maxLength) {
                        currentMaxLength = maxLength
                        editPhone.filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(maxLength))
                    }
                }
                .show()
        }

        findViewById<Button>(R.id.btnGenerateToken).setOnClickListener {
            val codeRaw = spinner.text.toString().replace("▼", "").trim()
            val code = codeRaw.substringAfter("+").trim()
            val number = editPhone.text.toString().trim()
            
            // Validate minimum length contextually
            if (number.length < 5) {
                showToast("Enter valid mobile number.")
                return@setOnClickListener
            }
            
            pendingPhoneNumber = "+$code $number"
            
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString("acc_phone", pendingPhoneNumber).apply()
            finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        // Mark as Done
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_FIRST_RUN, false).apply()
        launchDashboard()
    }

    private fun launchDashboard() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
    
    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    }

    private fun showToast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }
}
