package com.yash.inboxshield1.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    private val TAG = "InboxShield_Receiver"

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("InboxShieldPrefs", Context.MODE_PRIVATE)
        val isAppEnabled = prefs.getBoolean("isAppEnabled", true)
        
        if (!isAppEnabled) {
            Log.d(TAG, "Master Protection is DISABLED. Ignoring SMS.")
            return
        }

        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (msgs != null && msgs.isNotEmpty()) {
                val sms = msgs[0]
                val sender = sms.originatingAddress ?: "Unknown"
                val body = msgs.joinToString(separator = "") { it.messageBody }
                val smsc = sms.serviceCenterAddress ?: "Unknown"

                Log.d(TAG, "SMS Received from $sender")
                
                // Cross-Verification Integrity check (Layer 8)
                if (!com.yash.inboxshield1.data.SecurityValidator.verifySystemState(context)) {
                    com.yash.inboxshield1.data.SecurityValidator.triggerAlert(context, "Receiver signature failure")
                    return
                }

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        val lowerBody = body.lowercase()
                        val basicSpamWords = listOf("lottery", "prize", "free winner", "claim now", "verify account", "unauthorized access", "suspended")
                        val isSpam = basicSpamWords.any { lowerBody.contains(it) }
                        val reason = if (isSpam) "Flagged Keyword Detected" else "Passed Check"

                        if (isSpam) {
                            Log.i(TAG, "Spam detected by basic keywords.")
                            com.yash.inboxshield1.data.MessageRepository.addMessage(context, sender, body, true, reason, smsc)
                            showNotification(context, sender, body)
                        } else {
                            Log.i(TAG, "Message logged as safe.")
                            com.yash.inboxshield1.data.MessageRepository.addMessage(context, sender, body, false, reason, smsc)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun showNotification(context: Context, sender: String, body: String) {
        val channelId = "InboxShieldChannel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(channelId, "Spam Warnings", android.app.NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }
        
        val intent = Intent(context, com.yash.inboxshield1.ui.MainActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            context, 0, intent,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0
        )
        
        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setContentTitle("Suspicious Text Logged")
            .setContentText("From: $sender")
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
            
        notificationManager.notify(101, notification)
    }
}
