package com.qindialer.app.telecom

import android.app.NotificationManager
import android.content.Intent
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.qindialer.app.ui.InCallActivity

class QinInCallService : InCallService() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var proximityController: ProximityController? = null

    override fun onCreate() {
        super.onCreate()
        proximityController = ProximityController(this)
        CallManager.attachService(this)
    }

    override fun onDestroy() {
        proximityController?.release()
        releaseWakeLock()
        CallManager.detachService()
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        wakeScreenForCall()
        CallManager.onCallAdded(call, this)

        val notification = CallNotificationManager.buildCallNotification(this, CallManager.uiState.value)
        startForeground(CallNotificationManager.NOTIFICATION_ID, notification)

        val callIntent = Intent(this, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        startActivity(callIntent)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
        if (!CallManager.uiState.value.hasCall) {
            proximityController?.release()
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
        proximityController?.update(CallManager.uiState.value.callState, audioState.route)
    }

    fun refreshNotification() {
        val state = CallManager.uiState.value
        proximityController?.update(state.callState, state.audioRoute)
        if (!state.hasCall) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(
            CallNotificationManager.NOTIFICATION_ID,
            CallNotificationManager.buildCallNotification(this, state)
        )
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenForCall() {
        val pm = getSystemService(PowerManager::class.java) ?: return
        releaseWakeLock()
        wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
            "QinDialer::IncomingCallWake"
        ).apply {
            setReferenceCounted(false)
            acquire(10_000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }
}