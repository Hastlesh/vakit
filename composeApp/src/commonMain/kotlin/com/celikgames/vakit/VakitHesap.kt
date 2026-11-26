package com.celikgames.vakit

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

/**
 * Namaz vakitleri — Diyanet İşleri Başkanlığı yöntemi, internetsiz (telefonda hesaplanır).
 *  · İmsak: güneş ufkun 18° altında · Yatsı: 17° altında · İkindi: gölge boyu = cisim boyu + öğle gölgesi (Şafii/İmam Yusuf)
 *  · Temkin (Diyanet): Güneş −7 dk · Öğle +5 dk · İkindi +4 dk · Akşam +7 dk
 * Güneş konumu: ABD Deniz Gözlemevi'nin yaklaşık formülleri (praytimes yöntemi), yıl boyunca ~1 dk doğruluk.
 */
object VakitHesap {
    const val IMSAK_ACI = 18.0
    const val YATSI_ACI = 17.0
    private val TEMKIN = doubleArrayOf(0.0, -7.0, 5.0, 4.0, 7.0, 0.0)

    private fun dtr(d: Double) = d * kotlin.math.PI / 180.0
    private fun rtd(r: Double) = r * 180.0 / kotlin.math.PI
    private fun dsin(d: Double) = sin(dtr(d))
    private fun dcos(d: Double) = cos(dtr(d))
    private fun dtan(d: Double) = tan(dtr(d))
    private fun darcsin(x: Double) = rtd(asin(x))
    private fun darccos(x: Double) = rtd(acos(x.coerceIn(-1.0, 1.0)))
    private fun darctan2(y: Double, x: Double) = rtd(atan2(y, x))
    private fun darccot(x: Double) = rtd(atan(1.0 / x))
    private fun fix(a: Double, b: Double): Double { val r = a - b * floor(a / b); return if (r < 0) r + b else r }

    private fun julyen(y: Int, m: Int, d: Int): Double {
        var yy = y; var mm = m
        if (mm <= 2) { yy -= 1; mm += 12 }
        val a = floor(yy / 100.0); val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (yy + 4716)) + floor(30.6001 * (mm + 1)) + d + b - 1524.5
    }

    /** [eğim (deklinasyon), zaman denklemi] */
    private fun gunes(jd: Double): DoubleArray {
        val D = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * D, 360.0)
        val q = fix(280.459 + 0.98564736 * D, 360.0)
        val L = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * D
        val ra = darctan2(dcos(e) * dsin(L), dcos(L)) / 15.0
        val eqt = q / 15.0 - fix(ra, 24.0)
        val decl = darcsin(dsin(e) * dsin(L))
        return doubleArrayOf(decl, eqt)
    }

    /**
     * Bir günün 6 vakti, gece yarısından itibaren dakika (yerel saat, saat dilimi farkı tz saat).
     * Sıra: İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı. Kutup bölgelerinde hesaplanamayan vakit NaN.
     */
    fun hesapla(yil: Int, ay: Int, gun: Int, enlem: Double, boylam: Double, tz: Double): DoubleArray {
        val jd = julyen(yil, ay, gun) - boylam / (15.0 * 24.0)
        fun ogleSaat(t: Double) = fix(12 - gunes(jd + t)[1], 24.0)
        fun aciSaat(aci: Double, t: Double, once: Boolean): Double {
            val decl = gunes(jd + t)[0]
            val ogle = ogleSaat(t)
            val T = darccos((-dsin(aci) - dsin(decl) * dsin(enlem)) / (dcos(decl) * dcos(enlem))) / 15.0
            return ogle + if (once) -T else T
        }
        fun ikindiSaat(t: Double): Double {
            val decl = gunes(jd + t)[0]
            val aci = -darccot(1.0 + dtan(abs(enlem - decl)))
            return aciSaat(aci, t, false)
        }
        // başlangıç tahmini (saat) → iki kez yinele
        var v = doubleArrayOf(5.0, 6.0, 12.0, 13.0, 18.0, 18.0)
        repeat(2) {
            val p = v.map { it / 24.0 }
            v = doubleArrayOf(
                aciSaat(IMSAK_ACI, p[0], true),
                aciSaat(0.833, p[1], true),
                ogleSaat(p[2]),
                ikindiSaat(p[3]),
                aciSaat(0.833, p[4], false),
                aciSaat(YATSI_ACI, p[5], false),
            )
        }
        return DoubleArray(6) { i -> (v[i] + tz - boylam / 15.0) * 60.0 + TEMKIN[i] }
    }

    /** Dakikayı en yakın tam dakikaya yuvarlar (Diyanet takvimi gibi) */
    fun dakika(x: Double): Int = round(x).toInt()

    /** Kâbe yönü (kuzeyden saat yönünde derece) */
    fun kible(enlem: Double, boylam: Double): Double {
        val ke = 21.4225; val kb = 39.8262
        val y = dsin(kb - boylam)
        val x = dcos(enlem) * dtan(ke) - dsin(enlem) * dcos(kb - boylam)
        return fix(darctan2(y, x), 360.0)
    }

    /** Kâbe'ye uzaklık (km) */
    fun kabeUzaklik(enlem: Double, boylam: Double): Int {
        val ke = 21.4225; val kb = 39.8262
        val a = dsin(enlem) * dsin(ke) + dcos(enlem) * dcos(ke) * dcos(kb - boylam)
        return round(6371.0 * acos(a.coerceIn(-1.0, 1.0))).toInt()
    }
}
