package com.celikgames.vakit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val VAKIT_IKON: List<ImageVector> = listOf(Icons.Rounded.DarkMode, Icons.Rounded.WbTwilight, Icons.Rounded.LightMode, Icons.Rounded.WbSunny, Icons.Rounded.WbTwilight, Icons.Rounded.Nightlight)

@Composable
fun App(d: UygulamaDurum) {
    VakitTema(d.a.tema) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (d.ekran) {
                        Ekran.KonumSec -> KonumEkrani(d)
                        Ekran.Ayarlar -> AyarlarEkrani(d)
                        is Ekran.SureOku -> { val e = d.ekran as Ekran.SureOku; SureEkrani(d, e.n, e.ayet) }
                        Ekran.Ana -> when (d.sekme) {
                            Sekme.Vakitler -> VakitlerEkrani(d)
                            Sekme.Kuran -> KuranEkrani(d)
                            Sekme.Dualar -> DualarEkrani(d)
                            Sekme.Kible -> KibleEkrani(d)
                            Sekme.Diger -> DigerEkrani(d)
                            Sekme.Imsakiye -> ImsakiyeEkrani(d)
                            Sekme.Tesbih -> TesbihEkrani(d)
                            Sekme.Esma -> EsmaEkrani(d)
                            Sekme.DiniGunler -> DiniGunlerEkrani(d)
                            Sekme.Kaza -> KazaEkrani(d)
                        }
                    }
                    d.mesaj?.let { m ->
                        LaunchedEffect(m) { delay(3500); d.mesaj = null }
                        Snackbar(Modifier.align(Alignment.BottomCenter).padding(12.dp)) { Text(m) }
                    }
                }
                if (d.ekran == Ekran.Ana) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        Sekme.ALT.forEach { s ->
                            val secili = d.sekme == s || (s == Sekme.Diger && d.sekme !in Sekme.ALT)
                            NavigationBarItem(selected = secili, onClick = { d.sekme = s }, label = { Text(s.ad, maxLines = 1) }, icon = {
                                Icon(when (s) {
                                    Sekme.Vakitler -> Icons.Rounded.Schedule; Sekme.Kuran -> Icons.AutoMirrored.Rounded.MenuBook
                                    Sekme.Dualar -> Icons.Rounded.VolunteerActivism; Sekme.Kible -> Icons.Rounded.Explore
                                    else -> Icons.Rounded.GridView
                                }, null)
                            })
                        }
                    }
                }
            }
        }
    }
}

/* ---------- ortak parçalar ---------- */
@Composable
fun Ust(baslik: String, geri: (() -> Unit)? = null, eylem: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (geri != null) IconButton(onClick = geri) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } else Spacer(Modifier.width(12.dp))
        Text(baslik, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        eylem()
    }
}

@Composable
fun Kart(modifier: Modifier = Modifier, icerik: @Composable ColumnScope.() -> Unit) {
    val s = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(s).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outline, s).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = icerik)
}

@Composable
fun Soluk(m: String, modifier: Modifier = Modifier, boyut: Int = 13) = Text(m, modifier, fontSize = boyut.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = (boyut + 5).sp)

