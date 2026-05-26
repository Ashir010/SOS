package com.safeguard.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.safeguard.app.databinding.ItemContactInitialBinding
import com.safeguard.app.models.EmergencyContact

class HomeContactAdapter(
    private var contacts: List<EmergencyContact> = emptyList()
) : RecyclerView.Adapter<HomeContactAdapter.ViewHolder>() {

    fun submitList(newList: List<EmergencyContact>) {
        contacts = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemContactInitialBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = contacts[position]
        val initial = contact.contactName.firstOrNull()?.toString()?.uppercase() ?: "?"
        holder.binding.tvInitial.text = initial
    }

    override fun getItemCount() = contacts.size

    class ViewHolder(val binding: ItemContactInitialBinding) : RecyclerView.ViewHolder(binding.root)
}
