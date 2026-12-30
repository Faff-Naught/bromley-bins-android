package dev.local.binpreview

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.time.Instant

private const val CHANNEL_ID = "collection_reminders"
private const val ALARM_ID = 7341
private const val PREF_AT = "reminderScheduledAt"
private const val PREF_PROPERTY = "reminderScheduledProperty"
private const val ACTION_TEST_SUFFIX = ".TEST_REMINDER"
private const val EXTRA_TEST_AT = "test_at"
object Reminders {
    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    // The worker and broadcast receiver may wake together. Check and record delivery once.
    @Synchronized
    fun sync(context: Context) {
        val app = context.applicationContext
        val alarm = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = binPrefs(app)
        val propertyId = prefs.connectedId()
        val now = Instant.now()
        val canNotify = propertyId != null && allowed(app)
        val oldAt = prefs.getLong(PREF_AT, -1L)
        val oldProperty = prefs.getString(PREF_PROPERTY, null)
        // Android can batch an alarm for several minutes. A refresh during that
        // delay must handle the due collection before replacing the pending alarm.
        if (canNotify && oldProperty == propertyId && oldAt in 1L..now.toEpochMilli()) {
            val at = Instant.ofEpochMilli(oldAt)
            val day = dueReminder(
                reminderPlan(app, at.minusSeconds(1)), at, now,
                prefs.getString("reminderDeliveredDate", null)
            )
            if (day != null && prefs.connectedId() == propertyId && deliver(app, day)) {
                prefs.edit { putString("reminderDeliveredDate", day.date.toString()) }
            }
        }
        val next = if (canNotify) reminderPlan(app, now) else null
        val operation = pending(app)
        if (next == null || prefs.connectedId() != propertyId) {
            alarm.cancel(operation)
            prefs.edit { remove(PREF_AT); remove(PREF_PROPERTY) }
            return
        }
        val at = next.at.toEpochMilli()
        prefs.edit { putLong(PREF_AT, at); putString(PREF_PROPERTY, propertyId) }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
    }

    fun sendTest(context: Context): Boolean {
        if (!BuildConfig.DEBUG || !allowed(context)) return false
        val today = java.time.LocalDate.now(London)
        val days = currentDays(context, today)
        val next = days.firstOrNull() ?: return false
        return post(context, "Notification test", "Test notification · ${binSummary(next)}", 7342)
    }

    fun scheduleTest(context: Context): Boolean {
        if (!BuildConfig.DEBUG || !allowed(context)) return false
        val today = java.time.LocalDate.now(London)
        if (currentDays(context, today).isEmpty()) return false
        val intent = Intent(context, ReminderReceiver::class.java).setAction(context.packageName + ACTION_TEST_SUFFIX)
            .putExtra(EXTRA_TEST_AT, System.currentTimeMillis())
        val pi = PendingIntent.getBroadcast(context, 7343, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 10_000L, pi)
        return true
    }

    private fun deliver(context: Context, day: CollectionDay): Boolean = post(context, "Collection tomorrow", binSummary(day), ALARM_ID)

    internal fun sendBackgroundTest(context: Context): Boolean {
        if (!BuildConfig.DEBUG || !allowed(context)) return false
        val today = java.time.LocalDate.now(London)
        val next = currentDays(context, today).firstOrNull() ?: return false
        return post(context, "Notification test", "Background test · ${binSummary(next)}", 7344)
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(context.packageName + ".REMIND")
        return PendingIntent.getBroadcast(context, ALARM_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Collection reminders", NotificationManager.IMPORTANCE_DEFAULT))
    }

    @SuppressLint("MissingPermission")
    private fun post(context: Context, title: String, body: String, id: Int): Boolean {
        if (!allowed(context)) return false
        ensureChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val content = launch?.let { PendingIntent.getActivity(context, id, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setAutoCancel(true).setContentIntent(content).build()
        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    internal fun binSummary(day: CollectionDay): String = day.bins.joinToString(", ") { it.label }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == context.packageName + ACTION_TEST_SUFFIX) {
            if (BuildConfig.DEBUG) {
                val created = intent.getLongExtra(EXTRA_TEST_AT, Long.MAX_VALUE)
                if (System.currentTimeMillis() - created in 0..1_800_000L) Reminders.sendBackgroundTest(context)
            }
            return
        }
        if (intent?.action in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)) {
            Reminders.sync(context)
            BinWidget.refresh(context)
            return
        }
        if (intent?.action == context.packageName + ".REMIND") Reminders.sync(context)
    }
}
