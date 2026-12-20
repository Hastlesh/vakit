package com.celikgames.vakit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/* =====================================================================
 * Dini günler ve geceler — Diyanet İşleri Başkanlığı takvimi
 * Kaynak: vakithesaplama.diyanet.gov.tr (2026: dinigunler.php?yil=2026, 2027: icerik.php?icerik=154)
 * Yeni yıl açıklanınca listeye eklenir.
 * ===================================================================== */
data class DiniGun(val ad: String, val tarih: LocalDate, val gece: Boolean, val aciklama: String)

private fun g(ad: String, t: String, gece: Boolean = false, a: String = "") = DiniGun(ad, LocalDate.parse(t), gece, a)

private const val KANDIL = "Kandil gecesi, tarihteki günden önceki akşam (akşam namazıyla) başlar."
val DINI_GUNLER: List<DiniGun> = listOf(
    g("Miraç Kandili", "2026-01-15", true, KANDIL),
    g("Berat Kandili", "2026-02-02", true, KANDIL),
    g("Ramazan Başlangıcı", "2026-02-19", a = "İlk oruç. İlk sahur ve teravih bir önceki gece."),
    g("Kadir Gecesi", "2026-03-16", true, "Kur'an'ın indirilmeye başlandığı gece; bin aydan hayırlıdır."),
    g("Ramazan Bayramı Arefesi", "2026-03-19"),
    g("Ramazan Bayramı (1. gün)", "2026-03-20"), g("Ramazan Bayramı (2. gün)", "2026-03-21"), g("Ramazan Bayramı (3. gün)", "2026-03-22"),
    g("Kurban Bayramı Arefesi", "2026-05-26"),
    g("Kurban Bayramı (1. gün)", "2026-05-27"), g("Kurban Bayramı (2. gün)", "2026-05-28"), g("Kurban Bayramı (3. gün)", "2026-05-29"), g("Kurban Bayramı (4. gün)", "2026-05-30"),
    g("Hicri Yılbaşı (1448)", "2026-06-16"),
    g("Aşure Günü", "2026-06-25"),
    g("Mevlid Kandili", "2026-08-24", true, KANDIL),
    g("Üç Ayların Başlangıcı", "2026-12-10", a = "Recep, Şaban ve Ramazan ayları başlar."),
    g("Regaib Kandili", "2026-12-10", true, KANDIL),
    g("Miraç Kandili", "2027-01-04", true, KANDIL),
    g("Berat Kandili", "2027-01-22", true, KANDIL),
    g("Ramazan Başlangıcı", "2027-02-08", a = "İlk oruç. İlk sahur ve teravih bir önceki gece."),
    g("Kadir Gecesi", "2027-03-05", true, "Kur'an'ın indirilmeye başlandığı gece; bin aydan hayırlıdır."),
    g("Ramazan Bayramı Arefesi", "2027-03-08"),
    g("Ramazan Bayramı (1. gün)", "2027-03-09"), g("Ramazan Bayramı (2. gün)", "2027-03-10"), g("Ramazan Bayramı (3. gün)", "2027-03-11"),
    g("Kurban Bayramı Arefesi", "2027-05-15"),
    g("Kurban Bayramı (1. gün)", "2027-05-16"), g("Kurban Bayramı (2. gün)", "2027-05-17"), g("Kurban Bayramı (3. gün)", "2027-05-18"), g("Kurban Bayramı (4. gün)", "2027-05-19"),
    g("Hicri Yılbaşı (1449)", "2027-06-06"),
    g("Aşure Günü", "2027-06-15"),
    g("Mevlid Kandili", "2027-08-13", true, KANDIL),
    g("Üç Ayların Başlangıcı", "2027-11-29", a = "Recep, Şaban ve Ramazan ayları başlar."),
    g("Regaib Kandili", "2027-12-02", true, KANDIL),
    g("Miraç Kandili", "2027-12-24", true, KANDIL),
)

/** Bugünden itibaren en yakın dini gün (bayramların 2-4. günleri atlanır) */
fun yaklasanDiniGun(bugun: LocalDate): DiniGun? =
    DINI_GUNLER.firstOrNull { it.tarih >= bugun && !it.ad.contains("2. gün") && !it.ad.contains("3. gün") && !it.ad.contains("4. gün") }

fun gunFarki(a: LocalDate, b: LocalDate): Int = (b.toEpochDays() - a.toEpochDays())

