package com.celikgames.vakit

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val JSON = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true; coerceInputValues = true }

val VAKIT_ADLARI = listOf("İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı")

@Serializable
data class Konum(val ad: String, val enlem: Double, val boylam: Double, val gps: Boolean = false)

/** Vakit girince çalacak ses seçenekleri (kimlik → görünen ad) */
val EZAN_SESLERI = listOf(
    "ezan" to "Ezan (tam)",
    "sabah" to "Sabah ezanı (tam)",
    "kisa" to "Kısa ezan",
    "bildirim" to "Bildirim sesi",
    "sessiz" to "Sessiz (yalnız yazı)",
)
/** Vakitten önce hatırlatma sesi */
val ONCE_SESLERI = listOf("zil" to "Yumuşak zil", "bildirim" to "Bildirim sesi", "sessiz" to "Sessiz")

/**
 * Ayarlar (yalnız bu telefonda).
 * bildirim: her vakit için açık/kapalı · ezanSes: her vakit için ses (EZAN_SESLERI)
 * once: vakitten kaç dakika önce ayrıca hatırlatılsın (0 = hatırlatma yok) · onceSes: o hatırlatmanın sesi
 */
@Serializable
data class Ayarlar(
    val konum: Konum? = null,
    val bildirim: List<Boolean> = List(6) { false },
    val ezanSes: List<String> = listOf("sabah", "bildirim", "ezan", "ezan", "ezan", "ezan"),
    val once: Int = 0,
    val onceSes: String = "zil",
    /** Hatim: her sûrede okunan en son ayet (sûre no → ayet), tamamlanan hatim sayısı, günlük hedef (ayet) */
    val okunan: Map<Int, Int> = emptyMap(),
    val hatimSayisi: Int = 0,
    val gunlukHedef: Int = 0,
    val bugunGun: String = "",
    val bugunOkunan: Int = 0,
    /** Meal seslendirme hızı */
    val sesHizi: Double = 1.0,
    /** Kur'an dinleme: hafiz (Arapça) | ikisi (Arapça + meal) | meal · hafız (EveryAyah klasörü) · meal sesi ("" = otomatik) */
    val dinlemeTuru: String = "hafiz",
    val hafiz: String = "Alafasy_128kbps",
    val sesAdi: String = "", // eski telefon sesi seçimi, artık kullanılmıyor
    val mealSesi: String = "", // eski deneme alanı, artık kullanılmıyor
    /** Meal normalde hazır kayıttan (Diyanet Vakfı) okunur; true ise Ayarlar'dan açılan telefonun yerel sesi */
    val mealYerel: Boolean = false,
    /** Yerel ses kimliği ("" = otomatik, en iyisi) */
    val yerelSes: String = "",
    val tema: String = "",
    /** Vakitler ekranında "Bugün kıldıklarım" kartı */
    val namazTakibi: Boolean = true,
    val tesbih: Int = 0,
    val tesbihHedef: Int = 33,
    val tesbihToplam: Int = 0,
    /** Kur'an: kaldığı yer (0 = henüz okumadı), Arapça yazı boyutu, meal açık/kapalı */
    val kuranSonSure: Int = 0,
    val kuranSonAyet: Int = 0,
    val arapcaBoyut: Int = 26,
    val mealGoster: Boolean = true,
)

/** Bir günün vakitleri: gece yarısından dakika (yuvarlanmış) */
data class GunVakit(val yil: Int, val ay: Int, val gun: Int, val dk: IntArray)

