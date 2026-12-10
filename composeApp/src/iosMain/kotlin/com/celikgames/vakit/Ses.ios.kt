package com.celikgames.vakit

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.setActive
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesisVoiceGender
import platform.AVFAudio.AVSpeechSynthesisVoiceQuality
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeNotification
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/* ---------- oynatıcı: uygulama içi ses (ezan, zil) ve internetten tilavet ---------- */
@OptIn(ExperimentalForeignApi::class)
actual object Oynatici {
    private var yerelCalar: AVAudioPlayer? = null
    private var uzakCalar: AVPlayer? = null
    private var gozlem: Any? = null
    private var bittiCb: (() -> Unit)? = null

    private class YerelTemsilci : NSObject(), AVAudioPlayerDelegateProtocol {
        override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) {
            yerelCalar = null; val cb = bittiCb; bittiCb = null; cb?.invoke()
        }
    }
    private val temsilci = YerelTemsilci()

    private fun oturum() { runCatching { AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null); AVAudioSession.sharedInstance().setActive(true, null) } }

    actual fun yerel(ad: String, bitti: () -> Unit) {
        dur()
        val uzanti = if (ad.startsWith("ezan_")) "m4a" else "caf"
        val url = NSBundle.mainBundle.URLForResource(ad, uzanti) ?: run { bitti(); return }
        oturum()
        val p = AVAudioPlayer(contentsOfURL = url, error = null)
        p.delegate = temsilci
        yerelCalar = p; bittiCb = bitti
        if (!p.play()) { yerelCalar = null; bittiCb = null; bitti() }
    }

    actual fun uzak(url: String, bitti: (Boolean) -> Unit) {
        dur()
        val u = NSURL.URLWithString(url) ?: run { bitti(false); return }
        if (!url.startsWith("https://")) { bitti(false); return }
        oturum()
        val oge = AVPlayerItem(uRL = u)
        val p = AVPlayer(playerItem = oge)
        uzakCalar = p
        val m = NSNotificationCenter.defaultCenter
        val g1 = m.addObserverForName(AVPlayerItemDidPlayToEndTimeNotification, oge, NSOperationQueue.mainQueue) { _ -> temizle(); bitti(true) }
        val g2 = m.addObserverForName(AVPlayerItemFailedToPlayToEndTimeNotification, oge, NSOperationQueue.mainQueue) { _ -> temizle(); bitti(false) }
        gozlem = listOf(g1, g2)
        p.play()
    }

    private fun temizle() {
        (gozlem as? List<*>)?.forEach { it?.let { o -> NSNotificationCenter.defaultCenter.removeObserver(o) } }
        gozlem = null; uzakCalar?.pause(); uzakCalar = null
    }

    actual fun dur() {
        yerelCalar?.stop(); yerelCalar = null
        temizle()
        val cb = bittiCb; bittiCb = null; cb?.invoke()
    }
    actual fun caliyor(): Boolean = (yerelCalar?.isPlaying() ?: false) || uzakCalar != null
}

