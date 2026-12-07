package com.easo.mobile.ui.operator

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.easo.mobile.R
import com.easo.mobile.models.OperatorClient

class OperatorClientAdapter(
    private var clients: List<OperatorClient>,
    private val onStartClick: (OperatorClient) -> Unit
) : RecyclerView.Adapter<OperatorClientAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.clientName)
        val email: TextView = view.findViewById(R.id.clientEmail)
        val balance: TextView = view.findViewById(R.id.clientBalance)
        val running: TextView = view.findViewById(R.id.clientRunning)
        val startBtn: ImageButton = view.findViewById(R.id.startBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_operator_client, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val client = clients[position]
        holder.name.text = client.name
        holder.email.text = client.email

        val hours = client.balanceSeconds / 3600
        val minutes = (client.balanceSeconds % 3600) / 60
        holder.balance.text = "${hours}h ${minutes}m left"

        if (client.hasActiveSession) {
            holder.running.text = "● Running"
            holder.running.visibility = View.VISIBLE
            holder.startBtn.alpha = 0.3f
        } else {
            holder.running.visibility = View.GONE
            holder.startBtn.alpha = 1f
        }

        holder.startBtn.setOnClickListener { onStartClick(client) }
    }

    override fun getItemCount() = clients.size

    fun updateList(newClients: List<OperatorClient>) {
        clients = newClients
        notifyDataSetChanged()
    }
}
