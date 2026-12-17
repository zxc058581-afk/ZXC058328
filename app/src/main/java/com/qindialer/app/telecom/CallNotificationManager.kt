package com.qindialer.app.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telecom.Call
import androidx.core.app.NotificationCompat
import com.qindialer.app.R
import com.qindialer.app.ui.InCallActivity
import com.qindialer.app.ui.MainActivity

object CallNotificationManager {
    const val NOTIFICATION_ID = 7001
    private const val CHANNEL_INCOMING = "qin_incoming_calls_v2"
    private const val CHANNEL_ONGOING = "qin_ongoing_calls_v2"
    private const val CHANNEL_MISSED = "qin_missed_calls_v1"
    private const val MISSED_NOTIFICATION_BASE_ID = 7100

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val incoming = NotificationChannel(
            CHANNEL_INCOMING,
            context.getString(R.string.channel_incoming_calls),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "התראות מסך מלא לשיחות נכנסות"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            setSound(null, null)
            enableVibration(false)
        }

        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.channel_ongoing_calls),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "שיחה פעילה ברקע"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
        }

        val missed = NotificationChannel(
            CHANNEL_MISSED,
            "שיחות שלא נענו",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "התראות על שיחות שלא נענו"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannel(incoming)
        nm.createNotificationChannel(ongoing)
        nm.createNotificationChannel(missed)
    }

    fun buildCallNotification(context: Context, state: ActiveCallUiState): Notification {
        ensureChannels(context)
        val isRinging = state.callState == Call.STATE_RINGING
        val channelId = if (isRinging) CHANNEL_INCOMING else CHANNEL_ONGOING

        val fullScreenIntent = Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = state.callerName?.takeIf { it.isNotBlank() }
            ?: state.phoneNumber.ifBlank { "מספר חסוי" }
        val statusText = when (state.callState) {
            Call.STATE_RINGING -> "שיחה נכנסת..."
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "מחייג..."
            Call.STATE_HOLDING -> "שיחה בהמתנה"
            else -> "שיחה פעילה"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(title)
            .setContentText(statusText)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)

        if (isRinging) {
            builder.setPriority(NotificationCompat.PRIORITY_MAX)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .addAction(
                    android.R.drawable.ic_menu_call,
                    "מענה",
                    actionPendingIntent(context, CallActionReceiver.ACTION_ANSWER, 201)
                )
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "דחייה",
                    actionPendingIntent(context, CallActionReceiver.ACTION_DECLINE, 202)
                )
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "סיום שיחה",
                    actionPendingIntent(context, CallActionReceiver.ACTION_HANGUP, 203)
                )
        }

        return builder.build()
    }

    fun showMissedCallNotification(
        context: Context,
        callerName: String?,
        phoneNumber: String
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val displayTitle = callerName?.takeIf { it.isNotBlank() }
            ?: phoneNumber.ifBlank { "מספר חסוי" }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifId = MISSED_NOTIFICATION_BASE_ID + phoneNumber.hashCode()
        val builder = NotificationCompat.Builder(context, CHANNEL_MISSED)
            .setSmallIcon(android.R.drawable.stat_notify_missed_call)
            .setContentTitle("שיחה שלא נענתה")
            .setContentText(displayTitle)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (phoneNumber.isNotBlank()) {
            val callBackIntent = Intent(context, CallActionReceiver::class.java).apply {
                action = CallActionReceiver.ACTION_CALL_BACK
                putExtra(CallActionReceiver.EXTRA_NUMBER, phoneNumber)
                putExtra(CallActionReceiver.EXTRA_NOTIF_ID, notifId)
            }
            val callBackPending = PendingIntent.getBroadcast(
                context,
                phoneNumber.hashCode(),
                callBackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_menu_call, "חזור לשיחה", callBackPending)
        }

        nm.notify(notifId, builder.build())
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}