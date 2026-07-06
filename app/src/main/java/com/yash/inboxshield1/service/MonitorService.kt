package com.yash.inboxshield1.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yash.inboxshield1.R
import com.yash.inboxshield1.ui.MainActivity

class MonitorService : Service() {

    private val CHANNEL_ID = "InboxShieldMonitorChannel"
    private val NOTIF_ID = 999

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Create the persistent notification
        val notification = createNotification()
        startForeground(NOTIF_ID, notification)
        
        // Service Logic:
        // Actually, BroadCastReceiver handles the events.
        // This Service just keeps the process alive (High Priority OOM Score).
        
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotification(): Notification {
        val tapIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, tapIntent, 
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("InboxShield AI Active")
            .setContentText("24/7 Protection Enabled. Monitoring for threats.")
            .setSmallIcon(R.drawable.ic_logo) // Ensure this exists, or use generic
            .setPriority(NotificationCompat.PRIORITY_LOW) // No sound, just visible
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "InboxShield Monitor Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }
}
