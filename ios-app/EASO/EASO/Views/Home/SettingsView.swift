import SwiftUI
import FirebaseAuth

struct SettingsView: View {
    let profile: ClientProfile?
    let onSignOut: () -> Void

    @Environment(\.dismiss) var dismiss
    @State private var showChangePassword = false
    @State private var currentPassword = ""
    @State private var newPassword = ""
    @State private var passwordMessage: String?
    @State private var isChanging = false

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 20) {
                // Account info
                VStack(alignment: .leading, spacing: 4) {
                    Text(profile?.name ?? "")
                        .font(.title3.bold())
                        .foregroundColor(.white)
                    Text(profile?.email ?? "")
                        .font(.subheadline)
                        .foregroundColor(.gray)
                }

                Divider().background(Color.gray.opacity(0.3))

                // Change Password
                Button { showChangePassword = true } label: {
                    HStack {
                        Image(systemName: "key.fill")
                        Text("Change Password")
                    }
                    .foregroundColor(.white)
                }

                // Sign Out
                Button {
                    dismiss()
                    onSignOut()
                } label: {
                    HStack {
                        Image(systemName: "rectangle.portrait.and.arrow.right")
                        Text("Sign Out")
                    }
                    .foregroundColor(.red)
                }

                Spacer()

                // Version
                if let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String {
                    Text("v\(version)")
                        .font(.caption)
                        .foregroundColor(.gray)
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color("Surface"))
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Done") { dismiss() }
                        .foregroundColor(Color("Accent"))
                }
            }
            .alert("Change Password", isPresented: $showChangePassword) {
                SecureField("Current Password", text: $currentPassword)
                SecureField("New Password", text: $newPassword)
                Button("Change") { changePassword() }
                Button("Cancel", role: .cancel) {
                    currentPassword = ""
                    newPassword = ""
                }
            }
            .alert("Password", isPresented: .constant(passwordMessage != nil)) {
                Button("OK") { passwordMessage = nil }
            } message: {
                Text(passwordMessage ?? "")
            }
        }
    }

    private func changePassword() {
        guard !currentPassword.isEmpty, !newPassword.isEmpty else {
            passwordMessage = "Both fields are required"
            return
        }
        guard newPassword.count >= 6 else {
            passwordMessage = "New password must be at least 6 characters"
            return
        }

        guard let user = Auth.auth().currentUser, let email = user.email else { return }
        let cred = EmailAuthProvider.credential(withEmail: email, password: currentPassword)

        user.reauthenticate(with: cred) { _, error in
            if let _ = error {
                passwordMessage = "Wrong current password"
                currentPassword = ""
                newPassword = ""
                return
            }
            user.updatePassword(to: newPassword) { error in
                if let _ = error {
                    passwordMessage = "Failed to change password"
                } else {
                    passwordMessage = "Password changed!"
                }
                currentPassword = ""
                newPassword = ""
            }
        }
    }
}
