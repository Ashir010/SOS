package com.safeguard.app.adapters

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.safeguard.app.databinding.ItemHistoryBinding
import com.safeguard.app.helpers.LocationHelper
import com.safeguard.app.models.SOSLog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * RecyclerView adapter for displaying SOS history events.
 */
class HistoryAdapter : ListAdapter<SOSLog, HistoryAdapter.HistoryViewHolder>(HistoryDiffCallback()) {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
        .withZone(ZoneId.systemDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
        .withZone(ZoneId.systemDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HistoryViewHolder(
        private val binding: ItemHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(log: SOSLog) {
            val context = binding.root.context
            val locationHelper = LocationHelper(context)

            // Parse and format timestamp
            try {
                val instant = Instant.parse(log.timestamp)
                binding.tvDate.text = dateFormatter.format(instant)
                binding.tvTime.text = timeFormatter.format(instant)
            } catch (e: Exception) {
                binding.tvDate.text = log.timestamp
                binding.tvTime.text = ""
            }

            // Location text
            val address = locationHelper.getAddressFromLocation(log.latitude, log.longitude)
            binding.tvHistoryLocation.text = address

            // Map link
            binding.btnViewMap.setOnClickListener {
                val mapsLink = locationHelper.generateMapsLink(log.latitude, log.longitude)
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsLink))
                context.startActivity(intent)
            }
        }
    }

    private class HistoryDiffCallback : DiffUtil.ItemCallback<SOSLog>() {
        override fun areItemsTheSame(old: SOSLog, new: SOSLog) = old.id == new.id
        override fun areContentsTheSame(old: SOSLog, new: SOSLog) = old == new
    }
}
