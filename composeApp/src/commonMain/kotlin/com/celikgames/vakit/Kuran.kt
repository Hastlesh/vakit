package com.celikgames.vakit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celikgames.vakit.kaynak.Res
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.ExperimentalResourceApi

/*
 * Kur'an-ı Kerim ve Dualar.
 * Arapça metin: Tanzil Projesi (tanzil.net), CC BY 3.0 — metin DEĞİŞTİRİLMEDEN gösterilir, kaynak ve bağlantı Ayarlar'da.
 * Meal: Diyanet Vakfı (Tanzil.net üzerinden, icerik/meal_vakfi.py; ses: alquran.cloud tr.vakfi-audio) — yalnız ticari olmayan kullanım: Vakit ücretsiz ve reklamsız kalmalı.
 * Veri: composeResources/files/kuran/NNN.json, files/dualar.json (icerik/kuran_hazirla.py üretir).
 */

@Serializable data class Sure(val n: Int, val ad: String, val ayet: Int)
@Serializable data class SureIcerik(val n: Int, val a: List<List<String>>)
@Serializable data class Dua(val ad: String, val kat: String, val ar: String, val okunus: String, val anlam: String, val kaynak: String = "",
    val sure: Int? = null, val ayet: Int? = null)

object KuranVeri {
    private var sureler: List<Sure>? = null
    private var dualar: List<Dua>? = null
    private val onbellek = mutableMapOf<Int, SureIcerik>()

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun metin(yol: String) = Res.readBytes("files/$yol").decodeToString()

    suspend fun sureler(): List<Sure> = sureler ?: JSON.decodeFromString<List<Sure>>(metin("kuran/sureler.json")).also { sureler = it }
    suspend fun dualar(): List<Dua> = dualar ?: JSON.decodeFromString<List<Dua>>(metin("dualar.json")).also { dualar = it }
    suspend fun sure(n: Int): SureIcerik = onbellek[n] ?: JSON.decodeFromString<SureIcerik>(metin("kuran/${n.toString().padStart(3, '0')}.json")).also {
        if (onbellek.size > 6) onbellek.clear()
        onbellek[n] = it
    }
}

private val YESIL_GECIS = Brush.linearGradient(listOf(Color(0xFF0E6B57), Color(0xFF0A4A3D), Color(0xFF07332A)))

/** Arapça metin: sağdan sola, ayarlanabilir boyut */
@Composable
fun Arapca(metin: String, boyut: Int, modifier: Modifier = Modifier) {
    Text(metin, modifier.fillMaxWidth(), fontSize = boyut.sp, lineHeight = (boyut * 1.9f).sp, textAlign = TextAlign.Right,
        style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl), color = MaterialTheme.colorScheme.onSurface)
}

/* ---------- Kur'an: sure listesi ---------- */
@Composable
fun KuranEkrani(d: UygulamaDurum) {
    var sureler by remember { mutableStateOf<List<Sure>>(emptyList()) }
    LaunchedEffect(Unit) { sureler = KuranVeri.sureler() }
    var ara by remember { mutableStateOf("") }
    val liste = remember(ara, sureler) {
        val q = trKucuk(ara.trim()).filter { it.isLetterOrDigit() }
        if (q.isEmpty()) sureler else sureler.filter { trKucuk(it.ad).filter { c -> c.isLetterOrDigit() }.contains(q) || it.n.toString() == q }
    }
    var bolum by remember { mutableStateOf(0) }   // 0 sûreler · 1 cüzler · 2 Kur'an'da ara
    Column(Modifier.fillMaxSize()) {
        Ust("Kur'an-ı Kerim")
        Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sûreler", "Cüzler", "Kur'an'da ara").forEachIndexed { i, ad -> FilterChip(bolum == i, { bolum = i }, label = { Text(ad) }) }
        }
        when (bolum) {
            1 -> { CuzlerListesi(d, sureler); return@Column }
            2 -> { KuranAramaBolumu(d, sureler); return@Column }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ara.isEmpty()) item { HatimKarti(d) }
            val son = d.a.kuranSonSure
            if (son > 0 && ara.isEmpty()) item {
                val s = sureler.getOrNull(son - 1)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(YESIL_GECIS)
                    .clickable { d.sureAc(son, d.a.kuranSonAyet) }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bookmark, null, tint = ALTIN)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Kaldığın yerden devam et", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                        Text("${s?.ad ?: ""} Sûresi · ${d.a.kuranSonAyet}. ayet", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White)
                }
            }
            if (ara.isEmpty()) item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(36 to "Yâsîn", 67 to "Mülk", 18 to "Kehf", 55 to "Rahmân", 56 to "Vâkıa").forEach { (n, ad) ->
                        AssistChip({ d.sureAc(n, 1) }, label = { Text(ad) })
                    }
                }
            }
            item {
                OutlinedTextField(ara, { ara = it }, Modifier.fillMaxWidth(), placeholder = { Text("Sûre ara (ad ya da numara)") },
                    singleLine = true, leadingIcon = { Icon(Icons.Rounded.Search, null) })
            }
            items(liste, key = { it.n }) { s ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
                    .clickable { d.sureAc(s.n, 1) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Text("${s.n}", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${s.ad} Sûresi", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Soluk("${s.ayet} ayet", boyut = 13)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Soluk("Arapça metin: Tanzil Projesi (tanzil.net) · Meal: Diyanet Vakfı", Modifier.padding(vertical = 8.dp), 12) }
        }
    }
}

