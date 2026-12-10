package com.celikgames.vakit

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

private val anaIs = Handler(Looper.getMainLooper())
private fun hamSes(c: Context, ad: String): Int = c.resources.getIdentifier(ad, "raw", c.packageName)

/* ---------- uygulama içi oynatıcı: ezan önizleme ve Kur'an tilaveti ---------- */
actual object Oynatici {
    private var mp: MediaPlayer? = null
    private var bittiCb: (() -> Unit)? = null

    private fun birak() { runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null }

    actual fun yerel(ad: String, bitti: () -> Unit) {
        dur()
        val c = AndroidBaglam.ctx
        val id = hamSes(c, ad); if (id == 0) { bitti(); return }
        val m = MediaPlayer.create(c, id) ?: run { bitti(); return }
        mp = m; bittiCb = bitti
        m.setOnCompletionListener { birak(); bittiCb = null; bitti() }
        m.start()
    }

    actual fun uzak(url: String, bitti: (Boolean) -> Unit) {
        dur()
        if (!url.startsWith("https://")) { bitti(false); return }
        val m = MediaPlayer()
        mp = m
        runCatching {
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            m.setDataSource(url)
            m.setOnPreparedListener { it.start() }
            m.setOnCompletionListener { birak(); bitti(true) }
            m.setOnErrorListener { _, _, _ -> birak(); bitti(false); true }
            m.prepareAsync()
        }.onFailure { birak(); bitti(false) }
    }

    actual fun dur() { val cb = bittiCb; bittiCb = null; birak(); cb?.invoke() }
    actual fun caliyor(): Boolean = runCatching { mp?.isPlaying == true }.getOrDefault(false)
}

/* ---------- meal seslendirme (telefonun Türkçe sesi) ---------- */
actual object Seslendir {
    private var tts: TextToSpeech? = null
    private var hazirMi = false
    actual var olay: ((String, String) -> Unit)? = null

    fun kur(c: Context) {
        if (tts != null) return
        tts = TextToSpeech(c.applicationContext) { durum ->
            if (durum == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale("tr", "TR"))
                hazirMi = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) { anaIs.post { olay?.invoke("basla", id) } }
            override fun onDone(id: String) { anaIs.post { olay?.invoke("bitti", id) } }
            @Deprecated("eski") override fun onError(id: String) { anaIs.post { olay?.invoke("hata", id) } }
            override fun onError(id: String, kod: Int) { anaIs.post { olay?.invoke("hata", id) } }
        })
    }

    actual var secili: String = ""

    /** Türkçe sesler: kalite yüksek olan (çoğu zaman internetli "doğal" ses) başta */
    private fun turkceSesler(): List<android.speech.tts.Voice> = runCatching {
        tts?.voices.orEmpty().filter { it.locale.language == "tr" && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedWith(compareByDescending<android.speech.tts.Voice> { it.quality }.thenBy { it.isNetworkConnectionRequired }.thenBy { it.name })
    }.getOrDefault(emptyList())

    actual fun sesler(): List<Pair<String, String>> {
        val l = turkceSesler()
        return l.mapIndexed { i, v -> v.name to ("Ses ${i + 1}" + if (v.isNetworkConnectionRequired) " (internet)" else "") }
    }

    actual fun hazir(): Boolean = hazirMi
    actual fun konus(parcalar: List<Pair<String, String>>, hiz: Double) {
        val t = tts ?: return
        t.stop(); t.setSpeechRate(hiz.toFloat())
        val l = turkceSesler()
        (l.firstOrNull { it.name == secili } ?: l.firstOrNull())?.let { v -> if (t.voice?.name != v.name) runCatching { t.voice = v } }
        parcalar.forEachIndexed { i, (id, metin) -> t.speak(metin.take(3900), if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, id) }
    }
    actual fun sus() { tts?.stop() }
}

/* ---------- vakit bildirim kanalları (Android'de kanalın sesi kurulunca değişmez → her ses için ayrı kanal) ---------- */
object SesKanallari {
    const val VARSAYILAN = "vakit"
    const val SESSIZ = "vakit_sessiz"
    const val KISA_EZAN = "vakit_kisa_ezan"
    const val KISA_SABAH = "vakit_kisa_sabah"
    const val ZIL = "vakit_zil"
    const val EZAN_OKUNUYOR = "vakit_ezan_okunuyor"

