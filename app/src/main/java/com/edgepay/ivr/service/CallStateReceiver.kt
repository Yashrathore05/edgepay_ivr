package com.edgepay.ivr.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

/**
 * Detects call state changes (outgoing call placed, incoming call ringing,
 * call answered, call ended) and notifies registered listeners.
 *
 * Registered in AndroidManifest as a BroadcastReceiver for PHONE_STATE.
 */
class CallStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallStateReceiver"

        /**
         * Listener interface for call state changes.
         * Implementations must be thread-safe.
         */
        interface CallStateListener {
            fun onOutgoingCallStarted()
            fun onCallConnected()
            fun onCallEnded()
            fun onIncomingCallRinging()
            fun onIncomingCallAnswered()
        }

        @Volatile
        var listener: CallStateListener? = null

        // Track the last known state to detect transitions
        @Volatile
        private var lastState = TelephonyManager.CALL_STATE_IDLE

        @Volatile
        private var isOutgoing = false
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val state = when (stateStr) {
            TelephonyManager.EXTRA_STATE_IDLE -> TelephonyManager.CALL_STATE_IDLE
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            else -> return
        }

        Log.d(TAG, "Call state transition: ${stateToString(lastState)} → ${stateToString(state)}")

        when {
            // IDLE → OFFHOOK = Outgoing call started
            lastState == TelephonyManager.CALL_STATE_IDLE &&
                    state == TelephonyManager.CALL_STATE_OFFHOOK -> {
                isOutgoing = true
                Log.i(TAG, "Outgoing call started")
                listener?.onOutgoingCallStarted()
            }

            // IDLE → RINGING = Incoming call ringing
            lastState == TelephonyManager.CALL_STATE_IDLE &&
                    state == TelephonyManager.CALL_STATE_RINGING -> {
                isOutgoing = false
                Log.i(TAG, "Incoming call ringing")
                listener?.onIncomingCallRinging()
            }

            // RINGING → OFFHOOK = Incoming call answered
            lastState == TelephonyManager.CALL_STATE_RINGING &&
                    state == TelephonyManager.CALL_STATE_OFFHOOK -> {
                Log.i(TAG, "Incoming call answered")
                listener?.onIncomingCallAnswered()
            }

            // OFFHOOK → IDLE = Call ended
            (lastState == TelephonyManager.CALL_STATE_OFFHOOK ||
                    lastState == TelephonyManager.CALL_STATE_RINGING) &&
                    state == TelephonyManager.CALL_STATE_IDLE -> {
                Log.i(TAG, "Call ended (was outgoing: $isOutgoing)")
                listener?.onCallEnded()
                isOutgoing = false
            }
        }

        lastState = state
    }

    private fun stateToString(state: Int): String = when (state) {
        TelephonyManager.CALL_STATE_IDLE -> "IDLE"
        TelephonyManager.CALL_STATE_RINGING -> "RINGING"
        TelephonyManager.CALL_STATE_OFFHOOK -> "OFFHOOK"
        else -> "UNKNOWN($state)"
    }
}