/* ---------- hatim takibi ---------- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HatimKarti(d: UygulamaDurum) {
    val a = d.a
    val okunan = Hatim.toplamOkunan(a.okunan)
    val oran = okunan.toFloat() / TOPLAM_AYET
    var hedefAcik by remember { mutableStateOf(false) }
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoStories, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (a.hatimSayisi > 0) "Hatim (${a.hatimSayisi + 1}.)" else "Hatim", fontWeight = FontWeight.Bold)
                Soluk("$okunan / $TOPLAM_AYET ayet · %${(oran * 1000).toInt() / 10.0}".replace('.', ','))
            }
            TextButton({ hedefAcik = !hedefAcik }) { Text("Hedef") }
        }
        LinearProgressIndicator(progress = { oran }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape))
        val bugun = d.bugunOkunan
        if (a.gunlukHedef > 0) {
            val tamam = bugun >= a.gunlukHedef
            Text(if (tamam) "✓ Bugünkü hedefini tamamladın ($bugun ayet)" else "Bugün $bugun / ${a.gunlukHedef} ayet",
                color = if (tamam) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        } else if (bugun > 0) Soluk("Bugün $bugun ayet okudun")
        if (hedefAcik) {
            Text("Günlük hedef", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Yok", 20 to "20 ayet", 50 to "50 ayet", 100 to "100 ayet", 208 to "1 cüz (~208)").forEach { (h, ad) ->
                    FilterChip(a.gunlukHedef == h, { d.hedefDegis(h) }, label = { Text(ad) })
                }
            }
            Soluk("İlerleme, okurken ekranda geçtiğin ayetlere göre kendiliğinden kaydedilir. 30 günde hatim için günde yaklaşık 208 ayet (1 cüz).", boyut = 12)
            TextButton({ d.hatimSifirla() }) { Text("Hatmi baştan başlat") }
        }
    }
}

/* ---------- cüzler ---------- */
@Composable
fun CuzlerListesi(d: UygulamaDurum, sureler: List<Sure>) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(30) { i ->
            val (s, a) = CUZLER[i]
            val (oku, top) = remember(d.a.okunan, sureler) { Hatim.cuzIlerleme(i + 1, d.a.okunan, sureler) }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
                .clickable { d.sureAc(s, a) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(if (oku >= top) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = if (oku >= top) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("${i + 1}. Cüz", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Soluk("${sureler.getOrNull(s - 1)?.ad ?: ""} ${a}. ayetten başlar", boyut = 13)
                    if (oku > 0) LinearProgressIndicator(progress = { oku.toFloat() / top }, Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp).clip(CircleShape))
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/* ---------- Kur'an'da kelime arama ---------- */
@OptIn(FlowPreview::class)
@Composable
fun KuranAramaBolumu(d: UygulamaDurum, sureler: List<Sure>) {
    var sorgu by remember { mutableStateOf("") }
    var sonuc by remember { mutableStateOf<List<KuranArama.Sonuc>?>(null) }
    var araniyor by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        snapshotFlow { sorgu }.debounce(500).collect { q ->
            if (q.trim().length < 2) { sonuc = null; return@collect }
            araniyor = true; sonuc = KuranArama.ara(q); araniyor = false
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(sorgu, { sorgu = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Kelime ara (ör. sabır, rahmet, صبر)") }, leadingIcon = { Icon(Icons.Rounded.Search, null) })
        Spacer(Modifier.height(8.dp))
        when {
            araniyor -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            sonuc == null -> Soluk("Türkçe mealde ya da Arapça metinde arar. Arapçada harekeler yok sayılır.")
            sonuc!!.isEmpty() -> Soluk("Sonuç bulunamadı.")
            else -> {
                Soluk("${sonuc!!.size}${if (sonuc!!.size >= 150) "+" else ""} ayet bulundu", boyut = 12)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(sonuc!!, key = { "${it.s}:${it.a}" }) { r ->
                        Kart(Modifier.clickable { d.sureAc(r.s, r.a) }) {
                            Text("${sureler.getOrNull(r.s - 1)?.ad ?: r.s} ${r.a}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            Text(r.tr, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4)
                        }
                    }
                }
            }
        }
    }
}

/* ---------- Kur'an: sure okuma ---------- */
@OptIn(FlowPreview::class)
@Composable
fun SureEkrani(d: UygulamaDurum, n: Int, baslangic: Int) {
    var sureler by remember { mutableStateOf<List<Sure>>(emptyList()) }
    var icerik by remember(n) { mutableStateOf<SureIcerik?>(null) }
    var besmele by remember { mutableStateOf("") }
    LaunchedEffect(n) {
        sureler = KuranVeri.sureler()
        besmele = KuranVeri.sure(1).a[0][0]
        icerik = KuranVeri.sure(n)
    }
    val sure = sureler.getOrNull(n - 1)
    val baslikVar = n != 1 && n != 9
    val ust = if (baslikVar) 1 else 0
    val durum = rememberLazyListState()
    // Kaldığı yere git
    LaunchedEffect(icerik) { if (icerik != null && baslangic > 1) durum.scrollToItem((baslangic - 1 + ust).coerceAtLeast(0)) }
    // Okuma yerini kaydet (kaydırma durunca)
    LaunchedEffect(icerik) {
        if (icerik == null) return@LaunchedEffect
        snapshotFlow { durum.firstVisibleItemIndex }.debounce(800).collect { i -> d.kuranSonKaydet(n, (i - ust + 1).coerceIn(1, icerik!!.a.size)) }
    }
    val a = d.a
    var dinleMenu by remember { mutableStateOf(false) }
    // Dinlenen ayet ekranda kalsın
    val dinlenen = d.dinlenen
    LaunchedEffect(dinlenen) { if (dinlenen != null && dinlenen.first == n) durum.animateScrollToItem((dinlenen.second - 1 + ust).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize()) {
        Ust(if (sure != null) "${sure.ad} Sûresi" else "", { d.dinlemeDur(); d.ekran = Ekran.Ana }) {
            Box {
                IconButton({ if (d.dinlemeModu != null) d.dinlemeDur() else dinleMenu = true }) {
                    Icon(if (d.dinlemeModu != null) Icons.Rounded.StopCircle else Icons.Rounded.Headphones, if (d.dinlemeModu != null) "Dinlemeyi durdur" else "Dinle")
                }
                DropdownMenu(dinleMenu, { dinleMenu = false }) {
                    val ic = icerik
                    val bas = (durum.firstVisibleItemIndex - ust + 1).coerceAtLeast(1)
                    DropdownMenuItem({ Text("Arapça dinle (hafız)") }, { dinleMenu = false; if (ic != null) d.dinle("hafiz", n, bas, ic) },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, null) })
                    DropdownMenuItem({ Text("Arapça + meal") }, { dinleMenu = false; if (ic != null) d.dinle("ikisi", n, bas, ic) },
                        leadingIcon = { Icon(Icons.Rounded.Headphones, null) })
                    DropdownMenuItem({ Text("Sadece meal") }, { dinleMenu = false; if (ic != null) d.dinle("meal", n, bas, ic) },
                        leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, null) })
                    HorizontalDivider()
                    DropdownMenuItem({ Text("Hafız: ${TilavetKaynagi.hafiz(a.hafiz).ad}") }, { d.hafizDegis() }, leadingIcon = { Icon(Icons.Rounded.Person, null) })
                }
            }
            IconButton({ d.arapcaBoyut(-2) }) { Icon(Icons.Rounded.TextDecrease, "Yazıyı küçült") }
            IconButton({ d.arapcaBoyut(2) }) { Icon(Icons.Rounded.TextIncrease, "Yazıyı büyüt") }
            IconButton({ d.mealDegis() }) { Icon(if (a.mealGoster) Icons.Rounded.Translate else Icons.Rounded.GTranslate, if (a.mealGoster) "Meali gizle" else "Meali göster") }
        }
        if (d.dinlemeModu != null && dinlenen != null) {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(10.dp))
                Text("${when (d.dinlemeModu) { "meal" -> "Meal"; "ikisi" -> "Arapça + meal"; else -> TilavetKaynagi.hafiz(a.hafiz).ad }} · ${dinlenen.second}. ayet", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold)
                TextButton({ d.dinlemeDur() }) { Text("Durdur") }
            }
        }
        val ic = icerik
        if (ic == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return@Column }
        LazyColumn(Modifier.fillMaxSize(), state = durum, contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (baslikVar) item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(YESIL_GECIS).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(besmele, color = Color.White, fontSize = (a.arapcaBoyut + 2).sp, textAlign = TextAlign.Center,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl))
                    if (a.mealGoster) Text("Rahman ve Rahim olan Allah'ın adıyla", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
            }
            itemsIndexed(ic.a) { i, (ar, tr) ->
                val okunuyor = dinlenen == (n to i + 1)
                Kart(if (okunuyor) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp)) else Modifier) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (okunuyor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = if (okunuyor) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        // Cüz başı işareti
                        CUZLER.indexOfFirst { it == (n to i + 1) }.takeIf { it >= 0 }?.let { c ->
                            Spacer(Modifier.width(8.dp)); Text("${c + 1}. Cüz", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ALTIN)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton({ if (okunuyor) d.dinlemeDur() else d.dinle(a.dinlemeTuru, n, i + 1, ic) }, Modifier.size(32.dp)) {
                            Icon(if (okunuyor) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, if (okunuyor) "Durdur" else "Bu ayetten dinle", Modifier.size(20.dp))
                        }
                        if (a.kuranSonSure == n && a.kuranSonAyet == i + 1) Icon(Icons.Rounded.Bookmark, "Kaldığın yer", tint = ALTIN, modifier = Modifier.size(18.dp))
                    }
                    Arapca(ar, a.arapcaBoyut)
                    if (a.mealGoster) Text(tr, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (n > 1) OutlinedButton({ d.sureAc(n - 1, 1) }) { Text("‹ ${sureler.getOrNull(n - 2)?.ad ?: ""}") } else Spacer(Modifier)
                    if (n < 114) Button({ d.sureAc(n + 1, 1) }) { Text("${sureler.getOrNull(n)?.ad ?: ""} ›") }
                }
            }
        }
    }
}

