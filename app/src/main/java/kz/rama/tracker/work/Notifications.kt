package kz.rama.tracker.work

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
import kz.rama.tracker.MainActivity
import kz.rama.tracker.R
import java.util.Locale

object Notifications {
    private const val CHANNEL_ID = "rate_alerts"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Бағамның күрт өзгеруі", NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun show(context: Context, pair: String, changePercent: Double, rate: String) {
        if (!canNotify(context)) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val direction = if (changePercent > 0) "көтерілді" else "түсті"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chart)
            .setContentTitle("$pair ${String.format(Locale.US, "%+.2f%%", changePercent)}")
            .setContentText("Бағам $direction: $rate")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(pair.hashCode(), notification)
        } catch (e: SecurityException) {
            // Рұқсат тексеру мен жіберу арасында алынып тасталуы мүмкін.
        }
    }
}
