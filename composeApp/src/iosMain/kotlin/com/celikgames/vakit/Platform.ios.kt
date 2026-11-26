package com.celikgames.vakit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLHeading
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierIslamicUmmAlQura
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UIView
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Swift tarafındaki iPhone kütüphaneleri (Google Mobile Ads). Kopru.swift uygular. */
interface IosKopru {
    fun seritGorunum(): UIView
}
object IosAyar { var kopru: IosKopru? = null }

private fun anaIs(is_: () -> Unit) = dispatch_async(dispatch_get_main_queue()) { is_() }

actual object Depo {
    private val d get() = NSUserDefaults.standardUserDefaults
    actual fun oku(anahtar: String): String? = d.stringForKey("vakit.$anahtar")
    actual fun yaz(anahtar: String, deger: String?) { if (deger == null) d.removeObjectForKey("vakit.$anahtar") else d.setObject(deger, "vakit.$anahtar") }
}

actual fun titret(uzun: Boolean) {
    if (uzun) UINotificationFeedbackGenerator().notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    else UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
}

private val HICRI_AYLAR = listOf("Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce")

actual fun hicriTarih(ms: Long): String {
    val tk = NSCalendar(calendarIdentifier = NSCalendarIdentifierIslamicUmmAlQura) ?: return ""
    val c = tk.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, NSDate.dateWithTimeIntervalSince1970(ms / 1000.0))
    return "${c.day} ${HICRI_AYLAR.getOrElse(c.month.toInt() - 1) { "" }} ${c.year}"
}

/* ---------- konum ve pusula (tek CLLocationManager) ---------- */
@OptIn(ExperimentalForeignApi::class)
private object Yer {
    val lm = CLLocationManager()
    var konumBekleyen: ((Pair<Double, Double>?) -> Unit)? = null
    var yonDinle: ((Float) -> Unit)? = null

    private val temsilci = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val l = didUpdateLocations.lastOrNull() as? CLLocation ?: return
            val s = l.coordinate.useContents { latitude to longitude }
            konumBekleyen?.let { konumBekleyen = null; it(s) }
        }
        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            konumBekleyen?.let { konumBekleyen = null; it(null) }
        }
        @ObjCSignatureOverride
        override fun locationManager(manager: CLLocationManager, didUpdateHeading: CLHeading) {
            val y = if (didUpdateHeading.trueHeading >= 0) didUpdateHeading.trueHeading else didUpdateHeading.magneticHeading
            yonDinle?.invoke(y.toFloat())
        }
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            val bekleyen = konumBekleyen ?: return
            when (manager.authorizationStatus) {
                kCLAuthorizationStatusAuthorizedWhenInUse, kCLAuthorizationStatusAuthorizedAlways -> manager.requestLocation()
                kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> { konumBekleyen = null; bekleyen(null) }
                else -> {}
            }
        }
    }
    init { lm.delegate = temsilci; lm.desiredAccuracy = kCLLocationAccuracyKilometer }
}

actual object KonumServisi {
    actual fun iste(sonuc: (Pair<Double, Double>?) -> Unit) {
        val m = Yer.lm
        Yer.konumBekleyen = { s -> anaIs { sonuc(s) } }
        when (m.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> m.requestWhenInUseAuthorization()
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> { Yer.konumBekleyen = null; sonuc(null) }
            else -> m.requestLocation()
        }
    }
}

actual object Pusula {
    actual fun destekli(): Boolean = CLLocationManager.headingAvailable()
    actual fun baslat(enlem: Double, boylam: Double, dinle: (Float) -> Unit) {
        Yer.yonDinle = dinle
        Yer.lm.headingFilter = 1.0
        Yer.lm.startUpdatingHeading()
    }
    actual fun durdur() { Yer.lm.stopUpdatingHeading(); Yer.yonDinle = null }
}

/* ---------- bildirimler (iOS en fazla 64 bekleyen bildirim) ---------- */
actual object Bildirimler {
    private val nc get() = UNUserNotificationCenter.currentNotificationCenter()
    private var izin = false

    /** Açılışta izin durumunu öğren (izinVar senkron olmalı) */
    fun durumuOku(sonra: () -> Unit = {}) {
        nc.getNotificationSettingsWithCompletionHandler { s ->
            izin = s?.authorizationStatus == UNAuthorizationStatusAuthorized || s?.authorizationStatus == UNAuthorizationStatusProvisional
            anaIs(sonra)
        }
    }

    actual fun izinVar(): Boolean = izin
    actual fun izinIste(sonuc: (Boolean) -> Unit) {
        nc.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge) { ok, _ ->
            izin = ok; anaIs { sonuc(ok) }
        }
    }
    actual fun kur(olaylar: List<BildirimOlay>) {
        nc.removeAllPendingNotificationRequests()
        val simdi = Takvim.simdiMs()
        olaylar.take(60).forEachIndexed { i, o ->
            val sn = (o.ms - simdi) / 1000.0
            if (sn <= 1) return@forEachIndexed
            val icerik = UNMutableNotificationContent().apply { setTitle(o.baslik); setBody(o.metin); setSound(UNNotificationSound.defaultSound) }
            val tetik = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(sn, false)
            nc.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("vakit-$i", icerik, tetik), null)
        }
    }
    actual fun tamZamanli(): Boolean = true
    actual fun tamZamanliAyarAc() {}
}

/** Gösterim modu (yalnız simülatör testi, CI): reklam alanı yer kaplamaz */
internal fun gosterimModu(): Boolean = NSProcessInfo.processInfo.environment["VAKIT_GOSTERIM"] == "1"

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ReklamSeridi() {
    val k = IosAyar.kopru ?: return
    if (gosterimModu()) return
    UIKitView(factory = { k.seritGorunum() }, modifier = Modifier.fillMaxWidth().height(50.dp))
}

actual fun pencereGuncelle() {}
