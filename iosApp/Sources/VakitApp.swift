import SwiftUI
import AppTrackingTransparency
import GoogleMobileAds
import UserNotifications
import ComposeApp

/// Uygulama açıkken gelen vakit bildirimi de ekranda görünsün
final class Temsilci: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification,
                                withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        completionHandler([.banner, .sound])
    }
}

@main
struct VakitApp: App {
    @UIApplicationDelegateAdaptor(Temsilci.self) var temsilci
    @Environment(\.scenePhase) private var evre

    var body: some Scene {
        WindowGroup {
            KotlinEkran().ignoresSafeArea()
                .onChange(of: evre) { yeni in
                    if yeni == .active {
                        Kopru.paylasilan.reklamlariBaslat()
                        MainViewControllerKt.oneGeldi(d: nil)   // bildirimleri önümüzdeki 10 güne yeniden kur
                    }
                }
        }
    }
}

struct KotlinEkran: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { MainViewControllerKt.MainViewController(kopru: Kopru.paylasilan) }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}