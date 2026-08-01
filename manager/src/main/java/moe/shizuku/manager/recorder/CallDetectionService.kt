package moe.shizuku.manager.recorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.preference.PreferenceManager

class CallDetectionService : Service() {

    private var telephonyManager: TelephonyManager? = null
    private var engine: RecorderEngine? = null
    private var callStateCallback: Any? = null
    private val TAG = "SmartRecorderService"

    override fun onCreate() {
        super.onCreate()
        
        // 1. Démarrage IMMÉDIAT du Foreground pour éviter le crash Android 15
        try {
            createNotificationChannel()
            val notification = createNotification()
            if (Build.VERSION.SDK_INT >= 30) {
                // Sur Android 11+ (API 30), on précise le type MICROPHONE.
                // Sur Android 14+ (API 34), c'est une OBLIGATION sous peine de crash.
                startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Notification failure, stopping", e)
            stopSelf()
            return
        }

        // 2. Initialisation du reste
        try {
            telephonyManager = getSystemService(TELEPHONY_SERVICE) as TelephonyManager
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            val useShizuku = prefs.getBoolean("use_shizuku", false)
            
            engine = if (useShizuku) ShizukuEngine(this) else StandaloneEngine(this)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        handleState(state)
                    }
                }
                telephonyManager?.registerTelephonyCallback(mainExecutor, callback)
                callStateCallback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : android.telephony.PhoneStateListener() {
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        handleState(state)
                    }
                }
                telephonyManager?.listen(listener, android.telephony.PhoneStateListener.LISTEN_CALL_STATE)
                callStateCallback = listener
            }
        } catch (e: Exception) {
            Log.e(TAG, "Setup failed", e)
        }
    }

    private var lastState = TelephonyManager.CALL_STATE_IDLE

    private fun handleState(state: Int) {
        if (state == lastState) return // Ignorer si l'état n'a pas changé
        lastState = state
        
        try {
            when (state) {
                TelephonyManager.CALL_STATE_OFFHOOK -> {
                    Log.i(TAG, "Démarrage réel de l'enregistrement")
                    engine?.startRecording()
                }
                TelephonyManager.CALL_STATE_IDLE -> {
                    Log.i(TAG, "Arrêt réel de l'enregistrement")
                    engine?.stopRecording()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors du changement d'état d'appel", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (callStateCallback as? TelephonyCallback)?.let { telephonyManager?.unregisterTelephonyCallback(it) }
            } else {
                telephonyManager?.listen(callStateCallback as? android.telephony.PhoneStateListener, 0)
            }
            engine?.stopRecording()
        } catch (e: Exception) {
            Log.e(TAG, "Error in destroy", e)
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Enregistreur", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Smart Call Recorder")
            .setContentText("En attente d'un appel...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "call_recording_channel"
    }
}