/* ---------- vakitler ---------- */
@Composable
fun VakitlerEkrani(d: UygulamaDurum) {
    val k = d.a.konum ?: return
    var simdi by remember { mutableLongStateOf(Takvim.simdiMs()) }
    LaunchedEffect(Unit) { while (true) { delay(1000 - simdi % 1000); simdi = Takvim.simdiMs() } }
    val dk = remember(simdi / 60_000, k) { Takvim.durum(k, simdi) }
    val kalan = dk.sonrakiMs - simdi
    // vakit girince (kalan sıfırı geçince) yeniden hesapla
    val durum = if (kalan < 0) remember(simdi / 1000) { Takvim.durum(k, simdi) } else dk
    val bugun = Takvim.bugun(k)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Ust("Vakit") { IconButton({ d.ekran = Ekran.Ayarlar }) { Icon(Icons.Rounded.Settings, "Ayarlar") } }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Kahraman kart: konum, tarih, sonraki vakte kalan süre
            val s = RoundedCornerShape(22.dp)
            Column(Modifier.fillMaxWidth().clip(s)
                .background(Brush.linearGradient(listOf(Color(0xFF0E6B57), Color(0xFF0A4A3D), Color(0xFF07332A))))
                .padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.clickable { d.ekran = Ekran.KonumSec }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, tint = ALTIN, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(k.ad, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Icon(Icons.Rounded.ExpandMore, "Konumu değiştir", tint = Color.White.copy(alpha = .7f), modifier = Modifier.size(18.dp))
                }
                Text(Takvim.tarihYaz(bugun), color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                Text(hicriTarih(simdi), color = ALTIN, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                val ad = VAKIT_ADLARI[durum.sonraki % 6]
                Text(if (durum.sonraki == 6) "Yarın imsaka kalan" else "$ad vaktine kalan", color = Color.White.copy(alpha = .85f), fontSize = 14.sp)
                Text(Takvim.kalanYaz(durum.sonrakiMs - simdi), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            // Günün vakitleri
            Kart {
                durum.gun.dk.forEachIndexed { i, m ->
                    val su = i == durum.simdiki && durum.simdiki >= 0
                    val sonraki = i == durum.sonraki
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (su) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(VAKIT_IKON[i], null, tint = if (su) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(VAKIT_ADLARI[i], Modifier.weight(1f), fontSize = 17.sp, fontWeight = if (su) FontWeight.Bold else FontWeight.Medium)
                        if (d.a.bildirim.getOrElse(i) { false } && d.bildirimIzni) Icon(Icons.Rounded.NotificationsActive, "Bildirim açık", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp).padding(end = 2.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(saatYaz(m), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = if (sonraki) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (d.a.namazTakibi) NamazTakibiKarti(d, bugun, durum.simdiki)
            YaklasanDiniGunKarti(d, bugun)
            if (d.a.bildirim.none { it } || !d.bildirimIzni) {
                Kart {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.NotificationsNone, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) { Text("Ezan vakti bildirimi", fontWeight = FontWeight.SemiBold); Soluk("Her vakit girince telefonun haber versin.") }
                        Button({ d.hepsiniAc(true) }) { Text("Aç") }
                    }
                }
            }
            Soluk("Vakitler Diyanet İşleri Başkanlığının yöntemiyle telefonda hesaplanır; resmî takvimle en fazla 1-2 dakika fark olabilir.", Modifier.padding(4.dp), 12)
            Spacer(Modifier.height(8.dp))
        }
    }
}

/* ---------- imsakiye ---------- */
@Composable
fun ImsakiyeEkrani(d: UygulamaDurum) {
    val k = d.a.konum ?: return
    val bugun = remember(k) { Takvim.bugun(k) }
    var kayma by remember { mutableIntStateOf(0) }
    val ilk = remember(kayma) { kotlinx.datetime.LocalDate(bugun.year, bugun.monthNumber, 1).plusAy(kayma) }
    val gunler = remember(ilk, k) { generateSequence(ilk) { Takvim.gunEkle(it, 1) }.takeWhile { it.monthNumber == ilk.monthNumber }.map { it to Takvim.gunVakit(k, it) }.toList() }
    Column(Modifier.fillMaxSize()) {
        Ust("İmsakiye", { d.sekme = Sekme.Diger })
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ kayma-- }) { Icon(Icons.Rounded.ChevronLeft, "Önceki ay") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${AYLAR[ilk.monthNumber - 1]} ${ilk.year}", fontWeight = FontWeight.Bold, fontSize = 17.sp); Soluk(k.ad, boyut = 12)
            }
            IconButton({ kayma++ }) { Icon(Icons.Rounded.ChevronRight, "Sonraki ay") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text("Gün", Modifier.weight(1.1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VAKIT_ADLARI.forEach { Text(it, Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
            itemsIndexed(gunler) { _, (g, v) ->
                val bu = g == bugun
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(if (bu) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).padding(horizontal = 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("${g.dayOfMonth} ${GUNLER[g.dayOfWeek.ordinal].take(3)}", Modifier.weight(1.1f), fontSize = 13.sp, fontWeight = if (bu) FontWeight.Bold else FontWeight.Normal)
                    v.dk.forEach { Text(saatYaz(it), Modifier.weight(1f), fontSize = 13.sp, textAlign = TextAlign.Center, fontWeight = if (bu) FontWeight.Bold else FontWeight.Normal) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
            }
        }
    }
}

private fun kotlinx.datetime.LocalDate.plusAy(n: Int): kotlinx.datetime.LocalDate {
    var y = year; var m = monthNumber + n
    while (m > 12) { m -= 12; y++ }; while (m < 1) { m += 12; y-- }
    return kotlinx.datetime.LocalDate(y, m, 1)
}

/* ---------- tesbih ---------- */
@Composable
fun TesbihEkrani(d: UygulamaDurum) {
    val a = d.a
    val tur = if (a.tesbihHedef > 0) a.tesbih % a.tesbihHedef else a.tesbih
    val tamTur = if (a.tesbihHedef > 0) a.tesbih / a.tesbihHedef else 0
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Ust("Tesbih", { d.sekme = Sekme.Diger })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 99, 100, 0).forEach { h ->
                FilterChip(a.tesbihHedef == h, { d.tesbihHedef(h) }, label = { Text(if (h == 0) "Sınırsız" else "$h") })
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(260.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary, Color(0xFF07332A))))
            .clickable { d.tesbihSay() }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$tur", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold)
                if (a.tesbihHedef > 0) Text("/ ${a.tesbihHedef}", color = Color.White.copy(alpha = .75f), fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Soluk("Dokunarak say · hedefe ulaşınca titrer", boyut = 13)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Soluk("Tur: $tamTur · Toplam: ${a.tesbihToplam}", boyut = 14)
            OutlinedButton({ d.tesbihSifirla() }) { Icon(Icons.Rounded.RestartAlt, null); Spacer(Modifier.width(6.dp)); Text("Sıfırla") }
        }
    }
}

/* ---------- esmâ ---------- */
@Composable
fun EsmaEkrani(d: UygulamaDurum) {
    Column(Modifier.fillMaxSize()) {
        Ust("Esmâ-ül Hüsnâ", { d.sekme = Sekme.Diger })
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(ESMA) { i, (ad, anlam) ->
                Kart {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column { Text(ad, fontWeight = FontWeight.Bold, fontSize = 17.sp); Soluk(anlam, boyut = 14) }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

/* ---------- konum seçimi ---------- */
@Composable
fun KonumEkrani(d: UygulamaDurum) {
    var ara by remember { mutableStateOf("") }
    val liste = remember(ara) { val q = trKucuk(ara.trim()); if (q.isEmpty()) ILLER else ILLER.filter { trKucuk(it.ad).contains(q) } }
    Column(Modifier.fillMaxSize()) {
        Ust(if (d.a.konum == null) "Konumun" else "Konumu değiştir", if (d.a.konum != null) ({ d.ekran = Ekran.Ana }) else null)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (d.a.konum == null) Soluk("Vakitler bulunduğun yere göre hesaplanır. Konum yalnızca telefonunda kullanılır, hiçbir yere gönderilmez.", boyut = 14)
            Button({ d.gpsIle() }, Modifier.fillMaxWidth().height(50.dp), enabled = !d.konumAraniyor) {
                if (d.konumAraniyor) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.Rounded.MyLocation, null)
                Spacer(Modifier.width(8.dp)); Text(if (d.konumAraniyor) "Konum bulunuyor…" else "Konumumu kullan (en doğru)")
            }
            OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), placeholder = { Text("Ya da ilini ara") }, singleLine = true, leadingIcon = { Icon(Icons.Rounded.Search, null) })
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
            itemsIndexed(liste) { _, il ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { d.konumSec(il) }.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(il.ad, Modifier.weight(1f), fontSize = 16.sp)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/* ---------- ayarlar ---------- */
@Composable
fun AyarlarEkrani(d: UygulamaDurum) {
    val a = d.a
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Ust("Ayarlar", { d.ekran = Ekran.Ana })
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Kart {
                Row(Modifier.fillMaxWidth().clickable { d.ekran = Ekran.KonumSec }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Konum", fontWeight = FontWeight.SemiBold); Soluk(a.konum?.ad ?: "Seçilmedi") }
                    Text("Değiştir", color = MaterialTheme.colorScheme.primary)
                }
            }
            Text("BİLDİRİMLER", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            Kart {
                if (!d.bildirimIzni && a.bildirim.any { it }) Soluk("Bildirim izni kapalı. Telefonun ayarlarından açmazsan bildirim gelmez.", boyut = 13)
                VAKIT_ADLARI.forEachIndexed { i, ad ->
                    val acik = a.bildirim.getOrElse(i) { false } && d.bildirimIzni
                    var menu by remember { mutableStateOf(false) }
                    val ses = a.ezanSes.getOrElse(i) { "bildirim" }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(VAKIT_IKON[i], null, tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ad, fontSize = 16.sp)
                            if (acik) Box {
                                Text(EZAN_SESLERI.firstOrNull { it.first == ses }?.second ?: "Bildirim sesi", color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { menu = true }.padding(vertical = 2.dp))
                                DropdownMenu(menu, { menu = false }) {
                                    EZAN_SESLERI.forEach { (k, adS) ->
                                        DropdownMenuItem({ Text(adS) }, { menu = false; d.ezanSesDegis(i, k) },
                                            leadingIcon = { if (k == ses) Icon(Icons.Rounded.Check, null) })
                                    }
                                }
                            }
                        }
                        if (acik && ses in setOf("ezan", "sabah", "kisa")) IconButton({ d.onizle(ses, i) }) {
                            Icon(if (d.onizlenen != null) Icons.Rounded.StopCircle else Icons.Rounded.PlayCircle, "Sesi dinle", tint = MaterialTheme.colorScheme.primary)
                        }
                        Switch(acik, { d.bildirimDegis(i, it) })
                    }
                }
                if (IPHONE && a.bildirim.any { it }) Soluk("iPhone'da bildirim sesi en fazla 30 saniye olabildiği için vakit girince kısa ezan çalar; bildirime dokununca ya da uygulama açıkken ezanın tamamı okunur.", boyut = 12)
                else if (a.bildirim.any { it }) Soluk("Tam ezan, telefon sessiz ya da titreşimdeyken okunmaz; okunurken bildirimdeki \"Durdur\" ile susturabilirsin.", boyut = 12)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Vakitten önce de hatırlat", fontWeight = FontWeight.SemiBold)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 15, 30, 45).forEach { m -> FilterChip(a.once == m, { d.onceDegis(m) }, label = { Text(if (m == 0) "Hayır" else "$m dk önce") }) }
                }
                if (a.once > 0) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
                        ONCE_SESLERI.forEach { (k, adS) -> FilterChip(a.onceSes == k, { d.onceSesDegis(k) }, label = { Text(adS) }) }
                        if (a.onceSes == "zil") IconButton({ d.onizle("zil", 0) }) { Icon(Icons.Rounded.PlayCircle, "Zili dinle", tint = MaterialTheme.colorScheme.primary) }
                    }
                }
                if (!d.tamZamanli && a.bildirim.any { it }) {
                    Soluk("Bildirimlerin dakikası dakikasına gelmesi için telefonun \"Alarm ve hatırlatıcılar\" izni gerekli; yoksa birkaç dakika gecikebilir.", boyut = 13)
                    OutlinedButton({ d.tamZamanliAc() }) { Text("İzni aç") }
                }
            }
            Text("KUR'AN DİNLEME", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            Kart {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Meali telefonun yerel sesiyle oku")
                        Soluk(if (a.mealYerel) "Açık: telefonun metin okuma sesi" else "Kapalı: hazır kayıt (Diyanet Vakfı meali)", boyut = 13)
                    }
                    Switch(a.mealYerel, { d.mealYerelDegis(it) })
                }
                if (a.mealYerel) {
                    if (!Seslendir.hazir()) Soluk("Telefonda Türkçe ses bulunamadı; meal hazır kayıttan okunur.", boyut = 13)
                    else {
                        Row(Modifier.fillMaxWidth().clickable { d.yerelSesDegis() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Ses", Modifier.weight(1f)); Soluk(d.yerelSesAdi(), boyut = 14)
                        }
                        Row(Modifier.fillMaxWidth().clickable { d.sesHiziDegis() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Okuma hızı", Modifier.weight(1f)); Soluk("${(a.sesHizi * 100).toInt()}%", boyut = 14)
                        }
                    }
                }
            }
            Text("GÖRÜNÜM", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            Kart {
                Row(Modifier.fillMaxWidth().clickable { d.temaDegis() }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Contrast, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp))
                    Text("Tema", Modifier.weight(1f)); Soluk(when (a.tema) { "acik" -> "Açık"; "koyu" -> "Koyu"; else -> "Telefona uy" }, boyut = 14)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .5f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TaskAlt, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Namaz takibi"); Soluk("Vakitler ekranında bugün kıldıklarını işaretle", boyut = 12) }
                    Switch(a.namazTakibi, { d.namazTakibiDegis(it) })
                }
            }
            Kart {
                Text("Hesaplama yöntemi", fontWeight = FontWeight.SemiBold)
                Soluk("Diyanet İşleri Başkanlığı: imsak 18°, yatsı 17°, ikindi asr-ı evvel (gölge boyu bir misli); temkin: güneş −7, öğle +5, ikindi +4, akşam +7 dakika. Vakitler internetsiz, telefonun içinde hesaplanır.", boyut = 13)
                Soluk("Gizlilik: konumun ve ayarların yalnızca bu telefonda saklanır. Vakit tamamen ücretsizdir; reklam yoktur, hiçbir veri toplanmaz.", boyut = 13)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