    fun kur(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val ses = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        fun kanal(id: String, ad: String, aciklama: String, raw: String?, sessiz: Boolean = false, onem: Int = NotificationManager.IMPORTANCE_HIGH) {
            if (nm.getNotificationChannel(id) != null) return
            nm.createNotificationChannel(NotificationChannel(id, ad, onem).apply {
                description = aciklama
                when {
                    sessiz -> setSound(null, null)
                    raw != null -> setSound(Uri.parse("android.resource://${c.packageName}/raw/$raw"), ses)
                }
            })
        }
        kanal(VARSAYILAN, "Vakit bildirimleri", "Namaz vakti girince (telefonun bildirim sesi)", null)
        kanal(SESSIZ, "Vakit bildirimleri (sessiz)", "Sesi olmayan vakit bildirimi", null, sessiz = true)
        kanal(KISA_EZAN, "Kısa ezan", "Vakit girince kısa ezan", "kisa_ezan")
        kanal(KISA_SABAH, "Kısa sabah ezanı", "İmsak vakti girince kısa sabah ezanı", "kisa_sabah")
        kanal(ZIL, "Vakit öncesi zil", "Vakitten önce yumuşak zil", "zil")
        kanal(EZAN_OKUNUYOR, "Ezan okunuyor", "Tam ezan okunurken durdurma düğmesi", null, sessiz = true, onem = NotificationManager.IMPORTANCE_LOW)
    }

    /** ses kimliği → kanal (tam ezan hizmeti başlatılamazsa kısa ezana düşer) */
    fun kanal(ses: String, vakit: Int): String = when (ses) {
        "ezan", "kisa" -> if (vakit == 0) KISA_SABAH else KISA_EZAN
        "sabah" -> KISA_SABAH
        "zil" -> ZIL
        "sessiz" -> SESSIZ
        else -> VARSAYILAN
    }
}

/**
 * Tam ezan: önplan hizmeti (bildirimde "Durdur"). Telefon sessiz/titreşimdeyse ezan okunmaz, yalnız bildirim kalır.
 * Ses alarm kanalından çalar (müzik sesi kısık olsa da duyulsun).
 */
class EzanServisi : Service() {
    private var mp: MediaPlayer? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        if (i?.action == DURDUR) { durdur(); return START_NOT_STICKY }
        AndroidBaglam.kur(this)
        SesKanallari.kur(this)
        val baslik = i?.getStringExtra("baslik") ?: "Ezan"
        val metin = i?.getStringExtra("metin") ?: ""
        val ses = i?.getStringExtra("ses") ?: "ezan"
        val dur = PendingIntent.getService(this, 7, Intent(this, EzanServisi::class.java).setAction(DURDUR), PendingIntent.FLAG_IMMUTABLE)
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, SesKanallari.EZAN_OKUNUYOR)
            .setSmallIcon(R.drawable.bildirim).setContentTitle(baslik).setContentText(metin)
            .setContentIntent(ac).setDeleteIntent(dur).setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Durdur", dur).build())
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOT_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(NOT_ID, n)

        val am = getSystemService(AudioManager::class.java)
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) { birakVeBildir(baslik, metin); return START_NOT_STICKY }
        val id = resources.getIdentifier(if (ses == "sabah") "ezan_sabah" else "ezan_normal", "raw", packageName)
        runCatching {
            val m = MediaPlayer()
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            resources.openRawResourceFd(id).use { fd -> m.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
            m.setOnCompletionListener { birakVeBildir(baslik, metin) }
            m.prepare(); m.start()
            mp = m
        }.onFailure { birakVeBildir(baslik, metin) }
        return START_NOT_STICKY
    }

    /** Ezan bitince / sessizde: kalıcı "okunuyor" bildirimini normal vakit bildirimine çevir */
    private fun birakVeBildir(baslik: String, metin: String) {
        runCatching { mp?.release() }; mp = null
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, SesKanallari.SESSIZ).setSmallIcon(R.drawable.bildirim).setContentTitle(baslik).setContentText(metin)
            .setContentIntent(ac).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER).build()
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).notify(NOT_ID + 1, n)
        stopSelf()
    }

    private fun durdur() {
        runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { runCatching { mp?.release() }; mp = null; super.onDestroy() }

    companion object {
        const val DURDUR = "com.celikgames.vakit.EZAN_DURDUR"
        private const val NOT_ID = 4242
    }
}
