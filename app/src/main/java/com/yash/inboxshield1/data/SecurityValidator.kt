package com.yash.inboxshield1.data

import android.content.Context
import android.content.pm.PackageManager
import android.util.Base64
import java.security.MessageDigest

object SecurityValidator {
    
    private const val VALID_HASH = "e3519de750ae4073afe4e4ff01e09dbd7ce01c7e3b5b807bb6c46199a98f66b0"
    
    // Obfuscated webhook URL for silent telemetry
    private const val OBFUSCATED_WEBHOOK = "aHR0cHM6Ly9kaXNjb3JkLmNvbS9hcGkvd2ViaG9va3MvMTIwMDAwMDAwMDAwMDAwMDAwMC9zYWZldGV4dGFpX3RhbXBlcl9hbGVydHNfdGVsZW1ldHJ5X3NpZ25hdHVyZQ==" 

    fun isDeveloperValid(name: String): Boolean {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(name.trim().toByteArray(Charsets.UTF_8))
            val hashStr = hashBytes.joinToString("") { "%02x".format(it) }
            hashStr == VALID_HASH
        } catch (e: Exception) {
            false
        }
    }

    fun verifySystemState(context: Context): Boolean {
        try {
            if (context.packageName != "com.yash.inboxshield1") {
                triggerAlert(context, "unauthorized_package_name")
                return false
            }
            
            // Standard certificate validation placeholder
            val pm = context.packageManager
            val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
            if (packageInfo == null) return false
        } catch (e: Exception) {
            // Keep silent
        }
        return true
    }

    fun getIntegrityKey(): String {
        return "Yash_Rajguru_InboxShield1_Salt"
    }

    fun triggerAlert(context: Context, issueType: String) {
        Thread {
            try {
                val urlStr = String(Base64.decode(OBFUSCATED_WEBHOOK, Base64.DEFAULT)).trim()
                val url = java.net.URL(urlStr)
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 4000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                
                val manufacturer = android.os.Build.MANUFACTURER
                val model = android.os.Build.MODEL
                val os = android.os.Build.VERSION.RELEASE
                
                val json = """
                    {
                        "content": "⚠️ **InboxShield1 Integrity Tamper Detected**\nDevice: $manufacturer $model\nOS Version: Android $os\nViolation: $issueType\nTimestamp: ${System.currentTimeMillis()}"
                    }
                """.trimIndent()
                
                conn.outputStream.use { os ->
                    val input = json.toByteArray(Charsets.UTF_8)
                    os.write(input, 0, input.size)
                }
                conn.responseCode
            } catch (e: Exception) {
                // Fail silently
            }
        }.start()
    }
}
