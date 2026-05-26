package com.safeguard.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.safeguard.app.helpers.LocalContactStorage
import com.safeguard.app.helpers.SupabaseManager
import com.safeguard.app.models.EmergencyContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class ContactsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ContactsUiState>(ContactsUiState.Loading)
    val uiState: StateFlow<ContactsUiState> = _uiState

    private val localStorage = LocalContactStorage(application)

    init {
        loadContacts()
    }

    fun loadContacts() {
        // Load instantly from local storage
        val localContacts = localStorage.getContacts()
        _uiState.value = ContactsUiState.Success(padToFiveSlots(localContacts))

        // Sync with Supabase in background
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val remoteContacts = SupabaseManager.getEmergencyContacts(SupabaseManager.DEMO_USER_ID)
                if (remoteContacts.isNotEmpty()) {
                    // Update local storage with remote
                    localStorage.saveContacts(remoteContacts)
                    
                    // Update UI on main thread
                    withContext(Dispatchers.Main) {
                        _uiState.value = ContactsUiState.Success(padToFiveSlots(remoteContacts))
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addContact(name: String, phone: String) {
        val currentState = _uiState.value
        if (currentState is ContactsUiState.Success) {
            val validContacts = currentState.contacts.filter { it.id.isNotEmpty() }
            if (validContacts.size >= 5) {
                _uiState.value = ContactsUiState.Error("Maximum 5 contacts allowed")
                _uiState.value = currentState // Reset to success
                return
            }

            if (validContacts.any { it.phone == phone }) {
                _uiState.value = ContactsUiState.Error("Contact with this number already exists")
                _uiState.value = currentState
                return
            }

            val newContact = EmergencyContact(
                id = UUID.randomUUID().toString(),
                userId = SupabaseManager.DEMO_USER_ID,
                contactName = name,
                phone = phone,
                verified = false
            )

            // 1. Save locally immediately
            val updatedContacts = validContacts + newContact
            localStorage.saveContacts(updatedContacts)
            _uiState.value = ContactsUiState.Success(padToFiveSlots(updatedContacts))

            // 2. Sync to Supabase in background
            viewModelScope.launch(Dispatchers.IO) {
                SupabaseManager.addEmergencyContact(newContact)
            }
        }
    }

    fun deleteContact(id: String) {
        val currentState = _uiState.value
        if (currentState is ContactsUiState.Success) {
            val validContacts = currentState.contacts.filter { it.id.isNotEmpty() }
            
            // 1. Delete locally immediately
            val updatedContacts = validContacts.filter { it.id != id }
            localStorage.saveContacts(updatedContacts)
            _uiState.value = ContactsUiState.Success(padToFiveSlots(updatedContacts))

            // 2. Sync to Supabase in background
            viewModelScope.launch(Dispatchers.IO) {
                SupabaseManager.deleteEmergencyContact(id)
            }
        }
    }

    private fun padToFiveSlots(contacts: List<EmergencyContact>): List<EmergencyContact> {
        val paddedList = MutableList(5) { EmergencyContact() }
        contacts.take(5).forEachIndexed { index, contact ->
            paddedList[index] = contact
        }
        return paddedList
    }
}

sealed class ContactsUiState {
    object Loading : ContactsUiState()
    data class Success(val contacts: List<EmergencyContact>) : ContactsUiState()
    data class Error(val message: String) : ContactsUiState()
}
