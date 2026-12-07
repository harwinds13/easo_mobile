package com.easo.mobile.ui.operator

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.easo.mobile.Config
import com.easo.mobile.databinding.ActivityOperatorBinding
import com.easo.mobile.models.OperatorClient
import com.easo.mobile.services.ApiService
import com.easo.mobile.services.DeviceService
import com.easo.mobile.services.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import org.json.JSONArray

class OperatorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOperatorBinding
    private lateinit var api: ApiService
    private var allClients = listOf<OperatorClient>()
    private lateinit var adapter: OperatorClientAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOperatorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        api = ApiService(DeviceService.getDeviceId(this))

        adapter = OperatorClientAdapter(emptyList()) { client ->
            confirmStartSession(client)
        }
        binding.clientList.layoutManager = LinearLayoutManager(this)
        binding.clientList.adapter = adapter

        binding.backBtn.setOnClickListener { finish() }

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterClients(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadClients()
    }

    private fun loadClients() {
        lifecycleScope.launch {
            binding.loadingSpinner.visibility = View.VISIBLE
            val result = api.operatorClients()
            binding.loadingSpinner.visibility = View.GONE

            if (result.ok && result.data != null) {
                val arr = result.data.optJSONArray("clients") ?: JSONArray()
                val list = mutableListOf<OperatorClient>()
                for (i in 0 until arr.length()) {
                    list.add(OperatorClient.fromJson(arr.getJSONObject(i)))
                }
                allClients = list
                adapter.updateList(list)
            } else {
                Toast.makeText(
                    this@OperatorActivity,
                    SessionManager.friendlyError(result.errorCode, "Failed to load clients"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun filterClients(query: String) {
        if (query.isEmpty()) {
            adapter.updateList(allClients)
        } else {
            val q = query.lowercase()
            adapter.updateList(allClients.filter {
                it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
            })
        }
    }

    private fun confirmStartSession(client: OperatorClient) {
        if (client.hasActiveSession) {
            Toast.makeText(this, "${client.name} already has an active session", Toast.LENGTH_SHORT).show()
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Start Session")
            .setMessage("Start session for ${client.name}?")
            .setPositiveButton("Start") { _, _ -> startSessionFor(client) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startSessionFor(client: OperatorClient) {
        lifecycleScope.launch {
            binding.loadingSpinner.visibility = View.VISIBLE
            val deviceId = DeviceService.getDeviceId(this@OperatorActivity)
            val deviceInfo = DeviceService.getDeviceInfo()

            val result = api.startSession(
                serviceId = Config.SERVICE_ID,
                deviceId = deviceId,
                deviceInfo = deviceInfo,
                dayPreferences = null
            )

            binding.loadingSpinner.visibility = View.GONE

            if (result.ok) {
                Toast.makeText(this@OperatorActivity, "Session started for ${client.name}", Toast.LENGTH_LONG).show()
                loadClients()
            } else {
                Toast.makeText(
                    this@OperatorActivity,
                    SessionManager.friendlyError(result.errorCode, "Failed to start session"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
