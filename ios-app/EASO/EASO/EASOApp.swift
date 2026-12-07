import SwiftUI
import FirebaseCore
import Foundation

@main
struct EASOApp: App {
    init() {
        FirebaseApp.configure()
        ApiService.shared.deviceId = DeviceService.shared.deviceId
    }

    var body: some Scene {
        WindowGroup {
            AuthGateView()
        }
    }
}
