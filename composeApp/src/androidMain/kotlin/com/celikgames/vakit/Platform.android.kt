package com.celikgames.vakit

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import java.lang.ref.WeakReference

/** Uygulama bağlamı ve izin pencereleri (MainActivity atar). Arka planda (alarm, açılış) yalnız ctx kullanılır. */
@SuppressLint("StaticFieldLeak")
object AndroidBaglam {
    lateinit var ctx: Context
    var etkinlik = WeakReference<android.app.Activity>(null)
    var bildirimIzniIste: ((Boolean) -> Unit) -> Unit = { it(false) }
    var konumIzniIste: ((Boolean) -> Unit) -> Unit = { it(false) }
    fun kur(c: Context) { if (!::ctx.isInitialized) ctx = c.applicationContext }
}

private val ana = Handler(Looper.getMainLooper())

actual object Depo {
    private val sp get() = AndroidBaglam.ctx.getSharedPreferences("vakit", Context.MODE_PRIVATE)
    actual fun oku(anahtar: String): String? = sp.getString(anahtar, null)
    actual fun yaz(anahtar: String, deger: String?) { sp.edit().apply { if (deger == null) remove(anahtar) else putString(anahtar, deger) }.apply() }
}

actual fun titret(uzun: Boolean) {
    runCatching {
        val v = if (Build.VERSION.SDK_INT >= 31) (AndroidBaglam.ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") (AndroidBaglam.ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
        v.vibrate(if (uzun) VibrationEffect.createWaveform(longArrayOf(0, 120, 80, 120), -1) else VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

private val HICRI_AYLAR = listOf("Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce")

actual fun hicriTarih(ms: Long): String = runCatching {
    val c = android.icu.util.IslamicCalendar()
    c.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    c.timeInMillis = ms
    "${c.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${HICRI_AYLAR[c.get(android.icu.util.Calendar.MONTH)]} ${c.get(android.icu.util.Calendar.YEAR)}"
}.getOrDefault("")

/* ---------- konum ---------- */
actual object KonumServisi {
    private fun izinli() = AndroidBaglam.ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    actual fun iste(sonuc: (Pair<Double, Double>?) -> Unit) {
        if (!izinli()) { AndroidBaglam.konumIzniIste { ok -> if (ok) al(sonuc) else sonuc(null) }; return }
        al(sonuc)
    }

    @SuppressLint("MissingPermission")
    private fun al(sonuc: (Pair<Double, Double>?) -> Unit) {
        val lm = AndroidBaglam.ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var bitti = false
        fun ver(l: Location?) { if (bitti) return; bitti = true; ana.post { sonuc(l?.let { it.latitude to it.longitude }) } }
        val saglayici = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        val son = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (saglayici == null) { ver(son); return }
        // Taze konum gelmezse 15 sn sonra son bilinen konumla yetin
        ana.postDelayed({ ver(son) }, 15_000)
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) lm.getCurrentLocation(saglayici, null, AndroidBaglam.ctx.mainExecutor) { ver(it ?: son) }
            else @Suppress("DEPRECATION") lm.requestSingleUpdate(saglayici, { ver(it) }, Looper.getMainLooper())
        }.onFailure { ver(son) }
    }
}

/* ---------- pusula ---------- */
actual object Pusula {
    private var dinleyici: SensorEventListener? = null
    private val sm get() = AndroidBaglam.ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    actual fun destekli(): Boolean = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null || sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

    actual fun baslat(enlem: Double, boylam: Double, dinle: (Float) -> Unit) {
        durdur()
        val sapma = GeomagneticField(enlem.toFloat(), boylam.toFloat(), 0f, System.currentTimeMillis()).declination
        val rv = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val R = FloatArray(9); val o = FloatArray(3)
        var yumusak = Float.NaN
        val grav = FloatArray(3); val mag = FloatArray(3); var gVar = false; var mVar = false
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val tamam = if (e.sensor.type == Sensor.TYPE_ROTATION_VECTOR) { SensorManager.getRotationMatrixFromVector(R, e.values); true }
                else {
                    if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) { e.values.copyInto(grav); gVar = true } else { e.values.copyInto(mag); mVar = true }
                    gVar && mVar && SensorManager.getRotationMatrix(R, null, grav, mag)
                }
                if (!tamam) return
                SensorManager.getOrientation(R, o)
                val az = ((Math.toDegrees(o[0].toDouble()).toFloat() + sapma) + 360f) % 360f
                // sarsıntıyı yumuşat (açı farkı üzerinden)
                yumusak = if (yumusak.isNaN()) az else (yumusak + 0.25f * ((((az - yumusak) % 360f) + 540f) % 360f - 180f) + 360f) % 360f
                dinle(yumusak)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (rv != null) sm.registerListener(l, rv, SensorManager.SENSOR_DELAY_UI)
        else { sm.registerListener(l, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI); sm.registerListener(l, sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), SensorManager.SENSOR_DELAY_UI) }
        dinleyici = l
    }

    actual fun durdur() { dinleyici?.let { sm.unregisterListener(it) }; dinleyici = null }
}

