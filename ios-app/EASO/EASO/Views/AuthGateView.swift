import SwiftUI
import FirebaseAuth

struct AuthGateView: View {
    @State private var isLoggedIn = Auth.auth().currentUser != nil

    var body: some View {
        Group {
            if isLoggedIn {
                HomeView(onSignOut: { isLoggedIn = false })
            } else {
                LoginView(onLogin: { isLoggedIn = true })
            }
        }
        .onAppear {
            Auth.auth().addStateDidChangeListener { _, user in
                isLoggedIn = user != nil
            }
        }
    }
}
