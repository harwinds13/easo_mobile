import SwiftUI
import FirebaseCore

@main
struct EASOApp: App {
    init() {
        FirebaseApp.configure()
    }

    var body: some Scene {
        WindowGroup {
            AuthGateView()
        }
    }
}
