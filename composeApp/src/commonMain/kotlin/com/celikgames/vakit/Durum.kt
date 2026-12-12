package com.celikgames.vakit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Alt menüde ilk 5 sekme görünür; İmsakiye, Tesbih ve Esmâ "Diğer" sekmesinden açılır */
enum class Sekme(val ad: String) {
    Vakitler("Vakitler"), Kuran("Kur'an"), Dualar("Dualar"), Kible("Kıble"), Diger("Diğer"),
    Imsakiye("İmsakiye"), Tesbih("Tesbih"), Esma("Esmâ");

    companion object { val ALT = listOf(Vakitler, Kuran, Dualar, Kible, Diger) }
}

sealed interface Ekran {
    data object Ana : Ekran
    data object KonumSec : Ekran
    data object Ayarlar : Ekran
    /** Sûre okuma (ayet: açılınca gidilecek ayet) */
    data class SureOku(val n: Int, val ayet: Int) : Ekran
}

class UygulamaDurum {
    private val kapsam = MainScope()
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
        ekran is Ekran.SureOku -> { dinlemeDur(); ekran = Ekran.Ana; true }
        ekran == Ekran.Ana && sekme !in Sekme.ALT -> { sekme = Sekme.Diger; true }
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

    /* ---------- Kur'an ---------- */
    fun sureAc(n: Int, ayet: Int) { dinlemeDur(); sekme = Sekme.Kuran; ekran = Ekran.SureOku(n, ayet) }

    /** Okuma yeri + hatim ilerlemesi + günlük okuma (kaydırınca çağrılır) */
    fun kuranSonKaydet(n: Int, ayet: Int) {
        val once = a.okunan[n] ?: 0
        val bugun = Takvim.bugun(a.konum).toString()
        if (a.kuranSonSure == n && a.kuranSonAyet == ayet && ayet <= once) return
        degis { s ->
            var y = s.copy(kuranSonSure = n, kuranSonAyet = ayet)
            if (ayet > once) {
                val fark = ayet - once
                y = y.copy(okunan = s.okunan + (n to ayet),
                    bugunGun = bugun, bugunOkunan = (if (s.bugunGun == bugun) s.bugunOkunan else 0) + fark)
            }
            y
        }
        if (Hatim.toplamOkunan(a.okunan) >= TOPLAM_AYET) {
            degis { it.copy(okunan = emptyMap(), hatimSayisi = it.hatimSayisi + 1) }
            mesaj = "🎉 Hatmini tamamladın! Allah kabul etsin. (${a.hatimSayisi}. hatim)"
        }
    }
    val bugunOkunan: Int get() = if (a.bugunGun == Takvim.bugun(a.konum).toString()) a.bugunOkunan else 0
    fun hedefDegis(ayet: Int) = degis { it.copy(gunlukHedef = ayet) }
    fun hatimSifirla() = degis { it.copy(okunan = emptyMap()) }

    /* ---------- dinleme: meal (telefonun Türkçe sesi) ya da hafız (tilavet) ---------- */
    var dinlenen by mutableStateOf<Pair<Int, Int>?>(null); private set
    var dinlemeModu by mutableStateOf<String?>(null); private set
    private var dinlemeIcerik: SureIcerik? = null

    init { Seslendir.olay = { tip, id -> mealOlay(tip, id) }; Seslendir.secili = a.mealSesi }

    /** mod: hafiz (Arapça) | ikisi (Arapça, ardından meal) | meal */
    fun dinle(mod: String, n: Int, ayet: Int, ic: SureIcerik) {
        dinlemeDur()
        if (mod != a.dinlemeTuru) degis { it.copy(dinlemeTuru = mod) }
        dinlemeModu = mod; dinlemeIcerik = ic
        ayetCal(n, ayet.coerceIn(1, ic.a.size))
    }

    private fun ayetCal(n: Int, ayet: Int) {
        val ic = dinlemeIcerik ?: return
        if (ayet > ic.a.size) { dinlemeDur(); mesaj = "Sûre bitti"; return }
        dinlenen = n to ayet
        kuranSonKaydet(n, ayet)
        if (dinlemeModu == "meal") mealOku(n, ayet)
        else if (TilavetKaynagi.besmeleOnce(n, ayet)) hafizCal(n, ayet, besmele = true)
        else hafizCal(n, ayet, besmele = false)
    }

    private fun mealOku(n: Int, ayet: Int) {
        if (MealKaynagi.kayitMi(a.mealSesi)) { mealKayitCal(n, ayet); return }
        mealTelefon(n, ayet)
    }

    /** Telefonun Türkçe sesiyle meal (kayıt çalınamazsa da buna düşer) */
    private fun mealTelefon(n: Int, ayet: Int) {
        val ic = dinlemeIcerik ?: return
        if (!Seslendir.hazir()) { if (dinlemeModu == "ikisi") ayetCal(n, ayet + 1) else dinlemeDur(); return }
        Seslendir.konus(listOf("$n:$ayet" to ic.a[ayet - 1][1]), a.sesHizi)
    }

