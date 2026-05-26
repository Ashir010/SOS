package com.safeguard.app

import android.Manifest
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.safeguard.app.adapters.ContactAdapter
import com.safeguard.app.databinding.ActivityContactsBinding
import com.safeguard.app.databinding.BottomsheetAddContactBinding
import com.safeguard.app.helpers.ContactPickerHelper
import com.safeguard.app.helpers.PermissionHelper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import android.content.pm.PackageManager

class ContactsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactsBinding
    private lateinit var viewModel: ContactsViewModel
    private lateinit var adapter: ContactAdapter
    private var addContactDialog: BottomSheetDialog? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchContactPicker()
        } else {
            Toast.makeText(this, "Permission required to pick a contact", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val contactData = ContactPickerHelper.parseContactResult(this, result.data?.data)
            if (contactData != null) {
                viewModel.addContact(contactData.first, contactData.second)
                addContactDialog?.dismiss()
            } else {
                Toast.makeText(this, "Failed to parse contact", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[ContactsViewModel::class.java]

        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = ContactAdapter { contact ->
            viewModel.deleteContact(contact.id)
            Toast.makeText(this, "Contact Deleted", Toast.LENGTH_SHORT).show()
        }
        binding.rvContacts.layoutManager = LinearLayoutManager(this)
        binding.rvContacts.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAddContact.setOnClickListener {
            showAddContactBottomSheet()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                when (state) {
                    is ContactsUiState.Loading -> {
                        // Optional: Show loading state
                    }
                    is ContactsUiState.Success -> {
                        adapter.submitList(state.contacts)
                    }
                    is ContactsUiState.Error -> {
                        Toast.makeText(this@ContactsActivity, state.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showAddContactBottomSheet() {
        val bottomSheetBinding = BottomsheetAddContactBinding.inflate(layoutInflater)
        addContactDialog = BottomSheetDialog(this).apply {
            setContentView(bottomSheetBinding.root)
            
            bottomSheetBinding.btnPickContact.setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@ContactsActivity, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                    launchContactPicker()
                } else {
                    requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            }

            bottomSheetBinding.btnSave.setOnClickListener {
                val name = bottomSheetBinding.etName.text.toString().trim()
                val phone = bottomSheetBinding.etPhone.text.toString().trim()

                if (name.isNotEmpty() && phone.isNotEmpty()) {
                    viewModel.addContact(name, phone)
                    dismiss()
                } else {
                    Toast.makeText(this@ContactsActivity, "Please fill all fields", Toast.LENGTH_SHORT).show()
                }
            }
        }
        addContactDialog?.show()
    }

    private fun launchContactPicker() {
        pickContactLauncher.launch(ContactPickerHelper.getPickContactIntent())
    }
}
