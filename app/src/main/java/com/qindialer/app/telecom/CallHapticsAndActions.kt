package com.qindialer.app.telecom

import android.annotation.SuppressLint
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.telecom.TelecomManager

object CallHapticsAndActions {

    fun vibrateOnCallEvent(context: Context, isConnect: Boolean) {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        val duration = if (isConnect) 55L else 35L
        runCatching {
            vibrator.vibrate(
                VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun silenceRinger(context: Context) {
        val telecom = context.getSystemService(TelecomManager::class.java) ?: return
        runCatching { telecom.silenceRinger() }
    }
}