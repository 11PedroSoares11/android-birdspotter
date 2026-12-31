package com.example.cmu_8230289_8230125_8230178.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.cmu_8230289_8230125_8230178.MainActivity
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import kotlinx.coroutines.flow.first
import java.util.Locale

object NotificationHelper {

    private const val CHANNEL_SYNC = "sync_channel"
    private const val CHANNEL_WEATHER = "weather_channel"

    private const val ID_SYNC = 1001
    private const val ID_RAIN = 1002

    suspend fun showSyncNotification(context: Context, count: Int) {
        val res = localizedContext(context).resources
        notify(
            context = context,
            id = ID_SYNC,
            channelId = CHANNEL_SYNC,
            title = res.getString(R.string.notif_sync_title),
            text = res.getQuantityString(R.plurals.notif_sync_text, count, count)
        )
    }

    suspend fun showRainNotification(
        context: Context,
        locationName: String,
        probability: Int,
        willRain: Boolean
    ): Boolean {
        val res = localizedContext(context).resources
        return notify(
            context = context,
            id = ID_RAIN,
            channelId = CHANNEL_WEATHER,
            title = res.getString(R.string.notif_rain_title, locationName),
            text = res.getString(
                if (willRain) R.string.notif_rain_yes else R.string.notif_rain_no,
                probability
            )
        )
    }

    private suspend fun localizedContext(context: Context): Context {
        val language = UserPreferences(context).languageFlow.first().ifBlank { "pt" }
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language))
        return context.createConfigurationContext(config)
    }

    private suspend fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val res = localizedContext(context).resources
        val manager = context.getSystemService(NotificationManager::class.java)

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SYNC,
                res.getString(R.string.notif_channel_sync_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = res.getString(R.string.notif_channel_sync_desc) }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WEATHER,
                res.getString(R.string.notif_channel_weather_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = res.getString(R.string.notif_channel_weather_desc) }
        )
    }

    private fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun notify(
        context: Context,
        id: Int,
        channelId: String,
        title: String,
        text: String
    ): Boolean {
        if (!canNotify(context)) return false
        createChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
        return true
    }
}