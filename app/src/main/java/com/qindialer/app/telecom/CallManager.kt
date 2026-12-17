package com.qindialer.app.telecom

import android.content.Context
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.VideoProfile
import com.qindialer.app.QinDialerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val callState: Int = Call.STATE_DISCONNECTED,
    val phoneNumber: String = "",
    val callerName: String? = null,
    val durationSeconds: Long = 0L,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val dtmfDigits: String = ""
)

object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentCall: Call? = null
    private var serviceRef: QinInCallService? = null
    private var callRecorder: CallRecorder? = null
    private var durationJob: Job? = null
    private var connectTimestamp: Long = 0L
    private var wasRinging: Boolean = false
    private var wasDialing: Boolean = false
    private var autoRecordTriggered: Boolean = false

    private val _uiState = MutableStateFlow(ActiveCallUiState())
    val uiState: StateFlow<ActiveCallUiState> = _uiState.asStateFlow()

    val isRecording: StateFlow<Boolean>
        get() = recorderOrInit().isRecording

    val recordingSeconds: StateFlow<Long>
        get() = recorderOrInit().recordingSeconds

    val recordingStatus: StateFlow<String?>
        get() = recorderOrInit().statusMessage

    private fun recorderOrInit(): CallRecorder {
        val existing = callRecorder
        if (existing != null) return existing
        return CallRecorder(QinDialerApp.instance).also { callRecorder = it }
    }

    fun attachService(service: QinInCallService) {
        serviceRef = service
        recorderOrInit()
    }

    fun detachService() {
        serviceRef = null
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            val settings = QinDialerApp.instance.settingsStore
            if (state == Call.STATE_RINGING) wasRinging = true
            if (state == Call.STATE_DIALING || state == Call.STATE_CONNECTING) wasDialing = true

            if (state == Call.STATE_ACTIVE) {
                if (wasDialing && settings.vibrateOnConnect.value) {
                    CallHapticsAndActions.vibrateOnCallEvent(QinDialerApp.instance, isConnect = true)
                }
                wasDialing = false
                if (settings.autoRecordCalls.value && !autoRecordTriggered) {
                    autoRecordTriggered = true
                    val label = _uiState.value.callerName ?: _uiState.value.phoneNumber
                    recorderOrInit().startRecording(label)
                }
            }

            updateFromCall(call)

            if (state == Call.STATE_DISCONNECTED) {
                if (settings.vibrateOnConnect.value) {
                    CallHapticsAndActions.vibrateOnCallEvent(QinDialerApp.instance, isConnect = false)
                }
                if (wasRinging && call.details?.disconnectCause?.code == DisconnectCause.MISSED) {
                    val number = call.details?.handle?.schemeSpecificPart.orEmpty()
                    CallNotificationManager.showMissedCallNotification(
                        QinDialerApp.instance,
                        _uiState.value.callerName,
                        number
                    )
                }
                wasRinging = false
                wasDialing = false
                callRecorder?.stopRecording()
                stopTimer()
                currentCall?.unregisterCallback(this)
                currentCall = null
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details?) {
            updateFromCall(call)
        }
    }

    fun onCallAdded(call: Call, context: Context) {
        currentCall?.unregisterCallback(callCallback)
        currentCall = call
        connectTimestamp = 0L
        wasRinging = call.state == Call.STATE_RINGING
        wasDialing = call.state == Call.STATE_DIALING || call.state == Call.STATE_CONNECTING
        autoRecordTriggered = false

        _uiState.value = ActiveCallUiState(hasCall = true, dtmfDigits = "")
        call.registerCallback(callCallback)
        updateFromCall(call)

        val rawNum = call.details?.handle?.schemeSpecificPart.orEmpty()
        scope.launch {
            val contactName = QinDialerApp.instance.contactsRepository.lookupContactName(rawNum)
            if (currentCall === call) {
                _uiState.value = _uiState.value.copy(
                    callerName = contactName ?: call.details?.callerDisplayName
                )
                serviceRef?.refreshNotification()
            }
        }
    }

    fun onCallRemoved(call: Call) {
        if (currentCall === call) {
            callRecorder?.stopRecording()
            stopTimer()
            call.unregisterCallback(callCallback)
            currentCall = null
            _uiState.value = ActiveCallUiState(hasCall = false)
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _uiState.value = _uiState.value.copy(
            isMuted = audioState.isMuted,
            audioRoute = audioState.route,
            supportedRoutes = audioState.supportedRouteMask
        )
    }

    private fun updateFromCall(call: Call) {
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val state = call.state
        if (state == Call.STATE_ACTIVE && connectTimestamp == 0L) {
            connectTimestamp = System.currentTimeMillis()
            startTimer()
        }
        _uiState.value = _uiState.value.copy(
            hasCall = state != Call.STATE_DISCONNECTED,
            callState = state,
            phoneNumber = number,
            callerName = _uiState.value.callerName ?: call.details?.callerDisplayName
        )
        serviceRef?.refreshNotification()
    }

    private fun startTimer() {
        durationJob?.cancel()
        durationJob = scope.launch {
            while (currentCall?.state == Call.STATE_ACTIVE) {
                val elapsed = (System.currentTimeMillis() - connectTimestamp) / 1000L
                _uiState.value = _uiState.value.copy(durationSeconds = elapsed.coerceAtLeast(0L))
                delay(1000L)
            }
        }
    }

    private fun stopTimer() {
        durationJob?.cancel()
        durationJob = null
    }

    fun answerCall() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrEndCall() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleMute() {
        serviceRef?.setMuted(!_uiState.value.isMuted)
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker() {
        val state = _uiState.value
        val nextRoute = when (state.audioRoute) {
            CallAudioState.ROUTE_SPEAKER -> {
                if ((state.supportedRoutes and CallAudioState.ROUTE_BLUETOOTH) != 0) {
                    CallAudioState.ROUTE_BLUETOOTH
                } else {
                    CallAudioState.ROUTE_EARPIECE
                }
            }
            else -> CallAudioState.ROUTE_SPEAKER
        }
        serviceRef?.setAudioRoute(nextRoute)
    }

    fun toggleHold() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
    }

    fun toggleRecording() {
        val rec = recorderOrInit()
        if (rec.isRecording.value) {
            rec.stopRecording()
        } else {
            val label = _uiState.value.callerName ?: _uiState.value.phoneNumber
            rec.startRecording(label)
        }
    }

    fun startDtmf(digit: Char) {
        val call = currentCall ?: return
        if (call.state == Call.STATE_ACTIVE || call.state == Call.STATE_DIALING) {
            call.playDtmfTone(digit)
            _uiState.value = _uiState.value.copy(
                dtmfDigits = (_uiState.value.dtmfDigits + digit).takeLast(32)
            )
        }
    }

    fun stopDtmf() {
        currentCall?.stopDtmfTone()
    }

    fun backspaceDtmf() {
        val current = _uiState.value.dtmfDigits
        if (current.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(dtmfDigits = current.dropLast(1))
        }
    }

    fun clearDtmf() {
        _uiState.value = _uiState.value.copy(dtmfDigits = "")
    }
}