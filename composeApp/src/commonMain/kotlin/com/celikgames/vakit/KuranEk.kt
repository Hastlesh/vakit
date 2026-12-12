package com.celikgames.vakit

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Toplam ayet (Hafs, Tanzil numaralandırması) */
const val TOPLAM_AYET = 6236

/** 30 cüzün başladığı yer (sûre, ayet) — standart Hafs cüz bölümlemesi (Tanzil quran-data ile aynı) */
val CUZLER: List<Pair<Int, Int>> = listOf(
    1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41,
    9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56,
    29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1,
)

/** (sûre, ayet) hangi cüzde (1-30) */
fun cuzBul(s: Int, a: Int): Int = CUZLER.indexOfLast { (cs, ca) -> s > cs || (s == cs && a >= ca) } + 1

/** Hatim ilerlemesi: okunan[sûre] = o sûrede okunan son ayet. Sûre başından o ayete kadar okunmuş sayılır. */
object Hatim {
    fun toplamOkunan(okunan: Map<Int, Int>): Int = okunan.values.sum()

    /** Bir cüzde okunan / toplam ayet (sureler: her sûrenin ayet sayısı) */
    fun cuzIlerleme(cuz: Int, okunan: Map<Int, Int>, sureler: List<Sure>): Pair<Int, Int> {
        if (sureler.isEmpty()) return 0 to 1
        val (bs, ba) = CUZLER[cuz - 1]
        val (ss, sa) = if (cuz < 30) CUZLER[cuz] else 115 to 1
        var toplam = 0; var oku = 0
        for (s in bs..minOf(ss, 114)) {
            val ilk = if (s == bs) ba else 1
            val son = if (s == ss) sa - 1 else sureler[s - 1].ayet
            if (son < ilk) continue
            toplam += son - ilk + 1
            val o = okunan[s] ?: 0
            oku += (minOf(o, son) - ilk + 1).coerceAtLeast(0)
        }
        return oku to toplam.coerceAtLeast(1)
    }
}

/** Kur'an'da kelime arama: Türkçe mealde ve Arapçada (harekeler yok sayılır) */
object KuranArama {
    data class Sonuc(val s: Int, val a: Int, val ar: String, val tr: String)

    /** Arapça harekeleri, tatvili ve elif biçimlerini sadeleştirir */
    fun arapcaSade(m: String): String = buildString {
        for (c in m) {
            val k = c.code
            if (k in 0x064B..0x065F || k == 0x0670 || k in 0x06D6..0x06ED || k == 0x0640) continue
            append(when (c) { 'أ', 'إ', 'آ', 'ٱ' -> 'ا'; 'ى' -> 'ي'; 'ة' -> 'ه'; else -> c })
        }
    }

    suspend fun ara(sorgu: String, enFazla: Int = 150): List<Sonuc> = withContext(Dispatchers.Default) {
        val q = sorgu.trim()
        if (q.length < 2) return@withContext emptyList()
        val arapca = q.any { it.code in 0x0600..0x06FF }
        val qs = if (arapca) arapcaSade(q) else trKucuk(q)
        val l = ArrayList<Sonuc>()
        for (s in 1..114) {
            val ic = KuranVeri.sure(s)
            ic.a.forEachIndexed { i, (ar, tr) ->
                val eslesti = if (arapca) arapcaSade(ar).contains(qs) else trKucuk(tr).contains(qs)
                if (eslesti && l.size < enFazla) l += Sonuc(s, i + 1, ar, tr)
            }
            if (l.size >= enFazla) break
        }
        l
    }
}

/**
 * Hafız sesiyle tilavet: EveryAyah.com ayet ayet kayıtları (anahtar gerekmez, internetten çalınır).
 * Dosya adı SSSAAA.mp3; sûre başındaki besmele için 001001 çalınır (Fâtiha ve Tevbe hariç).
 */
object TilavetKaynagi {
    data class Hafiz(val kod: String, val ad: String)
    val HAFIZLAR = listOf(
        Hafiz("Alafasy_128kbps", "Mişari Raşid el-Afasi"),
        Hafiz("Abdul_Basit_Murattal_192kbps", "Abdulbasit Abdussamed"),
        Hafiz("Husary_128kbps", "Mahmud Halil el-Husari"),
        Hafiz("Minshawy_Murattal_128kbps", "Muhammed Sıddık el-Minşavi"),
        Hafiz("Abdurrahmaan_As-Sudais_192kbps", "Abdurrahman es-Sudeys"),
    )
    fun hafiz(kod: String): Hafiz = HAFIZLAR.firstOrNull { it.kod == kod } ?: HAFIZLAR[0]
    fun sonraki(kod: String): String = HAFIZLAR[(HAFIZLAR.indexOf(hafiz(kod)) + 1) % HAFIZLAR.size].kod
    fun hazir(): Boolean = true
    fun url(kod: String, s: Int, a: Int): String =
        "https://everyayah.com/data/${hafiz(kod).kod}/${s.toString().padStart(3, '0')}${a.toString().padStart(3, '0')}.mp3"
    /** Bu ayetten önce besmele okunmalı mı */
    fun besmeleOnce(s: Int, a: Int): Boolean = a == 1 && s != 1 && s != 9
    const val KAYNAK = "EveryAyah.com"
}

/**
 * Meal sesi: Diyanet Vakfı meali hazır kaydı, ayet ayet (AlQuran Cloud / Islamic Network, "tr.vakfi-audio").
 * Dosya adı Kur'an genelindeki ayet sırası (1-6236). Ekrandaki meal de Diyanet Vakfı meali (Tanzil, tr.vakfi).
 */
object MealKaynagi {
    /** Kayıt kodu (Ayarlar.mealSesi); boş da kayıt sayılır. Diğer değerler telefonun TTS sesleri. */
    const val KAYIT = "kayit"
    const val AD = "Hazır kayıt (Diyanet Vakfı)"
    private val AYET_SAYISI = intArrayOf(
        7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,
        34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,
        12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,
        3,9,5,4,7,3,6,3,5,4,5,6,
    )
    fun kayitMi(sesAdi: String) = sesAdi.isEmpty() || sesAdi == KAYIT
    fun url(s: Int, a: Int): String {
        var sira = a
        for (i in 0 until s - 1) sira += AYET_SAYISI[i]
        return "https://cdn.islamic.network/quran/audio/128/tr.vakfi-audio/$sira.mp3"
    }
    const val KAYNAK = "alquran.cloud"
}