/** 81 il merkezi (enlem, boylam) — konum izni vermeyenler için */
val ILLER: List<Konum> = listOf(
    Konum("Adana", 37.0000, 35.3213), Konum("Adıyaman", 37.7648, 38.2786), Konum("Afyonkarahisar", 38.7507, 30.5567),
    Konum("Ağrı", 39.7191, 43.0503), Konum("Aksaray", 38.3687, 34.0370), Konum("Amasya", 40.6499, 35.8353),
    Konum("Ankara", 39.9334, 32.8597), Konum("Antalya", 36.8969, 30.7133), Konum("Ardahan", 41.1105, 42.7022),
    Konum("Artvin", 41.1828, 41.8183), Konum("Aydın", 37.8560, 27.8416), Konum("Balıkesir", 39.6484, 27.8826),
    Konum("Bartın", 41.6344, 32.3375), Konum("Batman", 37.8812, 41.1351), Konum("Bayburt", 40.2552, 40.2249),
    Konum("Bilecik", 40.1426, 29.9793), Konum("Bingöl", 38.8847, 40.4939), Konum("Bitlis", 38.4006, 42.1095),
    Konum("Bolu", 40.7395, 31.6116), Konum("Burdur", 37.7203, 30.2908), Konum("Bursa", 40.1885, 29.0610),
    Konum("Çanakkale", 40.1553, 26.4142), Konum("Çankırı", 40.6013, 33.6134), Konum("Çorum", 40.5506, 34.9556),
    Konum("Denizli", 37.7765, 29.0864), Konum("Diyarbakır", 37.9144, 40.2306), Konum("Düzce", 40.8438, 31.1565),
    Konum("Edirne", 41.6818, 26.5623), Konum("Elazığ", 38.6810, 39.2264), Konum("Erzincan", 39.7500, 39.5000),
    Konum("Erzurum", 39.9000, 41.2700), Konum("Eskişehir", 39.7767, 30.5206), Konum("Gaziantep", 37.0662, 37.3833),
    Konum("Giresun", 40.9128, 38.3895), Konum("Gümüşhane", 40.4386, 39.5086), Konum("Hakkari", 37.5833, 43.7333),
    Konum("Hatay", 36.2021, 36.1600), Konum("Iğdır", 39.9237, 44.0450), Konum("Isparta", 37.7648, 30.5566),
    Konum("İstanbul", 41.0082, 28.9784), Konum("İzmir", 38.4237, 27.1428), Konum("Kahramanmaraş", 37.5858, 36.9371),
    Konum("Karabük", 41.2061, 32.6204), Konum("Karaman", 37.1759, 33.2287), Konum("Kars", 40.6013, 43.0975),
    Konum("Kastamonu", 41.3887, 33.7827), Konum("Kayseri", 38.7312, 35.4787), Konum("Kilis", 36.7184, 37.1212),
    Konum("Kırıkkale", 39.8468, 33.5153), Konum("Kırklareli", 41.7333, 27.2167), Konum("Kırşehir", 39.1425, 34.1709),
    Konum("Kocaeli", 40.8533, 29.8815), Konum("Konya", 37.8667, 32.4833), Konum("Kütahya", 39.4167, 29.9833),
    Konum("Malatya", 38.3552, 38.3095), Konum("Manisa", 38.6191, 27.4289), Konum("Mardin", 37.3212, 40.7245),
    Konum("Mersin", 36.8000, 34.6333), Konum("Muğla", 37.2153, 28.3636), Konum("Muş", 38.9462, 41.7539),
    Konum("Nevşehir", 38.6939, 34.6857), Konum("Niğde", 37.9667, 34.6833), Konum("Ordu", 40.9839, 37.8764),
    Konum("Osmaniye", 37.0742, 36.2478), Konum("Rize", 41.0201, 40.5234), Konum("Sakarya", 40.6940, 30.4358),
    Konum("Samsun", 41.2928, 36.3313), Konum("Siirt", 37.9333, 41.9500), Konum("Sinop", 42.0231, 35.1531),
    Konum("Sivas", 39.7477, 37.0179), Konum("Şanlıurfa", 37.1591, 38.7969), Konum("Şırnak", 37.4187, 42.4918),
    Konum("Tekirdağ", 40.9833, 27.5167), Konum("Tokat", 40.3167, 36.5500), Konum("Trabzon", 41.0015, 39.7178),
    Konum("Tunceli", 39.1079, 39.5401), Konum("Uşak", 38.6823, 29.4082), Konum("Van", 38.4891, 43.4089),
    Konum("Yalova", 40.6500, 29.2667), Konum("Yozgat", 39.8181, 34.8147), Konum("Zonguldak", 41.4564, 31.7987),
)

/** Türkçe küçük harf (arama için): I→ı, İ→i */
fun trKucuk(s: String): String = s.replace('I', 'ı').replace('İ', 'i').lowercase()

fun saatYaz(dk: Int): String { val d = ((dk % 1440) + 1440) % 1440; return "${(d / 60).toString().padStart(2, '0')}:${(d % 60).toString().padStart(2, '0')}" }

val AYLAR = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
val GUNLER = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")
