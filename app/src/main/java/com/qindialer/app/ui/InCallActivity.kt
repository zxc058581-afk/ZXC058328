package com.qindialer.app.ui

import android.app.KeyguardManager
import android.os.Bundle
import android.telecom.Call
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.qindialer.app.QinDialerApp
import com.qindialer.app.telecom.CallHapticsAndActions
import com.qindialer.app.telecom.CallManager
import com.qindialer.app.ui.components.mapPhysicalKeyToDialChar
import com.qindialer.app.ui.screens.InCallScreen
import com.qindialer.app.ui.theme.QinDialerTheme

class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
        val km = getSystemService(KeyguardManager::class.java)
        km?.requestDismissKeyguard(this, null)

        val settingsStore = QinDialerApp.instance.settingsStore

        setContent {
            val fontPreset by settingsStore.fontSize.collectAsState()
            val callState by CallManager.uiState.collectAsState()
            val isRecording by CallManager.isRecording.collectAsState()
            val recordingSec by CallManager.recordingSeconds.collectAsState()
            val recordingStatus by CallManager.recordingStatus.collectAsState()

            LaunchedEffect(callState.hasCall, callState.callState) {
                if (!callState.hasCall || callState.callState == Call.STATE_DISCONNECTED) {
                    finishAndRemoveTask()
                }
            }

            QinDialerTheme(fontPreset = fontPreset, forceDark = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { ev ->
                            val nk = ev.nativeKeyEvent
                            val dialChar = mapPhysicalKeyToDialChar(nk.keyCode)

                            if (dialChar != null && callState.callState != Call.STATE_RINGING) {
                                if (nk.action == KeyEvent.ACTION_DOWN && nk.repeatCount == 0) {
                                    CallManager.startDtmf(dialChar)
                                    return@onPreviewKeyEvent true
                                } else if (nk.action == KeyEvent.ACTION_UP) {
                                    CallManager.stopDtmf()
                                    return@onPreviewKeyEvent true
                                }
                            }

                            if (nk.action == KeyEvent.ACTION_DOWN && nk.repeatCount == 0) {
                                when (nk.keyCode) {
                                    KeyEvent.KEYCODE_CALL -> {
                                        if (callState.callState == Call.STATE_RINGING) {
                                            CallManager.answerCall()
                                            return@onPreviewKeyEvent true
                                        }
                                    }
                                    KeyEvent.KEYCODE_ENDCALL, KeyEvent.KEYCODE_BACK -> {
                                        CallManager.rejectOrEndCall()
                                        return@onPreviewKeyEvent true
                                    }
                                    KeyEvent.KEYCODE_DEL -> {
                                        CallManager.backspaceDtmf()
                                        return@onPreviewKeyEvent true
                                    }
                                    KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_UP -> {
                                        if (callState.callState == Call.STATE_RINGING) {
                                            CallHapticsAndActions.silenceRinger(this@InCallActivity)
                                            return@onPreviewKeyEvent true
                                        }
                                    }
                                }
                            }
                            false
                        }
                ) {
                    InCallScreen(
                        state = callState,
                        isRecording = isRecording,
                        recordingSeconds = recordingSec,
                        recordingStatus = recordingStatus,
                        onAnswer = CallManager::answerCall,
                        onRejectOrEnd = CallManager::rejectOrEndCall,
                        onToggleMute = CallManager::toggleMute,
                        onToggleSpeaker = CallManager::toggleSpeaker,
                        onToggleRecord = CallManager::toggleRecording,
                        onToggleHold = CallManager::toggleHold,
                        onBackspaceDtmf = CallManager::backspaceDtmf,
                        onClearDtmf = CallManager::clearDtmf
                    )
                }
            }
        }
    }
}