package com.qindialer.app.data

import android.content.ContentResolver
import android.provider.CallLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CallDirection(val labelHe: String) {
    INCOMING("שיחה נכנסת"),
    OUTGOING("שיחה יוצאת"),
    MISSED("שיחה שלא נענתה"),
    REJECTED("שיחה שנדחתה"),
    BLOCKED("שיחה חסומה")
}

data class CallLogItem(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val direction: CallDirection,
    val timestamp: Long,
    val durationSec: Long,
    val formattedTime: String
) {
    val displayTitle: String
        get() = cachedName?.takeIf { it.isNotBlank() } ?: number.ifBlank { "מספר חסוי" }
}

class CallLogRepository(private val resolver: ContentResolver) {

    suspend fun loadRecentCalls(limit: Int = 150): List<CallLogItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CallLogItem>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )

        resolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC LIMIT $limit"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val idxNum = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val idxName = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val idxType = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val idxDate = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val idxDur = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

            while (cursor.moveToNext()) {
                val number = cursor.getString(idxNum).orEmpty()
                val cachedName = cursor.getString(idxName)
                val timestamp = cursor.getLong(idxDate)
                val direction = when (cursor.getInt(idxType)) {
                    CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                    CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                    CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                    CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                    CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
                    else -> CallDirection.INCOMING
                }
                list += CallLogItem(
                    id = cursor.getLong(idxId),
                    number = number,
                    cachedName = cachedName,
                    direction = direction,
                    timestamp = timestamp,
                    durationSec = cursor.getLong(idxDur),
                    formattedTime = formatHebrewTimestamp(timestamp)
                )
            }
        }
        list
    }

    suspend fun deleteCallLogEntries(callIds: List<Long>): Boolean = withContext(Dispatchers.IO) {
        if (callIds.isEmpty()) return@withContext false
        val placeholders = callIds.joinToString(",") { "?" }
        val args = callIds.map { it.toString() }.toTypedArray()
        runCatching {
            resolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} IN ($placeholders)",
                args
            ) > 0
        }.getOrDefault(false)
    }

    private fun formatHebrewTimestamp(millis: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        val timeFmt = SimpleDateFormat("HH:mm", Locale("he", "IL"))
        val dateFmt = SimpleDateFormat("dd/MM", Locale("he", "IL"))

        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)

        return when {
            sameYear && dayDiff == 0 -> "היום, ${timeFmt.format(Date(millis))}"
            sameYear && dayDiff == 1 -> "אתמול, ${timeFmt.format(Date(millis))}"
            else -> "${dateFmt.format(Date(millis))} • ${timeFmt.format(Date(millis))}"
        }
    }
}