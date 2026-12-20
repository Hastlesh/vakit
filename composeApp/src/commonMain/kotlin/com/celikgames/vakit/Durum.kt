package com.celikgames.vakit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Alt menüde ilk 5 sekme görünür; İmsakiye, Tesbih ve Esmâ "Diğer" sekmesinden açılır */
enum class Sekme(val ad: String) {
    Vakitler("Vakitler"), Kuran("Kur'an"), Dualar("Dualar"), Kible("Kıble"), Diger("Diğer"),
    Imsakiye("İmsakiye"), Tesbih("Tesbih"), Esma("Esmâ"), DiniGunler("Dini Günler"), Kaza("Kaza Namazları");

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
    /** namaz takibi + kaza borcu (yalnız bu telefonda) */
    var namaz by mutableStateOf(NamazTakip.oku()); private set

    fun namazIsaretle(gun: kotlinx.datetime.LocalDate, i: Int) {
        val m = (namaz.gunler[gun.toString()] ?: 0) xor (1 shl i)
        namaz = namaz.copy(gunler = namaz.gunler + (gun.toString() to m)); NamazTakip.yaz(namaz)
        if (m == 31) { titret(true); mesaj = "Allah kabul etsin. Bugünün 5 vakti tamam." } else titret(false)
    }
    fun kazaDegis(i: Int, fark: Int) {
        namaz = namaz.copy(kaza = namaz.kaza.mapIndexed { j, v -> if (j == i) (v + fark).coerceIn(0, 99_999) else v }); NamazTakip.yaz(namaz); titret(false)
    }
    fun kazaTopluEkle(gun: Int) {
        namaz = namaz.copy(kaza = namaz.kaza.map { (it + gun).coerceAtMost(99_999) }); NamazTakip.yaz(namaz)
        mesaj = "$gun günlük kaza eklendi"
    }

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
    fun namazTakibiDegis(acik: Boolean) = degis { it.copy(namazTakibi = acik) }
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

    init { Seslendir.olay = { tip, id -> mealOlay(tip, id) }; Seslendir.secili = a.yerelSes }

    /** Meal normalde Diyanet Vakfı hazır kaydından okunur; Ayarlar'da yerel ses açıksa telefonun sesiyle */
    private fun mealOku(n: Int, ayet: Int) {
        if (a.mealYerel && Seslendir.hazir()) {
            val ic = dinlemeIcerik ?: return
            Seslendir.konus(listOf("$n:$ayet" to ic.a[ayet - 1][1]), a.sesHizi)
            return
        }
        Oynatici.uzak(MealKaynagi.url(n, ayet)) { ok ->
            if (dinlenen != (n to ayet) || (dinlemeModu != "meal" && dinlemeModu != "ikisi")) return@uzak
            if (ok) ayetCal(n, ayet + 1)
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
        if (mod != null) { Seslendir.sus(); Oynatici.dur() }
    }

    /* ---------- Ayarlar: meal sesi (normal hazır kayıt, isteyen yerel ses) ---------- */
    fun mealYerelDegis(acik: Boolean) {
        dinlemeDur()
        degis { it.copy(mealYerel = acik) }
        if (acik) yerelOrnek() else Oynatici.uzak(MealKaynagi.url(1, 1)) { }
    }
    fun yerelSesDegis() {
        val l = Seslendir.sesler().map { it.first }
        if (l.isEmpty()) return
        val yeni = l[(l.indexOf(Seslendir.secili).coerceAtLeast(0) + 1) % l.size]
        degis { it.copy(yerelSes = yeni) }; Seslendir.secili = yeni
        yerelOrnek()
    }
    fun yerelSesAdi(): String {
        val l = Seslendir.sesler(); return l.firstOrNull { it.first == a.yerelSes }?.second ?: l.firstOrNull()?.second ?: "—"
    }
    fun sesHiziDegis() { degis { it.copy(sesHizi = when (it.sesHizi) { 1.0 -> 1.25; 1.25 -> 0.85; else -> 1.0 }) }; yerelOrnek() }
    private fun yerelOrnek() {
        dinlemeDur(); Oynatici.dur(); Seslendir.sus()
        if (Seslendir.hazir()) Seslendir.konus(listOf("ornek" to "Rahman ve Rahim olan Allah'ın adıyla."), a.sesHizi)
    }

    /** Duadaki ayeti hafızdan dinle (Kur'an'dan alınan dualar) */
    fun duaDinle(s: Int, ayet: Int) { dinlemeDur(); Oynatici.uzak(TilavetKaynagi.url(a.hafiz, s, ayet)) { ok -> if (!ok) mesaj = "Hafız sesi çalınamadı. İnternet bağlantını kontrol et." } }
    /** Duadaki ayetin mealini hazır kayıttan dinle */
    fun duaMealDinle(s: Int, ayet: Int) { dinlemeDur(); Oynatici.uzak(MealKaynagi.url(s, ayet)) { ok -> if (!ok) mesaj = "Meal kaydı çalınamadı. İnternet bağlantını kontrol et." } }
    fun hafizDegis() { val c = dinlemeModu; degis { it.copy(hafiz = TilavetKaynagi.sonraki(it.hafiz)) }; if (c != null) mesaj = "Hafız sonraki ayetten itibaren değişir" }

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