/* ---------- meal seslendirme: iPhone'un Türkçe sesi ---------- */
actual object Seslendir {
    private val sentez = AVSpeechSynthesizer()
    private val kimlikler = mutableMapOf<AVSpeechUtterance, String>()
    actual var olay: ((String, String) -> Unit)? = null
    actual var secili: String = ""

    /** Türkçe sesler: erkek ses ve "Gelişmiş/Üstün" kalite başta (indirilmişse) */
    private fun turkceSesler(): List<AVSpeechSynthesisVoice> =
        AVSpeechSynthesisVoice.speechVoices().filterIsInstance<AVSpeechSynthesisVoice>()
            .filter { it.language.startsWith("tr") }
            .sortedWith(compareByDescending<AVSpeechSynthesisVoice> { it.gender == AVSpeechSynthesisVoiceGender.AVSpeechSynthesisVoiceGenderMale }
                .thenByDescending { it.quality.value })

    actual fun sesler(): List<Pair<String, String>> = turkceSesler().map { v ->
        val kalite = when (v.quality) {
            AVSpeechSynthesisVoiceQuality.AVSpeechSynthesisVoiceQualityPremium -> " (Üstün)"
            AVSpeechSynthesisVoiceQuality.AVSpeechSynthesisVoiceQualityEnhanced -> " (Gelişmiş)"
            else -> ""
        }
        v.identifier to (v.name + kalite)
    }

    private val ses: AVSpeechSynthesisVoice?
        get() { val l = turkceSesler(); return l.firstOrNull { it.identifier == secili } ?: l.firstOrNull() ?: AVSpeechSynthesisVoice.voiceWithLanguage("tr-TR") }

    private class Temsilci : NSObject(), AVSpeechSynthesizerDelegateProtocol {
        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didStartSpeechUtterance: AVSpeechUtterance) {
            kimlikler[didStartSpeechUtterance]?.let { olay?.invoke("basla", it) }
        }
        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didFinishSpeechUtterance: AVSpeechUtterance) {
            kimlikler.remove(didFinishSpeechUtterance)?.let { olay?.invoke("bitti", it) }
        }
        @ObjCSignatureOverride
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didCancelSpeechUtterance: AVSpeechUtterance) {
            kimlikler.remove(didCancelSpeechUtterance)?.let { olay?.invoke("hata", it) }
        }
    }
    private val temsilci = Temsilci()
    init { sentez.delegate = temsilci }

    actual fun hazir(): Boolean = ses != null
    actual fun konus(parcalar: List<Pair<String, String>>, hiz: Double) {
        sus()
        val ses = ses
        parcalar.forEach { (id, metin) ->
            val u = AVSpeechUtterance.speechUtteranceWithString(metin.take(3000))
            u.voice = ses
            u.rate = (AVSpeechUtteranceDefaultSpeechRate * hiz.toFloat()).coerceIn(0.1f, 0.9f)
            kimlikler[u] = id
            sentez.speakUtterance(u)
        }
    }
    actual fun sus() {
        if (sentez.isSpeaking()) sentez.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        kimlikler.clear()
    }
}

/**
 * Bildirim temsilcisi: uygulama açıkken vakit girerse ya da kişi bildirime dokunursa ezanın TAMAMI okunur
 * (iPhone bildirim sesi en fazla 30 sn olduğundan bildirimde kısa ezan çalar).
 */
private class BildirimTemsilcisiSinif : NSObject(), UNUserNotificationCenterDelegateProtocol {
    private fun tamEzan(n: UNNotification): String? {
        val bilgi = n.request.content.userInfo
        val ses = bilgi["ses"] as? String ?: return null
        val vakit = (bilgi["vakit"] as? Number)?.toInt() ?: 0
        return when (ses) { "ezan" -> if (vakit == 0) "ezan_sabah" else "ezan_normal"; "sabah" -> "ezan_sabah"; else -> null }
    }
    override fun userNotificationCenter(center: UNUserNotificationCenter, willPresentNotification: UNNotification,
                                        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit) {
        val tam = tamEzan(willPresentNotification)
        if (tam != null) { Oynatici.yerel(tam); withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList) }
        else withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound)
    }
    override fun userNotificationCenter(center: UNUserNotificationCenter, didReceiveNotificationResponse: UNNotificationResponse,
                                        withCompletionHandler: () -> Unit) {
        tamEzan(didReceiveNotificationResponse.notification)?.let { Oynatici.yerel(it) }
        withCompletionHandler()
    }
}
private val BildirimTemsilcisi = BildirimTemsilcisiSinif()

/** Açılışta bir kez (MainViewController) */
fun bildirimTemsilcisiKur() { UNUserNotificationCenter.currentNotificationCenter().delegate = BildirimTemsilcisi }

actual val IPHONE: Boolean = true
