package com.celikgames.vakit

/** Küçük anahtar-değer deposu (yalnız bu telefonda). Android: SharedPreferences · iOS: NSUserDefaults. */
expect object Depo {
    fun oku(anahtar: String): String?
    fun yaz(anahtar: String, deger: String?)
}

/** Titreşim: uzun=false kısa tık, true hedefe ulaşınca */
expect fun titret(uzun: Boolean)

/** Hicri tarih (Ümmü'l-Kurâ takvimi), ör. "6 Cemaziyelahir 1448" */
expect fun hicriTarih(ms: Long): String

/** Telefonun konumu (bir kez, yaklaşık yeterli). İzin yoksa önce sorar. Başarısızsa null. */
expect object KonumServisi {
    fun iste(sonuc: (Pair<Double, Double>?) -> Unit)
}

/** Pusula (kuzeyden saat yönünde derece, gerçek kuzey). Telefonda pusula yoksa destekli=false. */
expect object Pusula {
    fun destekli(): Boolean
    fun baslat(enlem: Double, boylam: Double, dinle: (Float) -> Unit)
    fun durdur()
}

/** Vakit bildirimleri */
expect object Bildirimler {
    fun izinVar(): Boolean
    fun izinIste(sonuc: (Boolean) -> Unit)
    /** Yaklaşan bildirimleri telefona kurar (öncekileri siler). Liste boşsa hepsi iptal. */
    fun kur(olaylar: List<BildirimOlay>)
    /** Android 12+: dakikası dakikasına bildirim için "Alarm ve hatırlatıcılar" izni var mı (iOS: hep true) */
    fun tamZamanli(): Boolean
    fun tamZamanliAyarAc()
}

/**
 * ses: ezan | sabah | kisa | bildirim | sessiz | zil · vakit: 0-5 (İmsak…Yatsı)
 * Android: ezan/sabah tam okunur (önplan hizmeti, "Durdur" düğmesi). iPhone: bildirim sesi en fazla 30 sn → kısa ezan çalar,
 * bildirime dokununca ya da uygulama açıkken tam ezan okunur.
 */
data class BildirimOlay(val ms: Long, val baslik: String, val metin: String, val ses: String = "bildirim", val vakit: Int = 0)

/** Uygulamanın içindeki ses dosyaları (ezan_normal, ezan_sabah, kisa_ezan, kisa_sabah, zil) ve internetten ses (tilavet). */
expect object Oynatici {
    /** Uygulamaya gömülü sesi çal (önceki çalan durur). bitti: sonuna gelince / durdurulunca */
    fun yerel(ad: String, bitti: () -> Unit = {})
    /** İnternetteki sesi çal (https) */
    fun uzak(url: String, bitti: (Boolean) -> Unit)
    fun dur()
    fun caliyor(): Boolean
}

/** Telefonun Türkçe metin okuma sesi (meal dinleme). Her parça başlayınca/bitince olay(tip, id): basla | bitti | hata */
expect object Seslendir {
    fun hazir(): Boolean
    fun konus(parcalar: List<Pair<String, String>>, hiz: Double)
    fun sus()
    var olay: ((String, String) -> Unit)?
    /** Telefondaki Türkçe sesler: (kimlik, görünen ad), en iyisi başta */
    fun sesler(): List<Pair<String, String>>
    /** Seçili ses kimliği ("" = otomatik: en kaliteli, varsa erkek ses) */
    var secili: String
}

/** iPhone mu (bildirim sesi 30 sn sınırı açıklaması için) */
expect val IPHONE: Boolean

/** Ana ekran parçacığını günceller (Android). iOS: şimdilik yok. */
expect fun pencereGuncelle()
