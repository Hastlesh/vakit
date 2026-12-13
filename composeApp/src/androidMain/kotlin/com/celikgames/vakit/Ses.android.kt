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
    const val TAM_EZAN = "vakit_tam_ezan"
    const val TAM_SABAH = "vakit_tam_sabah"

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
        kanal(TAM_EZAN, "Ezan (tam)", "Vakit girince ezanın tamamı okunur", "ezan_normal")
        kanal(TAM_SABAH, "Sabah ezanı (tam)", "İmsak vakti girince sabah ezanının tamamı okunur", "ezan_sabah")
        // eski sürümün önplan hizmeti kanalı artık kullanılmıyor
        runCatching { nm.deleteNotificationChannel(EZAN_OKUNUYOR) }
    }

    /** ses kimliği → kanal. Tam ezan bildirimin kendi sesidir: bildirimi kaydırınca ya da "Durdur"a basınca susar. */
    fun kanal(ses: String, vakit: Int): String = when (ses) {
        "ezan" -> if (vakit == 0) TAM_SABAH else TAM_EZAN
        "sabah" -> TAM_SABAH
        "kisa" -> if (vakit == 0) KISA_SABAH else KISA_EZAN
        "zil" -> ZIL
        "sessiz" -> SESSIZ
        else -> VARSAYILAN
    }
}

/** Tam ezan bildirimindeki "Durdur": bildirimi kaldırır, bildirimle birlikte ezan sesi de susar. */
class EzanDurdur : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        c.getSystemService(NotificationManager::class.java).cancel(i.getIntExtra("id", 0))
    }
}
