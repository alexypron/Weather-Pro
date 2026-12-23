package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.TemperatureUnit
import com.example.data.model.WeatherAlert
import com.example.data.model.WeatherBundle

object NotificationHelper {
  const val CHANNEL_ALERTS = "weather_pro_alerts"
  const val CHANNEL_DAILY = "weather_pro_daily"
  private const val ID_DAILY_REPORT = 1001
  private const val ID_SEVERE_ALERT = 1002

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val alertsChannel =
        NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.notification_channel_alerts_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply { description = context.getString(R.string.notification_channel_alerts_desc) }
      val dailyChannel =
        NotificationChannel(
            CHANNEL_DAILY,
            context.getString(R.string.notification_channel_daily_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          )
          .apply { description = context.getString(R.string.notification_channel_daily_desc) }
      manager.createNotificationChannel(alertsChannel)
      manager.createNotificationChannel(dailyChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  private fun launchIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    return PendingIntent.getActivity(
      context,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun sendDailyReport(context: Context, bundle: WeatherBundle, unit: TemperatureUnit): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannels(context)
    val current = WeatherFormatters.formatTemp(bundle.current.temperatureC, unit)
    val high = WeatherFormatters.formatTemp(bundle.current.tempMaxC, unit)
    val low = WeatherFormatters.formatTemp(bundle.current.tempMinC, unit)
    val rainChance = bundle.daily.firstOrNull()?.precipitationProbabilityMax ?: 0
    val title = "${bundle.cityName}: $current • ${bundle.current.conditionLabel}"
    val body = "High $high / Low $low • Rain chance $rainChance% • ${bundle.current.conditionDescription}"

    val notification =
      NotificationCompat.Builder(context, CHANNEL_DAILY)
        .setSmallIcon(R.drawable.ic_launcher_foreground_art)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setContentIntent(launchIntent(context))
        .setAutoCancel(true)
        .build()

    runCatching { NotificationManagerCompat.from(context).notify(ID_DAILY_REPORT, notification) }
    return true
  }

  fun sendSevereAlert(context: Context, cityName: String, alert: WeatherAlert): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannels(context)
    val notification =
      NotificationCompat.Builder(context, CHANNEL_ALERTS)
        .setSmallIcon(R.drawable.ic_launcher_foreground_art)
        .setContentTitle("${alert.title} — $cityName")
        .setContentText(alert.description)
        .setStyle(NotificationCompat.BigTextStyle().bigText(alert.description))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(launchIntent(context))
        .setAutoCancel(true)
        .build()

    runCatching { NotificationManagerCompat.from(context).notify(ID_SEVERE_ALERT, notification) }
    return true
  }
}
