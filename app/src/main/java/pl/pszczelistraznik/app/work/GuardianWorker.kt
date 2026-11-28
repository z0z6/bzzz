package pl.pszczelistraznik.app.work

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import pl.pszczelistraznik.app.MainActivity
import pl.pszczelistraznik.app.R
import pl.pszczelistraznik.app.data.Prefs
import pl.pszczelistraznik.app.data.ReportsRepository
import pl.pszczelistraznik.app.data.ThreatLevel
import pl.pszczelistraznik.app.data.WeatherRepository
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.domain.ThreatAnalyzer
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Co kilka godzin w tle:
 *  1) sprawdza prognozę dla pasieki i ostrzega przed groźną pogodą,
 *  2) sprawdza nowe zgłoszenia chorób w promieniu alarmowym.
 */
class GuardianWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val s = prefs.load()
        val lat = s.apiaryLat ?: return Result.success()
        val lon = s.apiaryLon ?: return Result.success()

        if (s.notifyWeather) {
            try {
                val f = WeatherRepository(prefs).forecast(lat, lon, allowCache = false)
                val horizon = LocalDate.now().plusDays(2)
                val threats = ThreatAnalyzer.analyze(f.daily)
                    .filter { it.level != ThreatLevel.INFO && !it.date.isAfter(horizon) }
                val already = prefs.notifiedThreats
                val fresh = threats.filter { it.key !in already }
                fresh.take(3).forEachIndexed { i, t ->
                    postNotification(
                        applicationContext, CHANNEL_WEATHER, 1000 + i,
                        "${t.type.title} – ${dayLabel(t.date)}",
                        t.details,
                        tab = "weather"
                    )
                }
                // Pamiętamy tylko bieżące klucze, żeby zbiór nie rósł w nieskończoność
                val keep = already.filter { k -> threats.any { it.key == k } }.toSet()
                prefs.notifiedThreats = keep + fresh.map { it.key }
            } catch (_: Exception) { /* brak sieci – spróbujemy później */ }
        }

        if (s.notifyOutbreaks) {
            try {
                val repo = ReportsRepository(applicationContext, prefs)
                if (repo.isOnline) {
                    val since = prefs.lastOutbreakCheck
                    val mine = prefs.myReportIds
                    val nearby = repo.fetch(14).filter {
                        it.createdAt.toEpochMilli() > since && it.id !in mine &&
                            Geo.distanceKm(lat, lon, it.lat, it.lon) <= s.alertRadiusKm
                    }
                    if (since > 0 && nearby.isNotEmpty()) {
                        val nearest = nearby.minBy { Geo.distanceKm(lat, lon, it.lat, it.lon) }
                        val dist = Geo.formatKm(Geo.distanceKm(lat, lon, nearest.lat, nearest.lon))
                        val title = if (nearby.size == 1) "Nowe ostrzeżenie w okolicy"
                        else "${nearby.size} nowe ostrzeżenia w okolicy"
                        val text = "${nearest.disease.shortName} – ok. $dist od pasieki" +
                            if (nearest.disease.notifiable) ". Choroba objęta obowiązkiem zgłoszenia." else "."
                        postNotification(applicationContext, CHANNEL_OUTBREAK, 2000, title, text, tab = "map")
                    }
                    prefs.lastOutbreakCheck = System.currentTimeMillis()
                }
            } catch (_: Exception) { }
        }
        return Result.success()
    }

    private fun dayLabel(d: LocalDate): String {
        val today = LocalDate.now()
        return when (d) {
            today -> "dziś"
            today.plusDays(1) -> "jutro"
            today.plusDays(2) -> "pojutrze"
            else -> "${d.dayOfMonth}.${"%02d".format(d.monthValue)}"
        }
    }

    companion object {
        const val CHANNEL_WEATHER = "weather"
        const val CHANNEL_OUTBREAK = "outbreaks"
        private const val UNIQUE = "guardian"

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<GuardianWorker>(3, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun createChannels(ctx: Context) {
            if (Build.VERSION.SDK_INT < 26) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_WEATHER, "Ostrzeżenia pogodowe", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Przymrozki, upał, wichury i burze groźne dla rodzin pszczelich" }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_OUTBREAK, "Choroby w okolicy", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Nowe zgłoszenia chorób i szkodników w promieniu alarmowym" }
            )
        }

        @SuppressLint("MissingPermission")
        fun postNotification(ctx: Context, channel: String, id: Int, title: String, text: String, tab: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) return
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_TAB, tab)
            }
            val pi = PendingIntent.getActivity(
                ctx, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(ctx, channel)
                .setSmallIcon(R.drawable.ic_stat_bee)
                .setColor(0xFFF6A623.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(ctx).notify(id, n)
            } catch (_: SecurityException) { }
        }
    }
}
