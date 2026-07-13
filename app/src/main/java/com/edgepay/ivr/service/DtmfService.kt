package com.edgepay.ivr.service

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.telecom.TelecomManager
import android.util.Log
import kotlinx.coroutines.delay

/**
 * Sends DTMF tones during an active call.
 *
 * Uses ToneGenerator to produce audible DTMF tones, which is the standard
 * approach for IVR interaction on Android when direct in-call DTMF injection
 * is restricted.
 *
 * On Android 9+ (API 28), in-call DTMF can also be sent via TelecomManager
 * if the app has InCallService integration. This class uses the ToneGenerator
 * approach as it works across more devices without additional permissions.
 */
class DtmfService(private val context: Context) {

    companion object {
        private const val TAG = "DtmfService"
        private const val TONE_VOLUME = 100 // 0-100
    }

    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, TONE_VOLUME)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create ToneGenerator", e)
        }
    }

    /**
     * Sends a sequence of DTMF digits with configurable tone duration
     * and inter-digit gap.
     *
     * @param digits The DTMF digits to send (0-9, *, #)
     * @param toneDurationMs Duration of each tone in milliseconds
     * @param interDigitGapMs Gap between consecutive tones in milliseconds
     */
    suspend fun sendDtmfSequence(
        digits: String,
        toneDurationMs: Int = 150,
        interDigitGapMs: Long = 100L
    ) {
        Log.d(TAG, "Sending DTMF sequence: ${maskDigits(digits)} (${digits.length} digits)")

        for ((index, digit) in digits.withIndex()) {
            val toneType = digitToToneType(digit)
            if (toneType == -1) {
                Log.w(TAG, "Skipping invalid DTMF digit at index $index")
                continue
            }

            try {
                toneGenerator?.startTone(toneType, toneDurationMs)
                Log.d(TAG, "Sent DTMF tone for digit at index $index")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send DTMF tone at index $index", e)
            }

            delay(toneDurationMs.toLong() + interDigitGapMs)
        }

        Log.d(TAG, "DTMF sequence complete")
    }

    /**
     * Sends a single DTMF digit.
     */
    suspend fun sendSingleDtmf(
        digit: String,
        toneDurationMs: Int = 150
    ) {
        sendDtmfSequence(digit, toneDurationMs, 0L)
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
            Log.d(TAG, "ToneGenerator released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing ToneGenerator", e)
        }
    }

    private fun digitToToneType(digit: Char): Int = when (digit) {
        '0' -> ToneGenerator.TONE_DTMF_0
        '1' -> ToneGenerator.TONE_DTMF_1
        '2' -> ToneGenerator.TONE_DTMF_2
        '3' -> ToneGenerator.TONE_DTMF_3
        '4' -> ToneGenerator.TONE_DTMF_4
        '5' -> ToneGenerator.TONE_DTMF_5
        '6' -> ToneGenerator.TONE_DTMF_6
        '7' -> ToneGenerator.TONE_DTMF_7
        '8' -> ToneGenerator.TONE_DTMF_8
        '9' -> ToneGenerator.TONE_DTMF_9
        '*' -> ToneGenerator.TONE_DTMF_S
        '#' -> ToneGenerator.TONE_DTMF_P
        else -> -1
    }

    /**
     * Masks digits for safe logging — shows first 2 and last 2 only.
     */
    private fun maskDigits(digits: String): String {
        if (digits.length <= 4) return "****"
        return "${digits.take(2)}${"*".repeat(digits.length - 4)}${digits.takeLast(2)}"
    }
}