/* ---------- bildirimler ---------- */
actual object Bildirimler {
    const val KANAL = "vakit"
    private const val EN_FAZLA = 24   // telefona kurulan alarm sayısı (her bildirimde yeniden doldurulur)
    private val ctx get() = AndroidBaglam.ctx
    private val am get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun kanalKur() {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(KANAL) == null)
            nm.createNotificationChannel(NotificationChannel(KANAL, "Vakit bildirimleri", NotificationManager.IMPORTANCE_HIGH).apply { description = "Namaz vakti girince ya da girmeden önce" })
    }

    actual fun izinVar(): Boolean = Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    actual fun izinIste(sonuc: (Boolean) -> Unit) { if (izinVar()) sonuc(true) else AndroidBaglam.bildirimIzniIste(sonuc) }

    private fun niyet(i: Int, o: BildirimOlay?): PendingIntent {
        val n = Intent(ctx, VakitAlarmi::class.java).setAction("com.celikgames.vakit.BILDIRIM.$i")
        if (o != null) n.putExtra("baslik", o.baslik).putExtra("metin", o.metin).putExtra("ms", o.ms)
        return PendingIntent.getBroadcast(ctx, i, n, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    actual fun kur(olaylar: List<BildirimOlay>) {
        kanalKur()
        val eski = Depo.oku("kurulan")?.toIntOrNull() ?: EN_FAZLA
        for (i in 0 until maxOf(eski, EN_FAZLA)) runCatching { am.cancel(niyet(i, null)) }
        val liste = olaylar.take(EN_FAZLA)
        liste.forEachIndexed { i, o ->
            runCatching {
                if (tamZamanli()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, o.ms, niyet(i, o))
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, o.ms, niyet(i, o))
            }
        }
        Depo.yaz("kurulan", liste.size.toString())
    }

    actual fun tamZamanli(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    actual fun tamZamanliAyarAc() {
        if (Build.VERSION.SDK_INT < 31) return
        runCatching {
            ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/* ---------- reklam ---------- */
object AdMob {
    // "Vakit" AdMob'da açılınca gerçek birim; şimdilik her iki derlemede Google'ın test birimi
    val SERIT = if (BuildConfig.REKLAM_TEST) "ca-app-pub-3940256099942544/9214589741" else "ca-app-pub-6396011409934303/8592150233"
}

@Composable
actual fun ReklamSeridi() {
    val genislik = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { c ->
            AdView(c).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(c, genislik))
                adUnitId = AdMob.SERIT
                runCatching { loadAd(AdRequest.Builder().build()) }
            }
        },
        onRelease = { it.destroy() },
    )
}

actual fun pencereGuncelle() = Pencere.hepsiniGuncelle(AndroidBaglam.ctx)
