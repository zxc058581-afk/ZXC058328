package com.qindialer.app.telecom

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager

class CallActionReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            ACTION_ANSWER -> CallManager.answerCall()
            ACTION_DECLINE, ACTION_HANGUP -> CallManager.rejectOrEndCall()
            ACTION_CALL_BACK -> {
                val ctx = context ?: return
                val number = intent.getStringExtra(EXTRA_NUMBER)?.takeIf { it.isNotBlank() } ?: return
                val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
                if (notifId != -1) {
                    ctx.getSystemService(NotificationManager::class.java)?.cancel(notifId)
                }
                val telecom = ctx.getSystemService(TelecomManager::class.java)
                runCatching {
                    telecom?.placeCall(Uri.fromParts("tel", number, null), Bundle())
                }
            }
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.qindialer.app.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.qindialer.app.ACTION_DECLINE"
        const val ACTION_HANGUP = "com.qindialer.app.ACTION_HANGUP"
        const val ACTION_CALL_BACK = "com.qindialer.app.ACTION_CALL_BACK"
        const val EXTRA_NUMBER = "extra_number"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}