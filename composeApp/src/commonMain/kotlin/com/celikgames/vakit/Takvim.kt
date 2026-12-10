package com.celikgames.vakit

import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Tarih/saat yardımcıları ve vakitlerin takvime yerleştirilmesi (ortak: Android + iOS + arka plan) */
object Takvim {
    /**
     * Konumun saat dilimi: Türkiye içindeki konumlar (81 il, Türkiye'deki GPS) her zaman Türkiye saati (UTC+3);
     * telefonun saat dilimi yanlış ayarlı olsa da vakitler doğru görünür. Yurt dışındaki GPS konumu: telefonun saat dilimi.
     */
    private val TR = TimeZone.of("Europe/Istanbul")
    fun bolge(k: Konum?): TimeZone =
        if (k == null || (k.enlem in 35.8..42.2 && k.boylam in 25.6..44.9)) TR else TimeZone.currentSystemDefault()

    fun simdiMs(): Long = Clock.System.now().toEpochMilliseconds()
    fun bugun(k: Konum?): LocalDate = Clock.System.now().toLocalDateTime(bolge(k)).date

    fun gunVakit(k: Konum, g: LocalDate): GunVakit {
        // o günün öğle saatindeki saat dilimi farkı (yaz saati uygulayan ülkeler için)
        val tz = bolge(k)
        val ogle = LocalDateTime(g, LocalTime(12, 0)).toInstant(tz)
        val fark = tz.offsetAt(ogle).totalSeconds / 3600.0
        val v = VakitHesap.hesapla(g.year, g.monthNumber, g.dayOfMonth, k.enlem, k.boylam, fark)
        return GunVakit(g.year, g.monthNumber, g.dayOfMonth, IntArray(6) { VakitHesap.dakika(v[it]) })
    }

    /** Konumun yerel gününün başlangıcından dakika → epoch ms */
    fun ms(k: Konum, g: LocalDate, dk: Int): Long = g.atStartOfDayIn(bolge(k)).toEpochMilliseconds() + dk * 60_000L

    fun gunEkle(g: LocalDate, n: Int): LocalDate = g.plus(DatePeriod(days = n))

    /** Şu an: (bugünün vakitleri, sonraki vaktin sırası 0-5 ya da yarının imsakı için 6, sonraki vakte kalan ms) */
    data class Durum(val gun: GunVakit, val sonraki: Int, val kalanMs: Long, val sonrakiMs: Long, val simdiki: Int)

    fun durum(k: Konum, simdi: Long = simdiMs()): Durum {
        val b = Instant.fromEpochMilliseconds(simdi).toLocalDateTime(bolge(k)).date
        val gv = gunVakit(k, b)
        for (i in 0 until 6) {
            val t = ms(k, b, gv.dk[i])
            if (t > simdi) return Durum(gv, i, t - simdi, t, i - 1)   // simdiki -1: gece yarısından imsaka kadar (önceki günün yatsısı)
        }
        val yarin = gunEkle(b, 1)
        val t = ms(k, yarin, gunVakit(k, yarin).dk[0])
        return Durum(gv, 6, t - simdi, t, 5)
    }

    fun tarihYaz(g: LocalDate): String = "${g.dayOfMonth} ${AYLAR[g.monthNumber - 1]} ${g.year}, ${GUNLER[g.dayOfWeek.ordinal]}"

    fun kalanYaz(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        val h = s / 3600; val m = (s % 3600) / 60; val sn = s % 60
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}:${sn.toString().padStart(2, '0')}"
    }

    /** Önümüzdeki günlerin açık bildirimleri (iOS en fazla 64 bekleyen bildirim kabul eder → en fazla 60) */
    fun bildirimler(a: Ayarlar, gunSayisi: Int = 10, simdi: Long = simdiMs()): List<BildirimOlay> {
        val k = a.konum ?: return emptyList()
        if (a.bildirim.none { it }) return emptyList()
        val liste = ArrayList<BildirimOlay>()
        val b = bugun(k)
        for (n in 0..gunSayisi) {
            val g = gunEkle(b, n)
            val gv = gunVakit(k, g)
            for (i in 0 until 6) {
                if (!a.bildirim.getOrElse(i) { false }) continue
                val vakit = ms(k, g, gv.dk[i])
                val ad = VAKIT_ADLARI[i]
                // Vakit girince: seçilen ezan/ses
                if (vakit > simdi) liste += BildirimOlay(vakit, if (i == 1) "Güneş doğdu" else "$ad vakti", "${saatYaz(gv.dk[i])} · ${k.ad}",
                    a.ezanSes.getOrElse(i) { "bildirim" }, i)
                // Vakitten önce ayrıca hatırlatma
                if (a.once > 0) {
                    val t = vakit - a.once * 60_000L
                    if (t > simdi) liste += BildirimOlay(t, "$ad vaktine ${a.once} dakika", "$ad ${saatYaz(gv.dk[i])}'de · ${k.ad}", a.onceSes, i)
                }
            }
        }
        return liste.sortedBy { it.ms }.take(60)
    }

    /** Ayarlardaki bildirimleri telefona yeniden kurar (uygulama açılınca, ayar değişince, bildirim gelince, telefon açılınca) */
    fun bildirimleriKur() {
        val a = ayarlariOku()
        Bildirimler.kur(if (Bildirimler.izinVar()) bildirimler(a) else emptyList())
    }

    fun ayarlariOku(): Ayarlar = Depo.oku("ayarlar")?.let { runCatching { JSON.decodeFromString(Ayarlar.serializer(), it) }.getOrNull() } ?: Ayarlar()
    fun ayarlariYaz(a: Ayarlar) = Depo.yaz("ayarlar", JSON.encodeToString(Ayarlar.serializer(), a))
}