    /** Diyanet Vakfı meali hazır kaydı (internetten) */
    private fun mealKayitCal(n: Int, ayet: Int) {
        Oynatici.uzak(MealKaynagi.url(n, ayet)) { ok ->
            if (dinlenen != (n to ayet) || (dinlemeModu != "meal" && dinlemeModu != "ikisi")) return@uzak
            if (ok) ayetCal(n, ayet + 1)
            else if (Seslendir.hazir()) { mesaj = "Meal kaydı çalınamadı, telefonun sesiyle okunuyor"; mealTelefon(n, ayet) }
            else { dinlemeDur(); mesaj = "Meal kaydı çalınamadı. İnternet bağlantını kontrol et." }
        }
    }

    private fun hafizCal(n: Int, ayet: Int, besmele: Boolean) {
        val url = if (besmele) TilavetKaynagi.url(a.hafiz, 1, 1) else TilavetKaynagi.url(a.hafiz, n, ayet)
        Oynatici.uzak(url) { ok ->
            if (dinlenen != (n to ayet) || dinlemeModu == null || dinlemeModu == "meal") return@uzak
            when {
                !ok -> { dinlemeDur(); mesaj = "Hafız sesi çalınamadı. İnternet bağlantını kontrol et." }
                besmele -> hafizCal(n, ayet, besmele = false)
                dinlemeModu == "ikisi" -> mealOku(n, ayet)
                else -> ayetCal(n, ayet + 1)
            }
        }
    }

    private fun mealOlay(tip: String, id: String) {
        val d = dinlenen ?: return
        if ((dinlemeModu != "meal" && dinlemeModu != "ikisi") || id != "${d.first}:${d.second}") return
        when (tip) { "bitti" -> ayetCal(d.first, d.second + 1); "hata" -> dinlemeDur() }
    }

    fun dinlemeDur() {
        val mod = dinlemeModu
        dinlemeModu = null; dinlenen = null; dinlemeIcerik = null
        if (mod == "meal" || mod == "ikisi") Seslendir.sus()
        if (mod != null) Oynatici.dur()
    }

    /** Duadaki ayeti hafızdan dinle (Kur'an'dan alınan dualar) */
    fun duaDinle(s: Int, ayet: Int) { dinlemeDur(); Seslendir.sus(); Oynatici.uzak(TilavetKaynagi.url(a.hafiz, s, ayet)) { ok -> if (!ok) mesaj = "Hafız sesi çalınamadı. İnternet bağlantını kontrol et." } }
    fun hafizDegis() { val c = dinlemeModu; degis { it.copy(hafiz = TilavetKaynagi.sonraki(it.hafiz)) }; if (c != null) mesaj = "Hafız sonraki ayetten itibaren değişir" }
    /** Meal sesini sıradakine geçir ve örnek okut */
    fun mealSesiDegis() {
        // sıra: hazır kayıt → telefonun Türkçe sesleri → hazır kayıt
        val l = listOf(MealKaynagi.KAYIT) + Seslendir.sesler().map { it.first }
        val simdi = if (MealKaynagi.kayitMi(a.mealSesi)) 0 else l.indexOf(a.mealSesi).coerceAtLeast(0)
        val yeni = l[(simdi + 1) % l.size]
        degis { it.copy(mealSesi = yeni) }
        if (yeni != MealKaynagi.KAYIT) Seslendir.secili = yeni
        if (dinlemeModu != null) { mesaj = "Meal sesi sonraki ayetten itibaren değişir"; return }
        Seslendir.sus(); Oynatici.dur()
        if (yeni == MealKaynagi.KAYIT) Oynatici.uzak(MealKaynagi.url(1, 1)) { }
        else Seslendir.konus(listOf("ornek" to "Rahman ve Rahim olan Allah'ın adıyla."), a.sesHizi)
    }
    fun mealSesiAdi(): String {
        if (MealKaynagi.kayitMi(a.mealSesi)) return MealKaynagi.AD
        val l = Seslendir.sesler(); return l.firstOrNull { it.first == a.mealSesi }?.second ?: l.firstOrNull()?.second ?: "—"
    }
    fun sesHiziDegis() = degis { it.copy(sesHizi = when (it.sesHizi) { 1.0 -> 1.25; 1.25 -> 0.85; else -> 1.0 }) }

    /* ---------- ezan sesi ayarları ---------- */
    fun ezanSesDegis(i: Int, ses: String) { degis { it.copy(ezanSes = it.ezanSes.toMutableList().also { l -> while (l.size < 6) l += "bildirim"; l[i] = ses }) }; Takvim.bildirimleriKur() }
    fun onceSesDegis(ses: String) { degis { it.copy(onceSes = ses) }; Takvim.bildirimleriKur() }
    var onizlenen by mutableStateOf<String?>(null); private set
    /** Ayarlarda sesi dinle (tekrar basınca durur) */
    fun onizle(ses: String, vakit: Int) {
        if (onizlenen != null) { Oynatici.dur(); onizlenen = null; return }
        val dosya = when (ses) {
            "ezan" -> if (vakit == 0) "ezan_sabah" else "ezan_normal"; "sabah" -> "ezan_sabah"
            "kisa" -> if (vakit == 0) "kisa_sabah" else "kisa_ezan"; "zil" -> "zil"; else -> null
        } ?: run { mesaj = "Bu seçenekte telefonun kendi bildirim sesi çalar"; return }
        onizlenen = ses
        Oynatici.yerel(dosya) { onizlenen = null }
    }
    fun arapcaBoyut(fark: Int) = degis { it.copy(arapcaBoyut = (it.arapcaBoyut + fark).coerceIn(18, 40)) }
    fun mealDegis() = degis { it.copy(mealGoster = !it.mealGoster) }
}
