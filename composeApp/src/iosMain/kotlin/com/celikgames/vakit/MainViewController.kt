package com.celikgames.vakit

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSProcessInfo

/** iOS giriş noktası (iosApp/Sources/VakitApp.swift) */
fun MainViewController(kopru: IosKopru?) = ComposeUIViewController {
    IosAyar.kopru = kopru
    val durum = remember { gosterimHazirla(); bildirimTemsilcisiKur(); UygulamaDurum() }
    LaunchedEffect(Unit) {
        Bildirimler.durumuOku { durum.yenile() }
        when (val e = ortam("VAKIT_EKRAN")) {
            null -> {}
            "ayarlar" -> durum.ekran = Ekran.Ayarlar
            "sure" -> durum.sureAc(36, 1)
            else -> Sekme.entries.firstOrNull { it.name.equals(e, true) }?.let { durum.sekme = it }
        }
    }
    App(durum)
}

/** Uygulama öne gelince (Swift çağırır): izinler ve bildirimler yenilenir */
fun oneGeldi(d: UygulamaDurum?) { Bildirimler.durumuOku { d?.yenile() ?: Takvim.bildirimleriKur() } }

private fun ortam(ad: String): String? = NSProcessInfo.processInfo.environment[ad] as? String

/** Gösterim modu (yalnız CI simülatörü): örnek konum İstanbul, tema */
private fun gosterimHazirla() {
    if (ortam("VAKIT_GOSTERIM") != "1") return
    Takvim.ayarlariYaz(Ayarlar(konum = ILLER.first { it.ad == "İstanbul" }, bildirim = listOf(false, false, true, true, true, true),
        tema = ortam("VAKIT_TEMA") ?: "", tesbih = 21, tesbihToplam = 1254))
}
