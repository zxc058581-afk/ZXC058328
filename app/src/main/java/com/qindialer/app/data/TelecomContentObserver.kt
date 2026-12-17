package com.qindialer.app.data

import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract

class TelecomContentObserver(
    private val resolver: ContentResolver,
    private val onDataChanged: () -> Unit
) : ContentObserver(Handler(Looper.getMainLooper())) {

    private var registered = false

    fun register() {
        if (registered) return
        runCatching {
            resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, this)
            resolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, this)
            registered = true
        }
    }

    fun unregister() {
        if (!registered) return
        runCatching { resolver.unregisterContentObserver(this) }
        registered = false
    }

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        onDataChanged()
    }
}