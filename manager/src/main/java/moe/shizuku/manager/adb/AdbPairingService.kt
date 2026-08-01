package moe.shizuku.manager.adb

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import moe.shizuku.manager.R

class AdbPairingService : Service() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createPairingNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Logique simplifiée pour l'exemple : Dans une vraie app, ici on lancerait AdbPairingClient
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Jumelage Shizuku",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createPairingNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Jumelage Shizuku")
            .setContentText("Entrez le code de jumelage affiché à l'écran")
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            // Ici on ajouterait une action pour ouvrir un dialogue de saisie
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "shizuku_pairing_channel"
    }
}
