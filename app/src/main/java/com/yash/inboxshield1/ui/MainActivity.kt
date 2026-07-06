package com.yash.inboxshield1.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.yash.inboxshield1.databinding.ActivityMainBinding
import com.yash.inboxshield1.data.MessageRepository

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Programmatically clip the sharp corners of the status logo PNG to the background shape outline
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            binding.imgShield.clipToOutline = true
        }
        
        // Start 24/7 Protection Service
        val serviceIntent = Intent(this, com.yash.inboxshield1.service.MonitorService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        
        updateDashboard()
    }

    private fun updateDashboard() {
        // Read stats from Repository
        val (total, safe, fraud) = MessageRepository.getStats()
        
        binding.txtTotalScanned.text = total.toString()
        binding.txtThreatsBlocked.text = fraud.toString()
        
        // Navigation Buttons
        binding.btnFraudLog.setOnClickListener {
            val intent = Intent(this, MessageListActivity::class.java)
            intent.putExtra("TYPE", "FRAUD")
            startActivity(intent)
        }

        binding.btnSavedMessages.setOnClickListener {
            val intent = Intent(this, MessageListActivity::class.java)
            intent.putExtra("TYPE", "SAFE")
            startActivity(intent)
        }
        
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        
        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.btnExit.setOnClickListener {
            finishAffinity() 
        }

        // Self-integrity check (Layer 8)
        if (!com.yash.inboxshield1.data.SecurityValidator.verifySystemState(this)) {
            com.yash.inboxshield1.data.SecurityValidator.triggerAlert(this, "Main signature failure")
            finishAffinity()
            return
        }
    }
    
    override fun onResume() {
        super.onResume()
        updateDashboard()
    }
}
