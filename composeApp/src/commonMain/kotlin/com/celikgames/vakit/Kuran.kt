package com.celikgames.vakit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
 * Meal: Diyanet İşleri (Tanzil.net üzerinden) — yalnız ticari olmayan kullanım: Vakit ücretsiz ve reklamsız kalmalı.
 * Veri: composeResources/files/kuran/NNN.json, files/dualar.json (icerik/kuran_hazirla.py üretir).
 */

@Serializable data class Sure(val n: Int, val ad: String, val ayet: Int)
@Serializable data class SureIcerik(val n: Int, val a: List<List<String>>)
@Serializable data class Dua(val ad: String, val kat: String, val ar: String, val okunus: String, val anlam: String, val kaynak: String = "")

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
    Column(Modifier.fillMaxSize()) {
        Ust("Kur'an-ı Kerim")
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            item { Soluk("Arapça metin: Tanzil Projesi (tanzil.net) · Meal: Diyanet İşleri", Modifier.padding(vertical = 8.dp), 12) }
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
    Column(Modifier.fillMaxSize()) {
        Ust(if (sure != null) "${sure.ad} Sûresi" else "", { d.ekran = Ekran.Ana }) {
            IconButton({ d.arapcaBoyut(-2) }) { Icon(Icons.Rounded.TextDecrease, "Yazıyı küçült") }
            IconButton({ d.arapcaBoyut(2) }) { Icon(Icons.Rounded.TextIncrease, "Yazıyı büyüt") }
            IconButton({ d.mealDegis() }) { Icon(if (a.mealGoster) Icons.Rounded.Translate else Icons.Rounded.GTranslate, if (a.mealGoster) "Meali gizle" else "Meali göster") }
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
                Kart {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.weight(1f))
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
                            Text("Okunuşu", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            Text(du.okunus, fontSize = 15.sp, lineHeight = 22.sp)
                            Text("Anlamı", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            Text(du.anlam, fontSize = 15.sp, lineHeight = 22.sp)
                            if (du.kaynak.isNotEmpty()) Soluk("Kaynak: ${du.kaynak}", boyut = 12)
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
                Soluk("Meal: Diyanet İşleri meali (Tanzil.net üzerinden). Dualardaki anlamlar sade Türkçe ile hazırlanmıştır.", boyut = 13)
            }
        }
    }
}
