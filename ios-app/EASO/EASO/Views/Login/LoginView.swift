import SwiftUI
import FirebaseAuth

struct LoginView: View {
    let onLogin: () -> Void

    @State private var email = ""
    @State private var password = ""
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var showResetAlert = false
    @State private var resetSent = false

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Spacer().frame(height: 80)

                // Logo
                Image(systemName: "bolt.fill")
                    .font(.system(size: 48))
                    .foregroundColor(Color("Accent"))

                Text("EASO")
                    .font(.system(size: 28, weight: .bold))
                    .foregroundColor(.white)

                Text("Sign in to your account")
                    .font(.subheadline)
                    .foregroundColor(.gray)

                Spacer().frame(height: 20)

                // Email
                TextField("Email", text: $email)
                    .textFieldStyle(EasoTextFieldStyle())
                    .textContentType(.emailAddress)
                    .autocapitalization(.none)
                    .keyboardType(.emailAddress)

                // Password
                SecureField("Password", text: $password)
                    .textFieldStyle(EasoTextFieldStyle())
                    .textContentType(.password)

                // Error
                if let error = errorMessage {
                    Text(error)
                        .font(.footnote)
                        .foregroundColor(.red)
                        .multilineTextAlignment(.center)
                }

                // Sign In Button
                Button(action: signIn) {
                    if isLoading {
                        ProgressView()
                            .tint(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                    } else {
                        Text("Sign In")
                            .fontWeight(.semibold)
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                    }
                }
                .background(Color("Accent"))
                .cornerRadius(12)
                .disabled(isLoading)

                // Forgot Password
                Button("Forgot Password?") {
                    if email.isEmpty {
                        errorMessage = "Enter your email first"
                    } else {
                        showResetAlert = true
                    }
                }
                .font(.subheadline)
                .foregroundColor(Color("Accent"))

                Spacer()
            }
            .padding(.horizontal, 32)
        }
        .background(Color("Background"))
        .alert("Reset Password", isPresented: $showResetAlert) {
            Button("Send") { resetPassword() }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Send password reset email to \(email)?")
        }
        .alert("Email Sent", isPresented: $resetSent) {
            Button("OK") {}
        } message: {
            Text("Check your inbox for the reset link.")
        }
    }

    private func signIn() {
        guard !email.isEmpty else { errorMessage = "Email is required"; return }
        guard !password.isEmpty else { errorMessage = "Password is required"; return }

        isLoading = true
        errorMessage = nil

        Auth.auth().signIn(withEmail: email, password: password) { result, error in
            if let error = error {
                isLoading = false
                errorMessage = mapFirebaseError(error)
                return
            }

            Task {
                let device = DeviceService.shared
                let apiResult = await ApiService.shared.login(
                    deviceId: device.deviceId,
                    deviceInfo: device.deviceInfo
                )
                await MainActor.run {
                    isLoading = false
                    if apiResult.ok {
                        onLogin()
                    } else {
                        errorMessage = ApiService.friendlyError(apiResult.errorCode)
                    }
                }
            }
        }
    }

    private func resetPassword() {
        Auth.auth().sendPasswordReset(withEmail: email) { error in
            if error == nil {
                resetSent = true
            } else {
                errorMessage = "Failed to send reset email"
            }
        }
    }

    private func mapFirebaseError(_ error: Error) -> String {
        let msg = error.localizedDescription
        if msg.contains("INVALID_LOGIN_CREDENTIALS") || msg.contains("invalid") {
            return "Invalid email or password"
        } else if msg.contains("disabled") {
            return "Account is disabled"
        } else if msg.contains("too-many-requests") {
            return "Too many attempts. Try again later"
        } else if msg.contains("network") {
            return "No internet connection"
        }
        return "Login failed"
    }
}
