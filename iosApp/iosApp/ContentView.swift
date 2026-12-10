import UIKit
import SwiftUI
import ComposeApp

/// Wraps the KMP Compose UI in a UIViewControllerRepresentable.
///
/// The providers are forwarded
/// directly to `mainViewController(...)` so that the Koin graph is fully configured
/// before the first composition.
struct ComposeView: UIViewControllerRepresentable {
    let mixpanelProvider: any MixpanelProvider
    let youtubePlayerProvider: any YoutubePlayerProvider
    let googleSignInProvider: any GoogleSignInProvider
    let appleSignInProvider: any AppleSignInProvider
    let storeReviewProvider: any StoreReviewProvider

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.mainViewController(
            mixpanelProvider: mixpanelProvider,
            youtubePlayerProvider: youtubePlayerProvider,
            googleSignInProvider: googleSignInProvider,
            appleSignInProvider: appleSignInProvider,
            storeReviewProvider: storeReviewProvider
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    let mixpanelProvider: any MixpanelProvider
    let youtubePlayerProvider: any YoutubePlayerProvider
    let googleSignInProvider: any GoogleSignInProvider
    let appleSignInProvider: any AppleSignInProvider
    let storeReviewProvider: any StoreReviewProvider

    var body: some View {
        ComposeView(
            mixpanelProvider: mixpanelProvider,
            youtubePlayerProvider: youtubePlayerProvider,
            googleSignInProvider: googleSignInProvider,
            appleSignInProvider: appleSignInProvider,
            storeReviewProvider: storeReviewProvider
        )
        .ignoresSafeArea()
    }
}
