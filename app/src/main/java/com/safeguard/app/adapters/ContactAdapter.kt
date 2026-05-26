package com.safeguard.app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.safeguard.app.databinding.ItemContactBinding
import com.safeguard.app.databinding.ItemEmptySlotBinding
import com.safeguard.app.models.EmergencyContact

class ContactAdapter(
    private val onDeleteClick: (EmergencyContact) -> Unit
) : ListAdapter<EmergencyContact, RecyclerView.ViewHolder>(ContactDiffCallback()) {

    companion object {
        private const val TYPE_CONTACT = 1
        private const val TYPE_EMPTY = 2
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).id.isNotEmpty()) TYPE_CONTACT else TYPE_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_CONTACT) {
            val binding = ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ContactViewHolder(binding)
        } else {
            val binding = ItemEmptySlotBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            EmptySlotViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val contact = getItem(position)
        if (holder is ContactViewHolder) {
            holder.bind(contact)
        } else if (holder is EmptySlotViewHolder) {
            holder.bind(position)
        }
    }

    inner class ContactViewHolder(
        private val binding: ItemContactBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(contact: EmergencyContact) {
            binding.tvContactName.text = contact.contactName
            binding.tvContactPhone.text = contact.phone
            
            // Initials logic
            val initials = if (contact.contactName.isNotEmpty()) {
                contact.contactName.split(" ")
                    .mapNotNull { it.firstOrNull()?.toString() }
                    .take(2)
                    .joinToString("")
                    .uppercase()
            } else "?"
            binding.tvInitials.text = initials

            binding.tvVerifiedBadge.visibility = if (contact.verified) View.VISIBLE else View.GONE
            
            binding.btnDelete.setOnClickListener {
                onDeleteClick(contact)
            }
        }
    }

    inner class EmptySlotViewHolder(
        private val binding: ItemEmptySlotBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(position: Int) {
            binding.tvEmptySlotText.text = "Empty Slot ${position + 1}"
        }
    }

    private class ContactDiffCallback : DiffUtil.ItemCallback<EmergencyContact>() {
        override fun areItemsTheSame(oldItem: EmergencyContact, newItem: EmergencyContact): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: EmergencyContact, newItem: EmergencyContact): Boolean {
            return oldItem == newItem
        }
    }
}
