package com.celikgames.vakit

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

/** Vakit alarmı çalınca: bildirimi gösterir, sonraki alarmları ve parçacığı yeniler. */
class VakitAlarmi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        AndroidBaglam.kur(c)
        val baslik = i.getStringExtra("baslik") ?: return
        val ms = i.getLongExtra("ms", 0L)
        // Telefon kapalıyken kaçırılan eski bildirimi (10 dk'dan eski) gösterme
        if (ms > 0 && System.currentTimeMillis() - ms > 10 * 60_000L) { yenile(); return }
        if (Bildirimler.izinVar()) {
            SesKanallari.kur(c)
            val ses = i.getStringExtra("ses") ?: "bildirim"
            val vakit = i.getIntExtra("vakit", 0)
            // Tam ezan: önplan hizmeti okur (kesin alarmdan başlatmaya izin var); olmazsa kısa ezanlı bildirime düşer
            if (ses == "ezan" || ses == "sabah") {
                val s = Intent(c, EzanServisi::class.java).putExtra("baslik", baslik).putExtra("metin", i.getStringExtra("metin"))
                    .putExtra("ses", if (ses == "ezan" && vakit == 0) "sabah" else ses)
                if (runCatching { c.startForegroundService(s) }.isSuccess) { yenile(); return }
            }
            val ac = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            val n = Notification.Builder(c, SesKanallari.kanal(ses, vakit))
                .setSmallIcon(R.drawable.bildirim)
                .setContentTitle(baslik)
                .setContentText(i.getStringExtra("metin"))
                .setContentIntent(ac).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build()
            c.getSystemService(NotificationManager::class.java).notify((ms / 60_000 % 100_000).toInt(), n)
        }
        yenile()
    }
    private fun yenile() { runCatching { Takvim.bildirimleriKur() }; runCatching { pencereGuncelle() } }
}

/** Telefon açılınca / saat değişince / uygulama güncellenince alarmlar yeniden kurulur. */
class AcilisAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        AndroidBaglam.kur(c)
        runCatching { Takvim.bildirimleriKur() }
        runCatching { pencereGuncelle() }
    }
}

/** Ana ekran parçacığı: konum, sonraki vakit (geri sayım) ve günün 6 vakti. */
class Pencere : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { AndroidBaglam.kur(c); guncelle(c, m, ids) }

    companion object {
        private val SAAT = intArrayOf(R.id.s0, R.id.s1, R.id.s2, R.id.s3, R.id.s4, R.id.s5)
        private val AD = intArrayOf(R.id.a0, R.id.a1, R.id.a2, R.id.a3, R.id.a4, R.id.a5)

        fun hepsiniGuncelle(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, Pencere::class.java))
            if (ids.isNotEmpty()) guncelle(c, m, ids)
        }

        fun guncelle(c: Context, m: AppWidgetManager, ids: IntArray) {
            val k = Takvim.ayarlariOku().konum
            val v = RemoteViews(c.packageName, R.layout.pencere)
            val ac = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.kok, ac)
            if (k == null) {
                v.setTextViewText(R.id.konum, "Vakit"); v.setTextViewText(R.id.sonraki, "Konum seçmek için dokun")
                v.setViewVisibility(R.id.sayac, android.view.View.GONE)
            } else {
                val d = Takvim.durum(k)
                v.setTextViewText(R.id.konum, k.ad.removeSuffix(" (konumun)"))
                v.setTextViewText(R.id.sonraki, if (d.sonraki == 6) "İmsaka" else "${VAKIT_ADLARI[d.sonraki]} vaktine")
                v.setViewVisibility(R.id.sayac, android.view.View.VISIBLE)
                v.setChronometer(R.id.sayac, SystemClock.elapsedRealtime() + d.kalanMs, null, true)
                v.setChronometerCountDown(R.id.sayac, true)
                for (i in 0 until 6) {
                    v.setTextViewText(SAAT[i], saatYaz(d.gun.dk[i]))
                    val renk = if (i == d.sonraki) 0xFFC9A227.toInt() else 0xFFFFFFFF.toInt()
                    v.setTextColor(SAAT[i], renk); v.setTextColor(AD[i], renk)
                }
            }
            m.updateAppWidget(ids, v)
        }
    }
}
