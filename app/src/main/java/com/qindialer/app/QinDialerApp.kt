package com.qindialer.app

import android.app.Application
import com.qindialer.app.data.CallLogRepository
import com.qindialer.app.data.ContactsRepository
import com.qindialer.app.data.RecordingsRepository
import com.qindialer.app.data.SettingsStore
import com.qindialer.app.telecom.CallNotificationManager

class QinDialerApp : Application() {
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var contactsRepository: ContactsRepository
        private set
    lateinit var callLogRepository: CallLogRepository
        private set
    lateinit var recordingsRepository: RecordingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settingsStore = SettingsStore(this)
        contactsRepository = ContactsRepository(contentResolver)
        callLogRepository = CallLogRepository(contentResolver)
        recordingsRepository = RecordingsRepository(contentResolver)
        CallNotificationManager.ensureChannels(this)
    }

    companion object {
        lateinit var instance: QinDialerApp
            private set
    }
}