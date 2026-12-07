package com.easo.mobile.ui.home

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.easo.mobile.Config
import com.easo.mobile.R
import com.easo.mobile.databinding.ActivityHomeBinding
import com.easo.mobile.models.ClientProfile
import com.easo.mobile.models.DayPreferences
import com.easo.mobile.services.*
import com.easo.mobile.ui.login.LoginActivity
import com.easo.mobile.ui.operator.OperatorActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val auth = FirebaseAuth.getInstance()
    private lateinit var api: ApiService
    private lateinit var sessionManager: SessionManager
    private lateinit var storage: StorageService

    private var profile: ClientProfile? = null
    private var dayPrefs = DayPreferences()
    private var includeToday = true
    private var includeTomorrow = true
    private var isLoading = false

    private val elapsedHandler = Handler(Looper.getMainLooper())
    private var elapsedRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        api = ApiService(DeviceService.getDeviceId(this))
        sessionManager = SessionManager(api)
        storage = StorageService(this)

        dayPrefs = storage.loadDayPreferences()
        setupDayChips()
        setupListeners()
        loadProfile()
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopElapsedTimer()
        sessionManager.dispose()
    }

    private fun setupListeners() {
        binding.settingsBtn.setOnClickListener { showSettings() }
        binding.operatorBtn.setOnClickListener {
            startActivity(Intent(this, OperatorActivity::class.java))
        }
        binding.actionBtn.setOnClickListener { onActionBtnClick() }
        binding.swipeRefresh.setOnRefreshListener { loadProfile() }
        binding.includeTodayCheck.isChecked = includeToday
        binding.includeTomorrowCheck.isChecked = includeTomorrow
        binding.includeTodayCheck.setOnCheckedChangeListener { _, checked -> includeToday = checked }
        binding.includeTomorrowCheck.setOnCheckedChangeListener { _, checked -> includeTomorrow = checked }
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            setLoading(true)
            val result = api.me()
            binding.swipeRefresh.isRefreshing = false

            if (result.ok && result.data != null) {
                profile = ClientProfile.fromJson(result.data)
                storage.saveProfile(result.data)
                updateUI()
            } else {
                // Try cached profile
                val cached = storage.loadProfile()
                if (cached != null) {
                    profile = ClientProfile.fromJson(cached)
                    updateUI()
                }
                if (result.errorCode == "no_token") {
                    signOut()
                }
            }
            setLoading(false)
        }
    }

    private fun updateUI() {
        val p = profile ?: return
        val firstName = p.name.split(" ").firstOrNull() ?: p.name
        binding.greetingText.text = "Hello, $firstName"

        // Status badge
        binding.statusBadge.text = p.status.uppercase()
        val badgeBg = binding.statusBadge.background as? GradientDrawable
            ?: GradientDrawable().also { binding.statusBadge.background = it }
        badgeBg.cornerRadius = 24f
        badgeBg.setColor(statusColor(p.status))

        // Hours left
        val hours = p.balanceSeconds / 3600
        val minutes = (p.balanceSeconds % 3600) / 60
        binding.hoursLeftText.text = "${hours}h ${minutes}m"
        binding.hoursLeftText.setTextColor(
            if (p.isLowBalance) Color.parseColor("#EAB308") else Color.WHITE
        )

        // Operator button
        binding.operatorBtn.visibility = if (p.isOperator) View.VISIBLE else View.GONE

        // Session state
        val session = p.activeSession
        if (session != null && session.isActive) {
            showActiveSession(session.status, session.startedAtMs, session.id)
            sessionManager.startHeartbeat(session.id)
            // Hide day prefs when session active
            binding.dayPrefsLabel.visibility = View.GONE
            binding.dayChipGroup.visibility = View.GONE
            binding.includeChecks.visibility = View.GONE
            // Show stop button
            binding.actionBtn.text = getString(R.string.stop_service)
            binding.actionBtn.setBackgroundColor(Color.parseColor("#EF4444"))
            binding.blockReasonText.visibility = View.GONE
        } else {
            showNoSession()
            sessionManager.stopHeartbeat()
            binding.dayPrefsLabel.visibility = View.VISIBLE
            binding.dayChipGroup.visibility = View.VISIBLE
            binding.includeChecks.visibility = View.VISIBLE
            binding.actionBtn.text = getString(R.string.start_service)
            binding.actionBtn.setBackgroundColor(Color.parseColor("#10B981"))
            checkBlockReason(p)
        }
    }

    private fun showActiveSession(status: String, startedAtMs: Long, sessionId: String) {
        binding.sessionTitle.text = getString(R.string.active_session)
        binding.sessionStatus.text = "Status: ${status.uppercase()}"
        binding.sessionStatus.visibility = View.VISIBLE
        binding.sessionElapsed.visibility = View.VISIBLE
        binding.sessionId.text = "ID: ${sessionId.take(8)}…"
        binding.sessionId.visibility = View.VISIBLE
        startElapsedTimer(startedAtMs)
    }

    private fun showNoSession() {
        binding.sessionTitle.text = getString(R.string.no_active_session)
        binding.sessionStatus.text = "Start a service to begin tracking"
        binding.sessionStatus.visibility = View.VISIBLE
        binding.sessionElapsed.visibility = View.GONE
        binding.sessionId.visibility = View.GONE
        stopElapsedTimer()
    }

    private fun startElapsedTimer(startedAtMs: Long) {
        stopElapsedTimer()
        elapsedRunnable = object : Runnable {
            override fun run() {
                val elapsed = System.currentTimeMillis() - startedAtMs
                val secs = (elapsed / 1000).toInt()
                val h = secs / 3600
                val m = (secs % 3600) / 60
                val s = secs % 60
                binding.sessionElapsed.text = String.format("%d:%02d:%02d", h, m, s)
                elapsedHandler.postDelayed(this, 1000)
            }
        }
        elapsedHandler.post(elapsedRunnable!!)
    }

    private fun stopElapsedTimer() {
        elapsedRunnable?.let { elapsedHandler.removeCallbacks(it) }
        elapsedRunnable = null
    }

    private fun onActionBtnClick() {
        val p = profile ?: return
        val session = p.activeSession

        if (session != null && session.isActive) {
            // Stop session
            MaterialAlertDialogBuilder(this)
                .setTitle("Stop Service")
                .setMessage("Are you sure you want to stop the current session?")
                .setPositiveButton("Stop") { _, _ -> stopSession(session.id) }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            startSession()
        }
    }

    private fun startSession() {
        lifecycleScope.launch {
            setLoading(true)
            val deviceId = DeviceService.getDeviceId(this@HomeActivity)
            val deviceInfo = DeviceService.getDeviceInfo()
            storage.saveDayPreferences(dayPrefs)

            val result = api.startSession(
                serviceId = Config.SERVICE_ID,
                deviceId = deviceId,
                deviceInfo = deviceInfo,
                dayPreferences = dayPrefs.toJson()
            )

            if (result.ok) {
                loadProfile()
            } else {
                setLoading(false)
                Toast.makeText(
                    this@HomeActivity,
                    SessionManager.friendlyError(result.errorCode, "Failed to start"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun stopSession(sessionId: String) {
        lifecycleScope.launch {
            setLoading(true)
            val result = api.stopSession(sessionId, "manual")
            if (result.ok) {
                loadProfile()
            } else {
                setLoading(false)
                Toast.makeText(
                    this@HomeActivity,
                    SessionManager.friendlyError(result.errorCode, "Failed to stop"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun checkBlockReason(p: ClientProfile) {
        val reason = when {
            p.balanceSeconds <= 0 -> "No hours remaining"
            p.status == "disabled" -> "Account is disabled"
            p.activeSession?.isActive == true -> "Session already active"
            else -> null
        }
        if (reason != null) {
            binding.blockReasonText.text = reason
            binding.blockReasonText.visibility = View.VISIBLE
            binding.actionBtn.isEnabled = false
            binding.actionBtn.alpha = 0.5f
        } else {
            binding.blockReasonText.visibility = View.GONE
            binding.actionBtn.isEnabled = true
            binding.actionBtn.alpha = 1f
        }
    }

    private fun setupDayChips() {
        binding.dayChipGroup.removeAllViews()
        for (dayId in DayPreferences.DAY_IDS) {
            val chip = Chip(this).apply {
                text = DayPreferences.DAY_LABELS[dayId]
                isCheckable = true
                isChecked = dayPrefs.preferred.contains(dayId)
                setChipBackgroundColorResource(
                    when {
                        dayPrefs.preferred.contains(dayId) -> R.color.accent
                        dayPrefs.nonPreferred.contains(dayId) -> R.color.border
                        else -> R.color.surface
                    }
                )
                setTextColor(Color.WHITE)
                setOnClickListener {
                    dayPrefs.toggle(dayId)
                    storage.saveDayPreferences(dayPrefs)
                    setupDayChips() // Refresh chip colors
                }
            }
            binding.dayChipGroup.addView(chip)
        }
    }

    private fun showSettings() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_settings, null)
        dialog.setContentView(view)

        val p = profile
        view.findViewById<android.widget.TextView>(R.id.accountName)?.text = p?.name ?: ""
        view.findViewById<android.widget.TextView>(R.id.accountEmail)?.text = p?.email ?: ""

        view.findViewById<View>(R.id.changePasswordBtn)?.setOnClickListener {
            dialog.dismiss()
            showChangePassword()
        }

        view.findViewById<View>(R.id.signOutBtn)?.setOnClickListener {
            dialog.dismiss()
            signOut()
        }

        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            view.findViewById<android.widget.TextView>(R.id.appVersion)?.text = "v${pInfo.versionName}"
        } catch (_: Exception) {}

        dialog.show()
    }

    private fun showChangePassword() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_change_password, null)
        MaterialAlertDialogBuilder(this)
            .setTitle("Change Password")
            .setView(dialogView)
            .setPositiveButton("Change") { _, _ ->
                val currentPw = dialogView.findViewById<android.widget.EditText>(R.id.currentPasswordInput)
                    .text.toString()
                val newPw = dialogView.findViewById<android.widget.EditText>(R.id.newPasswordInput)
                    .text.toString()
                changePassword(currentPw, newPw)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun changePassword(current: String, newPw: String) {
        if (current.isEmpty() || newPw.isEmpty()) {
            Toast.makeText(this, "Both fields are required", Toast.LENGTH_SHORT).show()
            return
        }
        if (newPw.length < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                val user = auth.currentUser ?: return@launch
                val email = user.email ?: return@launch
                val cred = EmailAuthProvider.getCredential(email, current)
                user.reauthenticate(cred).await()
                user.updatePassword(newPw).await()
                Toast.makeText(this@HomeActivity, "Password changed!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@HomeActivity, "Failed: wrong current password", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun signOut() {
        sessionManager.dispose()
        storage.clear()
        auth.signOut()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun setLoading(loading: Boolean) {
        isLoading = loading
        binding.loadingSpinner.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun statusColor(status: String): Int {
        return when (status) {
            "live", "running", "accepted" -> Color.parseColor("#10B981")
            "pending", "created", "processing" -> Color.parseColor("#EAB308")
            else -> Color.parseColor("#6B7280")
        }
    }
}
