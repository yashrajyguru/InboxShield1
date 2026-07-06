package com.yash.inboxshield1.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import java.security.MessageDigest

data class MessageLog(
    val sender: String,
    val body: String,
    val isFraud: Boolean,
    val reason: String = "Analysis Pending", // Default for backward compatibility
    val timestamp: Long = System.currentTimeMillis(),
    val smsc: String = "Unknown",
    var integrityHash: String = ""
) {
    fun getFormattedDate(): String {
        return SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
    
    fun generateHash(): String {
        val salt = com.yash.inboxshield1.data.SecurityValidator.getIntegrityKey()
        val payload = "$sender|$body|$timestamp|$smsc|$salt"
        val bytes = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object MessageRepository {
    private val messages = mutableListOf<MessageLog>()
    private const val FILE_NAME = "messages.json"
    private val gson = com.google.gson.Gson()

    fun initialize(context: android.content.Context) {
        try {
            val file = java.io.File(context.filesDir, FILE_NAME)
            if (file.exists()) {
                val json = file.readText()
                val type = object : com.google.gson.reflect.TypeToken<List<MessageLog>>() {}.type
                val savedMessages: List<MessageLog> = gson.fromJson(json, type)
                messages.clear()
                messages.addAll(savedMessages)
                
                // 15-Day Auto-Delete Policy
                cleanupOldMessages(context)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun cleanupOldMessages(context: android.content.Context) {
        val fifteenDaysInMillis = 15L * 24 * 60 * 60 * 1000
        val cutoff = System.currentTimeMillis() - fifteenDaysInMillis
        
        val initialSize = messages.size
        // Remove only if older than 15 days
        messages.removeAll { it.timestamp < cutoff }
        
        if (messages.size != initialSize) {
            save(context)
            android.util.Log.d("InboxShield_Repo", "Pruned ${initialSize - messages.size} old messages.")
        }
    }

    private fun save(context: android.content.Context) {
        try {
            val json = gson.toJson(messages)
            val file = java.io.File(context.filesDir, FILE_NAME)
            file.writeText(json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addMessage(context: android.content.Context, sender: String, body: String, isFraud: Boolean, reason: String = "Manual Scan / Unknown", smsc: String = "Unknown") {
        // Add new message with Reason and generate hash
        val newMsg = MessageLog(sender, body, isFraud, reason, System.currentTimeMillis(), smsc)
        newMsg.integrityHash = newMsg.generateHash()
        messages.add(0, newMsg)
        
        // Rolling 30 Logic for Safe Messages
        if (!isFraud) {
            val safeMessages = messages.filter { !it.isFraud }
            if (safeMessages.size > 30) {
                // Find the oldest safe message to remove
                val oldestSafe = safeMessages.minByOrNull { it.timestamp }
                if (oldestSafe != null) {
                    messages.remove(oldestSafe)
                }
            }
        }
        
        save(context)
    }

    fun getAllMessages(): List<MessageLog> = messages
    
    fun getFraudMessages(): List<MessageLog> = messages.filter { it.isFraud }
    
    fun getSafeMessages(): List<MessageLog> = messages.filter { !it.isFraud }
    
    fun getStats(): Triple<Int, Int, Int> {
        val total = messages.size
        val fraud = messages.count { it.isFraud }
        val safe = total - fraud
        return Triple(total, safe, fraud)
    }
}
