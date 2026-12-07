package com.easo.mobile.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.easo.mobile.databinding.ActivityLoginBinding
import com.easo.mobile.services.ApiService
import com.easo.mobile.services.DeviceService
import com.easo.mobile.services.SessionManager
import com.easo.mobile.ui.home.HomeActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val auth = FirebaseAuth.getInstance()
    private lateinit var api: ApiService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        api = ApiService(DeviceService.getDeviceId(this))

        // If already logged in, skip to home
        if (auth.currentUser != null) {
            goToHome()
            return
        }

        binding.signInBtn.setOnClickListener { signIn() }
        binding.forgotPasswordBtn.setOnClickListener { forgotPassword() }
    }

    private fun signIn() {
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()

        if (email.isEmpty()) {
            binding.emailLayout.error = "Email is required"
            return
        }
        if (password.isEmpty()) {
            binding.passwordLayout.error = "Password is required"
            return
        }

        binding.emailLayout.error = null
        binding.passwordLayout.error = null
        setLoading(true)

        lifecycleScope.launch {
            try {
                // Firebase Auth sign in
                auth.signInWithEmailAndPassword(email, password).await()

                // Register device with backend
                val deviceId = DeviceService.getDeviceId(this@LoginActivity)
                val deviceInfo = DeviceService.getDeviceInfo()
                val result = api.login(deviceId, deviceInfo)

                if (result.ok) {
                    goToHome()
                } else {
                    setLoading(false)
                    showError(SessionManager.friendlyError(result.errorCode, "Login failed"))
                }
            } catch (e: Exception) {
                setLoading(false)
                showError(mapFirebaseError(e))
            }
        }
    }

    private fun forgotPassword() {
        val email = binding.emailInput.text.toString().trim()
        if (email.isEmpty()) {
            binding.emailLayout.error = "Enter your email first"
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage("Send password reset email to $email?")
            .setPositiveButton("Send") { _, _ ->
                lifecycleScope.launch {
                    try {
                        auth.sendPasswordResetEmail(email).await()
                        Toast.makeText(this@LoginActivity, "Reset email sent!", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@LoginActivity, "Failed to send reset email", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun goToHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        binding.loadingSpinner.visibility = if (loading) View.VISIBLE else View.GONE
        binding.signInBtn.isEnabled = !loading
        binding.errorText.visibility = View.GONE
    }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    private fun mapFirebaseError(e: Exception): String {
        val msg = e.message ?: return "Login failed"
        return when {
            "INVALID_LOGIN_CREDENTIALS" in msg || "INVALID_EMAIL" in msg -> "Invalid email or password"
            "USER_DISABLED" in msg -> "Account is disabled"
            "TOO_MANY_REQUESTS" in msg -> "Too many attempts. Try again later"
            "NETWORK" in msg -> "No internet connection"
            else -> "Login failed"
        }
    }
}
