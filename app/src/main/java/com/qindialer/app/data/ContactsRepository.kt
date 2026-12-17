package com.qindialer.app.data

import android.content.ContentResolver
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactEntry(
    val id: Long,
    val name: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val typeLabel: String,
    val isStarred: Boolean
)

class ContactsRepository(private val resolver: ContentResolver) {

    suspend fun loadContacts(): List<ContactEntry> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ContactEntry>()
        val seenKeys = HashSet<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.STARRED
        )

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val idxName = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val idxNumber = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val idxType = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
            val idxLabel = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)
            val idxStarred = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idxId)
                val rawNumber = cursor.getString(idxNumber)?.trim().orEmpty()
                if (rawNumber.isEmpty()) continue
                val normalized = normalizePhone(rawNumber)
                val name = cursor.getString(idxName)?.trim().takeUnless { it.isNullOrEmpty() } ?: rawNumber
                val dedupeKey = "$id|$normalized"
                if (!seenKeys.add(dedupeKey)) continue

                val type = cursor.getInt(idxType)
                val customLabel = cursor.getString(idxLabel)
                val typeLabel = hebrewPhoneTypeLabel(type, customLabel)
                val starred = cursor.getInt(idxStarred) == 1

                results += ContactEntry(
                    id = id,
                    name = name,
                    phoneNumber = rawNumber,
                    normalizedNumber = normalized,
                    typeLabel = typeLabel,
                    isStarred = starred
                )
            }
        }
        results
    }

    suspend fun lookupContactName(number: String): String? = withContext(Dispatchers.IO) {
        if (number.isBlank()) return@withContext null
        val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            .buildUpon()
            .appendPath(number)
            .build()
        resolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return@withContext c.getString(0)
        }
        null
    }

    private fun hebrewPhoneTypeLabel(type: Int, customLabel: String?): String = when (type) {
        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> "נייד"
        ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> "בית"
        ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> "עבודה"
        ContactsContract.CommonDataKinds.Phone.TYPE_MAIN -> "ראשי"
        ContactsContract.CommonDataKinds.Phone.TYPE_CUSTOM -> customLabel ?: "אחר"
        else -> "טלפון"
    }

    companion object {
        fun normalizePhone(phone: String): String {
            val digits = buildString {
                for (ch in phone) {
                    if (ch.isDigit() || ch == '+' || ch == '*' || ch == '#') append(ch)
                }
            }
            return if (digits.startsWith("+972")) {
                "0" + digits.removePrefix("+972")
            } else if (digits.startsWith("972") && digits.length >= 11) {
                "0" + digits.removePrefix("972")
            } else {
                digits
            }
        }
    }
}