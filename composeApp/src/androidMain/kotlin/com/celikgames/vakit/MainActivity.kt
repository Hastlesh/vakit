package com.celikgames.vakit

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.ads.MobileAds
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    private lateinit var durum: UygulamaDurum
    private var bildirimSonuc: ((Boolean) -> Unit)? = null
    private var konumSonuc: ((Boolean) -> Unit)? = null
    private val bildirimPenceresi = registerForActivityResult(ActivityResultContracts.RequestPermission()) { bildirimSonuc?.invoke(it); bildirimSonuc = null }
    private val konumPenceresi = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { s ->
        konumSonuc?.invoke(s.values.any { it }); konumSonuc = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidBaglam.kur(this)
        AndroidBaglam.etkinlik = WeakReference(this)
        AndroidBaglam.bildirimIzniIste = { s ->
            if (Build.VERSION.SDK_INT >= 33) { bildirimSonuc = s; bildirimPenceresi.launch(Manifest.permission.POST_NOTIFICATIONS) } else s(true)
        }
        AndroidBaglam.konumIzniIste = { s -> konumSonuc = s; konumPenceresi.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }
        Bildirimler.kanalKur()
        runCatching { MobileAds.initialize(this) {} }
        durum = UygulamaDurum()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!durum.geri()) { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
            }
        })
        setContent { App(durum) }
    }

    override fun onResume() { super.onResume(); AndroidBaglam.etkinlik = WeakReference(this); durum.yenile() }
    override fun onPause() { super.onPause(); Pusula.durdur() }
}
