package com.example.notifications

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.RadarEvent
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LocalReminderSettings(
    val enabled: Boolean = false,
    val intervalHours: Long = 24L
)

class RadarReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!RadarReminderManager.isEnabled(applicationContext)) {
            return Result.success()
        }
        RadarReminderManager.postCachedReminderNotification(applicationContext, isManualTest = false)
        return Result.success()
    }
}

object RadarReminderManager {
    private const val PREFS_NAME = "siasn_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_INTERVAL_HOURS = "reminder_interval_hours"
    private const val KEY_CACHED_EVENTS = "cached_radar_events_json"
    private const val KEY_CACHED_MENUNGGU = "cached_menunggu_count"
    private const val KEY_CACHED_BTL = "cached_btl_count"

    const val WORK_NAME = "siasn_radar_reminder_periodic"
    const val CHANNEL_ID = "siasn_radar_alerts"
    private const val NOTIFICATION_ID = 40231

    fun getSettings(context: Context): LocalReminderSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val interval = prefs.getLong(KEY_INTERVAL_HOURS, 24L).let { if (it == 12L) 12L else 24L }
        return LocalReminderSettings(enabled = enabled, intervalHours = interval)
    }

    fun isEnabled(context: Context): Boolean = getSettings(context).enabled

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun updateSchedule(context: Context, enabled: Boolean, intervalHours: Long = 24L) {
        val safeHours = if (intervalHours == 12L) 12L else 24L
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putLong(KEY_INTERVAL_HOURS, safeHours)
            .apply()

        ensureChannel(context)
        val wm = WorkManager.getInstance(context.applicationContext)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<RadarReminderWorker>(safeHours, TimeUnit.HOURS)
                .setInitialDelay(safeHours, TimeUnit.HOURS)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }
    }

    fun cacheRadarSnapshot(
        context: Context,
        events: List<RadarEvent>,
        menungguCount: Int,
        btlCount: Int
    ) {
        val arr = JSONArray()
        events
            .filter { !it.alreadyQueued }
            .sortedBy { it.sisaHari }
            .take(8)
            .forEach { ev ->
                arr.put(
                    JSONObject().apply {
                        put("nama", ev.pegawai.nama)
                        put("jenis", ev.shortLabel)
                        put("targetDate", ev.targetDate)
                        put("sisaHari", ev.sisaHari)
                        put("blocked", ev.blockedByGuardrail)
                    }
                )
            }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_EVENTS, arr.toString())
            .putInt(KEY_CACHED_MENUNGGU, menungguCount)
            .putInt(KEY_CACHED_BTL, btlCount)
            .apply()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Jatuh Tempo SNIPERS",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi berkala jadwal KP, KGB, Kontrak PPPK, Pensiun BUP & SLKS ASN."
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun postCachedReminderNotification(context: Context, isManualTest: Boolean): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_EVENTS, "[]").orEmpty()
        val menunggu = prefs.getInt(KEY_CACHED_MENUNGGU, 0)
        val btl = prefs.getInt(KEY_CACHED_BTL, 0)

        val lines = mutableListOf<String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val nama = o.optString("nama")
                val jenis = o.optString("jenis")
                val sisa = o.optInt("sisaHari", 0)
                val statusSisa = if (sisa <= 0) "Jatuh tempo" else "H-$sisa"
                lines += "$jenis • $nama ($statusSisa)"
            }
        }

        if (!isManualTest && lines.isEmpty() && menunggu == 0 && btl == 0) {
            return false
        }

        val title = when {
            isManualTest -> "SNIPERS • Tes Pengingat Aktif"
            lines.isNotEmpty() -> "Radar SNIPERS: ${lines.size} Jadwal ASN Mendekati Jatuh Tempo"
            else -> "SNIPERS: $menunggu Menunggu Verifikasi, $btl BTL"
        }
        val summaryText = buildString {
            if (lines.isNotEmpty()) {
                append("${lines.size} jadwal jatuh tempo")
            } else {
                append("Semua jadwal KP/KGB/PPPK/BUP terpantau aman")
            }
            if (menunggu > 0 || btl > 0) {
                append(" • $menunggu verifikasi, $btl BTL")
            }
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle().setBigContentTitle(title)
        if (lines.isEmpty()) {
            inboxStyle.addLine(summaryText)
        } else {
            lines.take(5).forEach { inboxStyle.addLine(it) }
            if (menunggu > 0 || btl > 0) {
                inboxStyle.setSummaryText("Antrean: $menunggu Verifikasi • $btl BTL")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(summaryText)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            val nm = NotificationManagerCompat.from(context)
            if (nm.areNotificationsEnabled()) {
                nm.notify(NOTIFICATION_ID, notification)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}
