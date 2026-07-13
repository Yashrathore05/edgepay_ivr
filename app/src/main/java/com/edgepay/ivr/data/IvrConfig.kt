package com.edgepay.ivr.data

/**
 * IVR flow timing configuration.
 * All delays are in milliseconds.
 */
data class IvrConfig(
    val ivrPhoneNumber: String = "*99#",
    val delayAfterConnect: Long = 4000L,
    val delayAfterMenuSelection: Long = 3000L,
    val delayAfterRecipientNumber: Long = 3000L,
    val delayAfterAmount: Long = 3000L,
    val delayAfterConfirmation: Long = 3000L,
    val callbackTimeoutMs: Long = 60000L,
    val dtmfToneDurationMs: Int = 150,
    val dtmfInterDigitGapMs: Long = 100L,
    val menuSelectionDigit: String = "1",
    val confirmationDigit: String = "1"
) {
    companion object {
        val DEFAULT = IvrConfig()
    }
}
