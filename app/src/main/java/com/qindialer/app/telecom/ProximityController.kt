package com.qindialer.app.telecom

import android.content.Context
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState

class ProximityController(context: Context) {

    private val powerManager = context.getSystemService(PowerManager::class.java)
    private var proximityLock: PowerManager.WakeLock? = null

    fun update(callState: Int, audioRoute: Int) {
        val isOngoing = callState == Call.STATE_ACTIVE ||
            callState == Call.STATE_DIALING ||
            callState == Call.STATE_CONNECTING
        val isEarpiece = audioRoute == CallAudioState.ROUTE_EARPIECE ||
            audioRoute == CallAudioState.ROUTE_WIRED_HEADSET

        if (isOngoing && isEarpiece) acquire() else release()
    }

    private fun acquire() {
        val pm = powerManager ?: return
        if (proximityLock == null) {
            if (!pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
            proximityLock = pm.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "QinDialer::ProximityCallLock"
            ).apply { setReferenceCounted(false) }
        }
        runCatching {
            if (proximityLock?.isHeld == false) {
                proximityLock?.acquire(4 * 60 * 60 * 1000L)
            }
        }
    }

    fun release() {
        runCatching {
            if (proximityLock?.isHeld == true) proximityLock?.release()
        }
    }
}