fun kalanYazi(n: Int): String = when (n) { 0 -> "Bugün"; 1 -> "Yarın"; else -> "$n gün sonra" }

@Composable
fun YaklasanDiniGunKarti(d: UygulamaDurum, bugun: LocalDate) {
    val y = yaklasanDiniGun(bugun) ?: return
    val n = gunFarki(bugun, y.tarih)
    if (n > 45) return
    Kart(Modifier.clickable { d.sekme = Sekme.DiniGunler }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (y.gece) Icons.Rounded.Nightlight else Icons.Rounded.Celebration, null, tint = ALTIN)
            Column(Modifier.weight(1f)) {
                Text(y.ad, fontWeight = FontWeight.SemiBold)
                Soluk(if (y.gece && n >= 1) "${kalanYazi(n)} · gecesi ${if (n == 1) "bu akşam" else "${GUNLER[Takvim.gunEkle(y.tarih, -1).dayOfWeek.ordinal]} akşamı"}"
                      else "${kalanYazi(n)} · ${y.tarih.dayOfMonth} ${AYLAR[y.tarih.monthNumber - 1]}")
            }
            Text("Tümü", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun DiniGunlerEkrani(d: UygulamaDurum) {
    val bugun = remember { Takvim.bugun(d.a.konum) }
    val gelecek = DINI_GUNLER.filter { it.tarih >= bugun }
    val gecmis = DINI_GUNLER.filter { it.tarih < bugun && it.tarih.year == bugun.year }.reversed()
    Column(Modifier.fillMaxSize()) {
        Ust("Dini Günler", { d.sekme = Sekme.Diger })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var yil = -1
            gelecek.forEach { g ->
                if (g.tarih.year != yil) { yil = g.tarih.year; Text("$yil", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 6.dp)) }
                DiniGunSatiri(g, gunFarki(bugun, g.tarih))
            }
            if (gecmis.isNotEmpty()) {
                Text("Bu yıl geçenler", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                gecmis.forEach { DiniGunSatiri(it, null) }
            }
            Soluk("Tarihler Diyanet İşleri Başkanlığının dini günler takviminden alınmıştır (vakithesaplama.diyanet.gov.tr). Kandiller, belirtilen günden önceki akşam başlar.", Modifier.padding(vertical = 10.dp), 12)
        }
    }
}

@Composable
private fun DiniGunSatiri(g: DiniGun, kalan: Int?) {
    val s = RoundedCornerShape(14.dp)
    val vurgu = kalan != null && kalan <= 7
    Row(Modifier.fillMaxWidth().clip(s).background(if (vurgu) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
        .border(1.dp, MaterialTheme.colorScheme.outline, s).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${g.tarih.dayOfMonth}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (kalan == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
            Text(AYLAR[g.tarih.monthNumber - 1].take(3), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(g.ad, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Soluk(GUNLER[g.tarih.dayOfWeek.ordinal] + (if (g.aciklama.isNotEmpty()) " · ${g.aciklama}" else ""), boyut = 12)
        }
        if (kalan != null) Text(kalanYazi(kalan), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End, modifier = Modifier.padding(start = 6.dp))
    }
}

/* =====================================================================
 * Namaz takibi (bugün kılınanlar) + kaza namazı sayacı — yalnız bu telefonda
 * ===================================================================== */
@Serializable
data class NamazKayit(
    /** "2026-12-20" → kılınan vakitler bit maskesi (0 sabah, 1 öğle, 2 ikindi, 3 akşam, 4 yatsı) */
    val gunler: Map<String, Int> = emptyMap(),
    /** kaza borcu: sabah, öğle, ikindi, akşam, yatsı, vitir */
    val kaza: List<Int> = List(6) { 0 },
)

val NAMAZLAR = listOf("Sabah", "Öğle", "İkindi", "Akşam", "Yatsı")
val KAZA_ADLARI = NAMAZLAR + "Vitir"

object NamazTakip {
    fun oku(): NamazKayit = Depo.oku("namaz")?.let { runCatching { JSON.decodeFromString(NamazKayit.serializer(), it) }.getOrNull() } ?: NamazKayit()
    fun yaz(k: NamazKayit) {
        // yalnız son 400 gün tutulur
        val g = if (k.gunler.size > 400) k.gunler.toSortedMap().entries.toList().takeLast(400).associate { it.key to it.value } else k.gunler
        Depo.yaz("namaz", JSON.encodeToString(NamazKayit.serializer(), k.copy(gunler = g)))
    }
    /** Arka arkaya 5 vakti de kılınan gün sayısı (bugün tamamlanmadıysa dünden geriye sayılır) */
    fun seri(k: NamazKayit, bugun: LocalDate): Int {
        var g = if ((k.gunler[bugun.toString()] ?: 0) == 31) bugun else Takvim.gunEkle(bugun, -1)
        var n = 0
        while ((k.gunler[g.toString()] ?: 0) == 31) { n++; g = Takvim.gunEkle(g, -1) }
        return n
    }
}

@Composable
fun NamazTakibiKarti(d: UygulamaDurum, bugun: LocalDate, simdikiVakit: Int) {
    val kayit = d.namaz
    val maske = kayit.gunler[bugun.toString()] ?: 0
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bugün kıldıklarım", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val seri = NamazTakip.seri(kayit, bugun)
            if (seri > 0) Text("🔥 $seri gün", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ALTIN)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NAMAZLAR.forEachIndexed { i, ad ->
                val kilindi = maske and (1 shl i) != 0
                // vakti henüz girmemiş namaz işaretlenemez (sabah=imsak 0, öğle 2, ikindi 3, akşam 4, yatsı 5)
                val girdi = simdikiVakit >= listOf(0, 2, 3, 4, 5)[i]
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = girdi || kilindi) { d.namazIsaretle(bugun, i) }.padding(4.dp)) {
                    Box(Modifier.size(40.dp).clip(CircleShape)
                        .background(if (kilindi) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(2.dp, if (kilindi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = if (girdi) 1f else .4f), CircleShape),
                        contentAlignment = Alignment.Center) {
                        if (kilindi) Icon(Icons.Rounded.Check, "Kılındı", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Text(ad, fontSize = 12.sp, color = if (girdi || kilindi) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f))
                }
            }
        }
        val toplam = kayit.kaza.sum()
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { d.sekme = Sekme.Kaza }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Soluk(if (toplam > 0) "Kaza borcu: $toplam namaz" else "Kaza namazı takibi", Modifier.weight(1f))
            Text(if (toplam > 0) "Düzenle" else "Aç", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun KazaEkrani(d: UygulamaDurum) {
    val k = d.namaz
    var ekleAcik by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Ust("Kaza Namazları", { d.sekme = Sekme.Diger })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kart {
                Text("Toplam kaza borcu", fontWeight = FontWeight.SemiBold)
                Text("${k.kaza.sum()}", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Soluk("Bir kaza namazı kıldığında o vaktin yanındaki − düğmesine bas. Sayılar yalnız bu telefonda saklanır.")
            }
            Kart {
                KAZA_ADLARI.forEachIndexed { i, ad ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(ad, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        IconButton({ d.kazaDegis(i, -1) }, enabled = k.kaza[i] > 0) { Icon(Icons.Rounded.RemoveCircleOutline, "$ad kılındı (bir azalt)") }
                        Text("${k.kaza[i]}", Modifier.widthIn(min = 52.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        IconButton({ d.kazaDegis(i, 1) }) { Icon(Icons.Rounded.AddCircleOutline, "$ad bir artır") }
                    }
                    if (i < KAZA_ADLARI.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                }
            }
            OutlinedButton({ ekleAcik = true }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.CalendarMonth, null); Spacer(Modifier.width(8.dp)); Text("Gün sayısıyla toplu ekle") }
            Soluk("Toplu ekleme: kılınamayan her gün için 5 vakit + vitir birer artar. Ör. 1 yıl = 365 gün.", Modifier.padding(horizontal = 4.dp), 12)
        }
    }
    if (ekleAcik) {
        var metin by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { ekleAcik = false },
            title = { Text("Kaç günlük kaza?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(metin, { metin = it.filter(Char::isDigit).take(5) }, label = { Text("Gün") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("30" to "1 ay", "365" to "1 yıl", "1825" to "5 yıl").forEach { (v, a) -> AssistChip({ metin = v }, { Text(a) }) }
                    }
                }
            },
            confirmButton = { TextButton({ metin.toIntOrNull()?.takeIf { it > 0 }?.let { d.kazaTopluEkle(it) }; ekleAcik = false }) { Text("Ekle") } },
            dismissButton = { TextButton({ ekleAcik = false }) { Text("Vazgeç") } })
    }
}
