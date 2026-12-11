package com.custom.dialer

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val callerName: String? = null,
    val state: Int = Call.STATE_DISCONNECTED,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isHold: Boolean = false
)

object CallManager {
    var inCallService: InCallService? = null
    private var currentCall: Call? = null

    private val _callState = MutableStateFlow(ActiveCallUiState())
    val callState: StateFlow<ActiveCallUiState> = _callState.asStateFlow()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateCallState(call)
            if (state == Call.STATE_DISCONNECTED) {
                currentCall = null
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            updateCallState(call)
        }
    }

    fun onCallAdded(call: Call) {
        currentCall?.unregisterCallback(callback)
        currentCall = call
        call.registerCallback(callback)
        updateCallState(call)
    }

    fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        if (currentCall == call) {
            currentCall = null
            _callState.value = ActiveCallUiState(hasCall = false)
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _callState.value = _callState.value.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = (audioState.route and CallAudioState.ROUTE_SPEAKER) != 0
        )
    }

    private fun updateCallState(call: Call) {
        val handle = call.details?.handle
        val number = handle?.schemeSpecificPart ?: "Unknown"
        val callerDisplay = call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
        val state = call.state

        _callState.value = _callState.value.copy(
            hasCall = state != Call.STATE_DISCONNECTED,
            number = number,
            callerName = callerDisplay,
            state = state,
            connectTimeMillis = call.details?.connectTimeMillis ?: 0L,
            isHold = state == Call.STATE_HOLDING
        )
    }

    fun answer() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrDisconnect() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleMute() {
        val nextMute = !_callState.value.isMuted
        inCallService?.setMuted(nextMute)
        _callState.value = _callState.value.copy(isMuted = nextMute)
    }

    fun toggleSpeaker(context: Context) {
        val nextSpeaker = !_callState.value.isSpeakerOn
        val route = if (nextSpeaker) {
            CallAudioState.ROUTE_SPEAKER
        } else {
            CallAudioState.ROUTE_WIRED_OR_EARPIECE
        }
        inCallService?.setAudioRoute(route)

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.isSpeakerphoneOn = nextSpeaker

        _callState.value = _callState.value.copy(isSpeakerOn = nextSpeaker)
    }

    fun toggleHold() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_HOLDING) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun playDtmf(digit: Char) {
        currentCall?.playDtmfTone(digit)
        currentCall?.stopDtmfTone()
    }

    fun placeCall(context: Context, number: String) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        val uri = Uri.fromParts("tel", clean, null)
        val extras = Bundle()
        try {
            telecomManager.placeCall(uri, extras)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
