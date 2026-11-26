package com.celikgames.vakit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Sekme(val ad: String) { Vakitler("Vakitler"), Imsakiye("İmsakiye"), Kible("Kıble"), Tesbih("Tesbih"), Esma("Esmâ") }

sealed interface Ekran {
    data object Ana : Ekran
    data object KonumSec : Ekran
    data object Ayarlar : Ekran
}

class UygulamaDurum {
    var a by mutableStateOf(Takvim.ayarlariOku()); private set
    var sekme by mutableStateOf(Sekme.Vakitler)
    var ekran by mutableStateOf<Ekran>(if (a.konum == null) Ekran.KonumSec else Ekran.Ana)
    var mesaj by mutableStateOf<String?>(null)
    var konumAraniyor by mutableStateOf(false); private set
    var bildirimIzni by mutableStateOf(Bildirimler.izinVar()); private set
    var tamZamanli by mutableStateOf(Bildirimler.tamZamanli()); private set
    /** Uygulama her öne geldiğinde artar (pusula yeniden başlasın) */
    var oneGeldi by mutableStateOf(0); private set

    init { if (a.konum != null) { Takvim.bildirimleriKur(); pencereGuncelle() } }

    private fun degis(f: (Ayarlar) -> Ayarlar) {
        a = f(a); Takvim.ayarlariYaz(a)
    }

    /** Uygulama öne gelince: izinler ayarlardan değişmiş olabilir */
    fun yenile() {
        bildirimIzni = Bildirimler.izinVar(); tamZamanli = Bildirimler.tamZamanli(); oneGeldi++
        if (a.konum != null) { Takvim.bildirimleriKur(); pencereGuncelle() }
    }

    fun geri(): Boolean = when {
        ekran == Ekran.KonumSec && a.konum != null -> { ekran = Ekran.Ana; true }
        ekran == Ekran.Ayarlar -> { ekran = Ekran.Ana; true }
        ekran == Ekran.Ana && sekme != Sekme.Vakitler -> { sekme = Sekme.Vakitler; true }
        else -> false
    }

    /* ---------- konum ---------- */
    fun konumSec(k: Konum) {
        val ilk = a.konum == null
        degis { it.copy(konum = k) }
        ekran = Ekran.Ana
        Takvim.bildirimleriKur(); pencereGuncelle()
        if (ilk) mesaj = "${k.ad} için vakitler hazır. Ezan bildirimlerini Ayarlar'dan açabilirsin."
    }

    fun gpsIle() {
        if (konumAraniyor) return
        konumAraniyor = true
        KonumServisi.iste { s ->
            konumAraniyor = false
            if (s == null) mesaj = "Konum alınamadı. Konum iznini ve GPS'i kontrol et ya da listeden ilini seç."
            else konumSec(Konum(enYakinIl(s.first, s.second), s.first, s.second, gps = true))
        }
    }

    /** GPS konumuna en yakın il merkezi (yalnız ad için) */
    private fun enYakinIl(e: Double, b: Double): String =
        ILLER.minBy { (it.enlem - e) * (it.enlem - e) + (it.boylam - b) * (it.boylam - b) * 0.6 }.ad + " (konumun)"

    /* ---------- bildirim ---------- */
    fun bildirimDegis(i: Int, acik: Boolean) {
        if (acik && !Bildirimler.izinVar()) {
            Bildirimler.izinIste { izin ->
                bildirimIzni = izin
                if (izin) bildirimDegis(i, true) else mesaj = "Bildirim izni verilmedi. Telefonun ayarlarından açabilirsin."
            }
            return
        }
        degis { it.copy(bildirim = it.bildirim.toMutableList().also { l -> l[i] = acik }) }
        Takvim.bildirimleriKur()
    }
    fun hepsiniAc(acik: Boolean) {
        if (acik && !Bildirimler.izinVar()) { Bildirimler.izinIste { izin -> bildirimIzni = izin; if (izin) hepsiniAc(true) }; return }
        degis { it.copy(bildirim = List(6) { i -> acik && i != 1 }) }   // güneş doğuşu varsayılan kapalı
        Takvim.bildirimleriKur()
    }
    fun onceDegis(dk: Int) { degis { it.copy(once = dk) }; Takvim.bildirimleriKur() }
    fun tamZamanliAc() = Bildirimler.tamZamanliAyarAc()

    /* ---------- tema ---------- */
    fun temaDegis() = degis { it.copy(tema = when (it.tema) { "" -> "acik"; "acik" -> "koyu"; else -> "" }) }

    /* ---------- tesbih ---------- */
    fun tesbihSay() {
        val yeni = a.tesbih + 1
        val hedefte = a.tesbihHedef > 0 && yeni % a.tesbihHedef == 0
        titret(hedefte)
        degis { it.copy(tesbih = yeni, tesbihToplam = it.tesbihToplam + 1) }
    }
    fun tesbihSifirla() = degis { it.copy(tesbih = 0) }
    fun tesbihHedef(h: Int) = degis { it.copy(tesbihHedef = h) }
}
