import UIKit
import AppTrackingTransparency
import GoogleMobileAds
import ComposeApp

/// Kotlin'in IosKopru arayüzünün iPhone karşılığı: Google Mobile Ads (yalnız alt şerit).
final class Kopru: NSObject, IosKopru {
    static let paylasilan = Kopru()
    // AdMob "Vakit iOS" şerit birimi; Debug derlemesinde Google'ın test birimi
    #if DEBUG
    private let seritBirimi = "ca-app-pub-3940256099942544/2435281174"
    #else
    private let seritBirimi = "ca-app-pub-6396011409934303/7143337190"
    #endif
    private var basladi = false
    static let gosterim = ProcessInfo.processInfo.environment["VAKIT_GOSTERIM"] == "1"

    func reklamlariBaslat() {
        guard !basladi, !Kopru.gosterim else { return }
        basladi = true
        ATTrackingManager.requestTrackingAuthorization { _ in
            DispatchQueue.main.async { GADMobileAds.sharedInstance().start(completionHandler: nil) }
        }
    }
    func seritGorunum() -> UIView {
        if Kopru.gosterim { return UIView() }
        let b = GADBannerView(adSize: GADCurrentOrientationAnchoredAdaptiveBannerAdSizeWithWidth(UIScreen.main.bounds.width))
        b.adUnitID = seritBirimi
        let sahne = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        b.rootViewController = sahne?.windows.first(where: { $0.isKeyWindow })?.rootViewController
        b.load(GADRequest())
        return b
    }
}