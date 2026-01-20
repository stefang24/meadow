package rs.kg.pmf.bs4s.meadow.Services

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.MainActivity
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCM_Service"
        private const val CHANNEL_ID = "meadow_chat_channel"
        private const val CHANNEL_NAME = "Chat Messages"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Token: $token")

        val prefsManager = SharedPreferencesManager(this)
        prefsManager.saveFcmToken(token)

        val userId = prefsManager.getUserId()
        val jwtToken = prefsManager.getJwtToken()

        if (userId != 0L && jwtToken != null) {
            sendTokenToServer(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        Log.d(TAG, "========================================")
        Log.d(TAG, "Message received from: ${message.from}")
        Log.d(TAG, "App in foreground: ${isAppInForeground()}")

        
        val title = message.data["title"]
            ?: message.notification?.title
            ?: "New Message"

        val body = message.data["body"]
            ?: message.notification?.body
            ?: "You have a new message"

        Log.d(TAG, "Title: $title")
        Log.d(TAG, "Body: $body")

        showNotification(title, body)

        Log.d(TAG, "========================================")
    }

    
    private fun showNotification(title: String, body: String) {
        createNotificationChannel()

        
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val uniqueId = System.currentTimeMillis().toInt()
        val pendingIntent = PendingIntent.getActivity(
            this,
            uniqueId,  // ← UNIQUE ID svaki put
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setColor(0xFF6200EE.toInt())
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
                    .setBigContentTitle(title)
            )

        val notificationId = System.currentTimeMillis().toInt()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notificationBuilder.build())

        Log.d(TAG, "✅ Notification shown with ID: $notificationId")
    }

    /**
     * Kreiraj notification channel
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH  // ✅ HIGH = zvuk + popup
            ).apply {
                description = "Notifications for new chat messages"
                enableVibration(true)
                enableLights(true)
                lightColor = 0xFF6200EE.toInt()
                setShowBadge(true)
                setSound(
                    android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                    null
                )
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)

            Log.d(TAG, "Notification channel created: $CHANNEL_ID")
        }
    }

    /**
     * Proveri da li je app u foreground-u
     */
    private fun isAppInForeground(): Boolean {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningAppProcesses = activityManager.runningAppProcesses ?: return false

        return runningAppProcesses.any { processInfo ->
            processInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                    processInfo.processName == packageName
        }
    }

    /**
     * Pošalji FCM token na server
     */
    private fun sendTokenToServer(fcmToken: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.notificationService.registerFcmToken(
                    mapOf(
                        "fcmToken" to fcmToken,
                        "deviceType" to "Android",
                        "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}"
                    )
                )

                if (response.isSuccessful) {
                    Log.d(TAG, "✅ FCM token sent to server successfully")
                } else {
                    Log.e(TAG, "❌ Failed to send token: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error sending token: ${e.message}")
            }
        }
    }
}