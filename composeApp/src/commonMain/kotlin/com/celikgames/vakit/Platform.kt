package com.celikgames.vakit

import androidx.compose.runtime.Composable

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

data class BildirimOlay(val ms: Long, val baslik: String, val metin: String)

/** Ekranın altındaki şerit reklam */
@Composable
expect fun ReklamSeridi()

/** Ana ekran parçacığını günceller (Android). iOS: şimdilik yok. */
expect fun pencereGuncelle()