/* ---------- Dualar ---------- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualarEkrani(d: UygulamaDurum) {
    var dualar by remember { mutableStateOf<List<Dua>>(emptyList()) }
    LaunchedEffect(Unit) { dualar = KuranVeri.dualar() }
    var kat by remember { mutableStateOf("Tümü") }
    var acik by remember { mutableStateOf<String?>(null) }
    val kategoriler = remember(dualar) { listOf("Tümü") + dualar.map { it.kat }.distinct() }
    val liste = if (kat == "Tümü") dualar else dualar.filter { it.kat == kat }
    Column(Modifier.fillMaxSize()) {
        Ust("Dualar")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kategoriler.forEach { k -> FilterChip(kat == k, { kat = k }, label = { Text(k) }) }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(liste, key = { it.ad }) { du ->
                val buAcik = acik == du.ad
                Kart(Modifier.clickable { acik = if (buAcik) null else du.ad }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(du.ad, fontWeight = FontWeight.Bold, fontSize = 16.sp); Soluk(du.kat, boyut = 12) }
                        Icon(if (buAcik) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AnimatedVisibility(buAcik) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Arapca(du.ar, d.a.arapcaBoyut)
                            if (du.okunus.isNotBlank()) {
                                Text("Okunuşu", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                Text(du.okunus, fontSize = 15.sp, lineHeight = 22.sp)
                            }
                            Text("Anlamı", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            Text(du.anlam, fontSize = 15.sp, lineHeight = 22.sp)
                            if (du.kaynak.isNotEmpty()) Soluk("Kaynak: ${du.kaynak}", boyut = 12)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (du.sure != null) Button({ d.duaDinle(du.sure, du.ayet ?: 1) }) {
                                    Icon(Icons.Rounded.GraphicEq, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Arapçasını dinle")
                                }
                                val yerel = d.a.mealYerel && Seslendir.hazir()
                                if (yerel || du.sure != null) OutlinedButton({
                                    if (yerel) { d.dinlemeDur(); Oynatici.dur(); Seslendir.konus(listOf("dua" to du.anlam), d.a.sesHizi) }
                                    else d.duaMealDinle(du.sure!!, du.ayet ?: 1)
                                }) {
                                    Icon(Icons.Rounded.RecordVoiceOver, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Anlamını dinle")
                                }
                                if (du.sure != null) OutlinedButton({ d.sureAc(du.sure, du.ayet ?: 1) }) { Text("Kur'an'da aç") }
                            }
                        }
                    }
                }
            }
            item { Soluk("Okunuşlar Türkçe harflerle yaklaşık olarak verilmiştir; doğru telaffuz için Arapçasından ya da bir hocadan öğrenilmesi önerilir.", Modifier.padding(vertical = 8.dp), 12) }
        }
    }
}

/* ---------- Diğer: imsakiye, tesbih, esmâ, kaynaklar ---------- */
@Composable
fun DigerEkrani(d: UygulamaDurum) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        Ust("Diğer") { IconButton({ d.ekran = Ekran.Ayarlar }) { Icon(Icons.Rounded.Settings, "Ayarlar") } }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(Sekme.DiniGunler, Icons.Rounded.Celebration, "Kandiller, bayramlar, Ramazan ve Kadir Gecesi"),
                Triple(Sekme.Kaza, Icons.Rounded.TaskAlt, "Kaza namazı borcunu say ve düş"),
                Triple(Sekme.Imsakiye, Icons.Rounded.CalendarMonth, "Aylık vakit tablosu, imsak ve iftar"),
                Triple(Sekme.Tesbih, Icons.Rounded.TouchApp, "Dokunarak zikir say"),
                Triple(Sekme.Esma, Icons.Rounded.AutoStories, "Allah'ın 99 ismi ve anlamları"),
            ).forEach { (s, ikon, aciklama) ->
                Kart(Modifier.clickable { d.sekme = s }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ikon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(if (s == Sekme.Esma) "Esmâ-ül Hüsnâ" else s.ad, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Soluk(aciklama) }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Kart {
                Text("Kaynaklar", fontWeight = FontWeight.SemiBold)
                Soluk("Kur'an-ı Kerim Arapça metni: Tanzil Projesi, Creative Commons Attribution 3.0. Metin değiştirilmeden kullanılmıştır.", boyut = 13)
                Text("tanzil.net", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://tanzil.net") })
                Soluk("Hafız sesleri (Arapça tilavet): EveryAyah.com — internetten çalınır.", boyut = 13)
                Text("everyayah.com", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://everyayah.com") })
                Soluk("Kur'an meali: Diyanet Vakfı meali (Tanzil.net üzerinden). Sesli meal: Diyanet Vakfı meali kaydı, AlQuran Cloud / Islamic Network — internetten çalınır.", boyut = 13)
                Text("alquran.cloud", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://alquran.cloud") })
                Soluk("Dualar: Kur'an'dan alınan dualarda Arapça metin Tanzil, meal Diyanet İşleri mealidir; diğer dualardaki anlamlar sade Türkçe ile hazırlanmıştır.", boyut = 13)
                Soluk("Ezan: \"Beautiful adhan\" — Adam-synagda, Wikimedia Commons, CC0 (kamu malı). Kısa ezan bu kaydın ilk bölümüdür.", boyut = 13)
                Soluk("Sabah ezanı: Besim Azemi, Islamic Center Malmö (2012), Wikimedia Commons, CC BY 3.0. Değişiklik: yalnız ses alındı, ses seviyesi eşitlendi, kısa sürümü kesildi.", boyut = 13)
                Text("creativecommons.org/licenses/by/3.0", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.clickable { uri.openUri("https://creativecommons.org/licenses/by/3.0/") })
            }
        }
    }
}
