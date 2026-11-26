package com.celikgames.vakit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Kıble pusulası: kadran telefonun yönüne göre döner; yeşil ok Kâbe'yi gösterir. */
@Composable
fun KibleEkrani(d: UygulamaDurum) {
    val k = d.a.konum ?: return
    val kible = remember(k) { VakitHesap.kible(k.enlem, k.boylam).toFloat() }
    val uzaklik = remember(k) { VakitHesap.kabeUzaklik(k.enlem, k.boylam) }
    val pusulaVar = remember { Pusula.destekli() }
    var yon by remember { mutableStateOf<Float?>(null) }
    // Kadranın açısı: yön değişiminde en kısa yoldan dön (359° → 1° atlamasın)
    var birikim by remember { mutableFloatStateOf(0f) }
    DisposableEffect(k, d.oneGeldi) {
        if (pusulaVar) Pusula.baslat(k.enlem, k.boylam) { y ->
            yon = y
            birikim += ((-y - birikim) % 360f + 540f) % 360f - 180f
        }
        onDispose { Pusula.durdur() }
    }
    val aci by animateFloatAsState(birikim, tween(220), label = "kadran")
    val sapma = yon?.let { ((kible - it) % 360f + 540f) % 360f - 180f }
    val dogru = sapma != null && abs(sapma) <= 4f
    var titredi by remember { mutableStateOf(false) }
    LaunchedEffect(dogru) { if (dogru && !titredi) { titret(false); titredi = true }; if (!dogru) titredi = false }

    val yesil = MaterialTheme.colorScheme.primary
    val cizgi = MaterialTheme.colorScheme.outline
    val yazi = MaterialTheme.colorScheme.onSurface
    val soluk = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Ust("Kıble")
        Spacer(Modifier.height(8.dp))
        Text(when {
            !pusulaVar -> "Bu telefonda pusula yok"
            yon == null -> "Pusula hazırlanıyor…"
            dogru -> "Kıble yönündesin"
            sapma!! > 0 -> "Sağa dön (${sapma.toInt()}°)"
            else -> "Sola dön (${(-sapma!!).toInt()}°)"
        }, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (dogru) yesil else yazi)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(28.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2; val m = Offset(size.width / 2, size.height / 2)
                rotate(aci, m) {
                    drawCircle(cizgi, r, m, style = Stroke(3.dp.toPx()))
                    for (i in 0 until 72) {
                        val a = Math.toRadiansF(i * 5f)
                        val uzun = i % 18 == 0; val orta = i % 6 == 0
                        val ic = r - (if (uzun) 22.dp else if (orta) 14.dp else 8.dp).toPx()
                        drawLine(if (uzun) yazi else cizgi, Offset(m.x + ic * sin(a), m.y - ic * cos(a)), Offset(m.x + r * sin(a), m.y - r * cos(a)), strokeWidth = (if (uzun) 3.dp else 1.5.dp).toPx())
                    }
                    // Kuzey işareti (kırmızı üçgen)
                    val n = Path().apply { moveTo(m.x, m.y - r + 26.dp.toPx()); lineTo(m.x - 9.dp.toPx(), m.y - r + 44.dp.toPx()); lineTo(m.x + 9.dp.toPx(), m.y - r + 44.dp.toPx()); close() }
                    drawPath(n, Color(0xFFD64545))
                    // Kıble oku
                    rotate(kible, m) {
                        val ok = Path().apply {
                            moveTo(m.x, m.y - r * 0.78f); lineTo(m.x - 16.dp.toPx(), m.y - r * 0.50f); lineTo(m.x - 5.dp.toPx(), m.y - r * 0.52f)
                            lineTo(m.x - 5.dp.toPx(), m.y); lineTo(m.x + 5.dp.toPx(), m.y); lineTo(m.x + 5.dp.toPx(), m.y - r * 0.52f); lineTo(m.x + 16.dp.toPx(), m.y - r * 0.50f); close()
                        }
                        drawPath(ok, if (dogru) yesil else ALTIN)
                        // Kâbe simgesi
                        val ks = 22.dp.toPx()
                        drawRect(Color(0xFF1B1B1B), Offset(m.x - ks / 2, m.y - r * 0.92f - ks / 2), Size(ks, ks))
                        drawRect(ALTIN, Offset(m.x - ks / 2, m.y - r * 0.92f - ks / 2 + ks * 0.22f), Size(ks, ks * 0.14f))
                    }
                }
                // Telefonun baktığı yön (sabit üst çizgi)
                drawLine(if (dogru) yesil else soluk, Offset(m.x, m.y - r - 18.dp.toPx()), Offset(m.x, m.y - r + 4.dp.toPx()), strokeWidth = 5.dp.toPx())
                drawCircle(yazi, 6.dp.toPx(), m)
            }
        }
        Text("Kıble açısı: ${kible.toInt()}° (kuzeyden)", fontWeight = FontWeight.SemiBold)
        SolukOrta("Kâbe'ye uzaklık: ${binlik(uzaklik)} km · ${k.ad}", boyut = 13)
        Spacer(Modifier.height(10.dp))
        SolukOrta(if (pusulaVar) "Telefonu yere paralel tut. Doğru sonuç için mıknatıs ve metal eşyalardan uzak dur; gerekirse telefonu havada 8 çizerek pusulayı ayarla."
              else "Telefonun pusula sensörü yok. Kuzeyi bulup okun gösterdiği açıya (${kible.toInt()}°) dön.",
            Modifier.padding(horizontal = 24.dp), 13)
    }
}

private object Math { fun toRadiansF(d: Float): Float = (d * kotlin.math.PI / 180.0).toFloat() }

fun binlik(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
private fun SolukOrta(m: String, modifier: Modifier = Modifier, boyut: Int = 13) =
    Text(m, modifier, fontSize = boyut.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, lineHeight = (boyut + 5).sp)
