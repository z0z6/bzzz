package pl.bzzz.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import pl.bzzz.app.R

/** Dźwięki powiadomień. Kanał Androida ma dźwięk „na stałe”, więc każdy wariant ma własny kanał. */
enum class NotifSound(val id: String, val label: String, val rawRes: Int?) {
    BUZZ("buzz", "Bzzz", R.raw.bzzz_buzz),
    CHIME("chime", "Dzwonek", R.raw.bzzz_chime),
    ALERT("alert", "Alarm", R.raw.bzzz_alert),
    SYSTEM("system", "Systemowy", null),
    SILENT("silent", "Cichy", null);

    companion object {
        fun fromId(id: String?, fallback: NotifSound): NotifSound = entries.firstOrNull { it.id == id } ?: fallback
    }
}

enum class NotifKind(val prefix: String, val title: String, val description: String, val importance: Int) {
    WEATHER(
        "weather", "Ostrzeżenia pogodowe",
        "Przymrozki, upał, wichury i burze groźne dla rodzin pszczelich",
        NotificationManager.IMPORTANCE_DEFAULT
    ),
    OUTBREAK(
        "outbreak", "Choroby w okolicy",
        "Nowe zgłoszenia chorób i szkodników w promieniu alarmowym",
        NotificationManager.IMPORTANCE_HIGH
    )
}

object Sounds {

    private var player: MediaPlayer? = null

    fun uri(ctx: Context, s: NotifSound): Uri? = when {
        s.rawRes != null -> Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${ctx.packageName}/${s.rawRes}")
        s == NotifSound.SYSTEM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        else -> null
    }

    fun channelId(kind: NotifKind, s: NotifSound) = "${kind.prefix}_${s.id}"

    /** Tworzy (jeśli trzeba) kanał dla wybranego dźwięku i usuwa kanały z innymi dźwiękami. */
    fun ensureChannel(ctx: Context, kind: NotifKind, s: NotifSound): String {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val id = channelId(kind, s)
        if (nm.getNotificationChannel(id) == null) {
            val ch = NotificationChannel(id, kind.title, kind.importance).apply {
                description = kind.description
                enableVibration(s != NotifSound.SILENT)
                val u = uri(ctx, s)
                if (u == null) {
                    setSound(null, null)
                } else {
                    setSound(
                        u,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            }
            nm.createNotificationChannel(ch)
        }
        // sprzątanie starych kanałów tego rodzaju (w tym z wersji bez dźwięków)
        // („weather” i „outbreaks” to kanały z poprzedniej wersji – też pasują do prefiksu)
        nm.notificationChannels
            .filter { it.id != id && it.id.startsWith(kind.prefix) }
            .forEach { nm.deleteNotificationChannel(it.id) }
        return id
    }

    /** Podgląd dźwięku w Ustawieniach. */
    fun preview(ctx: Context, s: NotifSound) {
        stop()
        try {
            when {
                s.rawRes != null -> {
                    player = MediaPlayer.create(ctx, s.rawRes)?.apply {
                        setOnCompletionListener { it.release(); if (player === it) player = null }
                        start()
                    }
                }
                s == NotifSound.SYSTEM -> {
                    val u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(ctx, u)?.play()
                }
                else -> Unit
            }
        } catch (_: Exception) { }
    }

    fun stop() {
        try { player?.release() } catch (_: Exception) { }
        player = null
    }
}
