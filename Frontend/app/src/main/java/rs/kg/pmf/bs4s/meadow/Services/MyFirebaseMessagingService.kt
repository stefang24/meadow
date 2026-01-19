package rs.kg.pmf.bs4s.meadow.Services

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
import rs.kg.pmf.bs4s.meadow.MainActivity
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import kotlin.text.get

class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCM_Service"
        private const val CHANNEL_ID = "meadow_chat_channel"
        private const val CHANNEL_NAME = "Chat Messages"
        private const val NOTIFICATION_ID = 100
    }

    /**
     * Called when a new FCM token is generated
     * This happens on:
     * - First app install
     * - Token refresh
     * - App reinstall
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Token: $token")

        // ✅ Sačuvaj token lokalno
        val prefsManager = SharedPreferencesManager(this)
        prefsManager.saveFcmToken(token)

        // ✅ Pošalji token na server (ako je user ulogovan)
        val userId = prefsManager.getUserId()
        val jwtToken = prefsManager.getJwtToken()

        if (userId != 0L && jwtToken != null) {
            sendTokenToServer(token)
        }
    }

    /**
     * Called when a message is received
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        Log.d(TAG, "Message received from: ${message.from}")

        message.notification?.let { notification ->
            Log.d(TAG, "Notification Title: ${notification.title}")
            Log.d(TAG, "Notification Body: ${notification.body}")

            showNotification(
                title = notification.title ?: "New Message",
                body = notification.body ?: ""
            )
        }

        if (message.data.isNotEmpty()) {
            Log.d(TAG, "Message data: ${message.data}")

            val title = message.data["title"] ?: "New Message"
            val body = message.data["body"] ?: "You have a new message"

            showNotification(title, body)
        }
    }

    private fun showNotification(title: String, body: String) {
        createNotificationChannel()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // ✅ Kreiraj notifikaciju
        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)  // Zatvori notifikaciju kad se klikne
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
            )

        // ✅ Prikaži notifikaciju
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())

        Log.d(TAG, "Notification shown: $title - $body")
    }

    /**
     * Kreiraj notification channel (potrebno za Android 8.0+)
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new chat messages"
                enableVibration(true)
                enableLights(true)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Pošalji FCM token na server
     */
    private fun sendTokenToServer(fcmToken: String) {
        // TODO: Implementiraj API poziv ka backend-u
        // Biće u sledećem koraku
        Log.d(TAG, "Should send token to server: $fcmToken")
    }
}