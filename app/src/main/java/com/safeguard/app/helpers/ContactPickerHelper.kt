package com.safeguard.app.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

object ContactPickerHelper {

    fun getPickContactIntent(): Intent {
        return Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
    }

    @SuppressLint("Range")
    fun parseContactResult(context: Context, uri: Uri?): Pair<String, String>? {
        if (uri == null) return null
        var name = ""
        var phone = ""
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                name = it.getString(it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)) ?: ""
                phone = it.getString(it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)) ?: ""
            }
        }
        if (name.isNotEmpty() && phone.isNotEmpty()) {
            return Pair(name, phone)
        }
        return null
    }
}
