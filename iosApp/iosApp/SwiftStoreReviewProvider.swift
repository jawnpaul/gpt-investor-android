import ComposeApp
import StoreKit
import UIKit

final class SwiftStoreReviewProvider: NSObject, StoreReviewProvider {

    func requestReview() -> Bool {
        MainActor.assumeIsolated {
            let scene = UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .first { $0.activationState == .foregroundActive }
            guard let scene else { return false }
            AppStore.requestReview(in: scene)
            return true
        }
    }
}
