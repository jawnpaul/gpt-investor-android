import StoreKit
import UIKit

@objc public class StoreReviewProvider: NSObject {

    @objc public static let shared = StoreReviewProvider()

    @available(iOS 16.0, *)
    @MainActor
    @objc public func requestReview() -> Bool {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        guard let scene else { return false }
        AppStore.requestReview(in: scene)
        return true
    }
}
