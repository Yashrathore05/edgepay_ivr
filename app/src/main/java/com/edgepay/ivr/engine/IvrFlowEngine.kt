package com.edgepay.ivr.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.edgepay.ivr.data.IvrConfig
import com.edgepay.ivr.service.CallStateReceiver
import com.edgepay.ivr.service.DtmfService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * IVR payment flow state machine.
 *
 * Manages the entire lifecycle of an IVR payment:
 * 1. Place IVR call to the configured number
 * 2. Wait for configurable delay after connection
 * 3. Send menu selection DTMF digit
 * 4. Send recipient mobile number
 * 5. Send payment amount
 * 6. Send confirmation digit
 * 7. Detect call end
 * 8. Wait for callback
 * 9. Continue IVR on callback
 * 10. Stop at UPI PIN step — instruct user to enter manually
 *
 * SECURITY: Never captures, stores, autofills, or transmits UPI PIN.
 */
class IvrFlowEngine(
    private val context: Context,
    private val dtmfService: DtmfService
) : CallStateReceiver.CallStateListener {

    companion object {
        private const val TAG = "IvrFlowEngine"
    }

    /**
     * All possible states in the IVR flow.
     */
    enum class IvrState {
        IDLE,
        DIALING,
        CALL_CONNECTED,
        SENDING_MENU_SELECTION,
        WAITING_AFTER_MENU,
        SENDING_RECIPIENT_NUMBER,
        WAITING_AFTER_RECIPIENT,
        SENDING_AMOUNT,
        WAITING_AFTER_AMOUNT,
        SENDING_CONFIRMATION,
        WAITING_AFTER_CONFIRMATION,
        FIRST_CALL_ENDED,
        WAITING_FOR_CALLBACK,
        CALLBACK_RINGING,
        CALLBACK_CONNECTED,
        NAVIGATING_CALLBACK_IVR,
        UPI_PIN_REQUIRED,
        COMPLETED,
        ERROR,
        CANCELLED
    }

    /**
     * Detailed log entry for debugging.
     */
    data class LogEntry(
        val timestamp: Long = System.currentTimeMillis(),
        val state: IvrState,
        val message: String
    )

    private val _currentState = MutableStateFlow(IvrState.IDLE)
    val currentState: StateFlow<IvrState> = _currentState.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var flowJob: Job? = null
    private var callbackTimeoutJob: Job? = null
    private var config = IvrConfig.DEFAULT
    private var recipientNumber = ""
    private var amount = ""
    private var isFirstCallCompleted = false
    private var isCallbackReceived = false

    /**
     * Starts the IVR payment flow.
     *
     * @param recipient The recipient's mobile number
     * @param paymentAmount The payment amount as a string
     * @param ivrConfig The IVR timing configuration
     */
    fun startPayment(
        recipient: String,
        paymentAmount: String,
        ivrConfig: IvrConfig
    ) {
        if (_currentState.value != IvrState.IDLE && _currentState.value != IvrState.ERROR &&
            _currentState.value != IvrState.COMPLETED && _currentState.value != IvrState.CANCELLED
        ) {
            log(IvrState.ERROR, "Cannot start payment: flow already in progress (${_currentState.value})")
            return
        }

        recipientNumber = recipient
        amount = paymentAmount
        config = ivrConfig
        isFirstCallCompleted = false
        isCallbackReceived = false
        _errorMessage.value = null
        _logs.value = emptyList()

        // Register as call state listener
        CallStateReceiver.listener = this

        log(IvrState.IDLE, "Payment flow initialized for recipient: ${maskNumber(recipient)}, amount: $paymentAmount")

        flowJob = CoroutineScope(Dispatchers.Main + SupervisorJob()).launch {
            try {
                executeFlow()
            } catch (e: CancellationException) {
                log(IvrState.CANCELLED, "Payment flow cancelled")
                _currentState.value = IvrState.CANCELLED
            } catch (e: Exception) {
                log(IvrState.ERROR, "Unexpected error: ${e.message}")
                _currentState.value = IvrState.ERROR
                _errorMessage.value = e.message ?: "Unknown error occurred"
            }
        }
    }

    /**
     * Cancels the current IVR flow.
     */
    fun cancelFlow() {
        Log.i(TAG, "Cancelling IVR flow")
        flowJob?.cancel()
        callbackTimeoutJob?.cancel()
        CallStateReceiver.listener = null
        _currentState.value = IvrState.CANCELLED
        log(IvrState.CANCELLED, "Flow cancelled by user")
    }

    /**
     * Resets the engine to IDLE state.
     */
    fun reset() {
        flowJob?.cancel()
        callbackTimeoutJob?.cancel()
        CallStateReceiver.listener = null
        _currentState.value = IvrState.IDLE
        _errorMessage.value = null
        _logs.value = emptyList()
        isFirstCallCompleted = false
        isCallbackReceived = false
    }

    private suspend fun executeFlow() {
        // Step 1: Place the IVR call
        transitionTo(IvrState.DIALING, "Placing IVR call to ${config.ivrPhoneNumber}")
        placeCall(config.ivrPhoneNumber)

        // Step 2: Wait for call to connect + initial delay
        transitionTo(IvrState.CALL_CONNECTED, "Waiting ${config.delayAfterConnect}ms after call connects...")
        delay(config.delayAfterConnect)

        // Step 3: Send menu selection
        transitionTo(IvrState.SENDING_MENU_SELECTION, "Sending menu selection: ${config.menuSelectionDigit}")
        dtmfService.sendSingleDtmf(config.menuSelectionDigit, config.dtmfToneDurationMs)

        // Step 4: Wait after menu selection
        transitionTo(IvrState.WAITING_AFTER_MENU, "Waiting ${config.delayAfterMenuSelection}ms after menu...")
        delay(config.delayAfterMenuSelection)

        // Step 5: Send recipient number
        transitionTo(IvrState.SENDING_RECIPIENT_NUMBER, "Sending recipient number (${recipientNumber.length} digits)")
        dtmfService.sendDtmfSequence(
            recipientNumber,
            config.dtmfToneDurationMs,
            config.dtmfInterDigitGapMs
        )

        // Step 6: Wait after recipient
        transitionTo(IvrState.WAITING_AFTER_RECIPIENT, "Waiting ${config.delayAfterRecipientNumber}ms after recipient...")
        delay(config.delayAfterRecipientNumber)

        // Step 7: Send amount
        transitionTo(IvrState.SENDING_AMOUNT, "Sending amount: $amount")
        dtmfService.sendDtmfSequence(
            amount,
            config.dtmfToneDurationMs,
            config.dtmfInterDigitGapMs
        )

        // Step 8: Wait after amount
        transitionTo(IvrState.WAITING_AFTER_AMOUNT, "Waiting ${config.delayAfterAmount}ms after amount...")
        delay(config.delayAfterAmount)

        // Step 9: Send confirmation digit
        transitionTo(IvrState.SENDING_CONFIRMATION, "Sending confirmation: ${config.confirmationDigit}")
        dtmfService.sendSingleDtmf(config.confirmationDigit, config.dtmfToneDurationMs)

        // Step 10: Wait after confirmation
        transitionTo(IvrState.WAITING_AFTER_CONFIRMATION, "Waiting ${config.delayAfterConfirmation}ms after confirmation...")
        delay(config.delayAfterConfirmation)

        // Step 11: Wait for first call to end
        transitionTo(IvrState.FIRST_CALL_ENDED, "Waiting for first call to end...")
        waitForCallEnd()

        // Step 12: Wait for callback
        transitionTo(IvrState.WAITING_FOR_CALLBACK, "Waiting for callback (timeout: ${config.callbackTimeoutMs}ms)...")
        val callbackReceived = waitForCallback()

        if (!callbackReceived) {
            transitionTo(IvrState.ERROR, "Callback not received within timeout period")
            _errorMessage.value = "Callback was not received within ${config.callbackTimeoutMs / 1000} seconds. " +
                    "The IVR service may be busy or the payment may have failed. Please check your bank statement."
            return
        }

        // Step 13: Callback connected — navigate the callback IVR
        transitionTo(IvrState.NAVIGATING_CALLBACK_IVR, "Callback connected, navigating callback IVR...")

        // Wait a moment for the callback IVR to start
        delay(config.delayAfterConnect)

        // Send menu selection in callback IVR
        dtmfService.sendSingleDtmf(config.menuSelectionDigit, config.dtmfToneDurationMs)
        delay(config.delayAfterMenuSelection)

        // Step 14: UPI PIN Required — STOP all automation
        transitionTo(IvrState.UPI_PIN_REQUIRED, "⚠️ UPI PIN REQUIRED — Automation stopped. Please enter your UPI PIN manually on the call.")

        // CRITICAL: We do NOT proceed further. The user must manually enter their UPI PIN.
        // The engine stops here and waits for the call to end naturally.
    }

    private fun placeCall(number: String) {
        try {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:${Uri.encode(number)}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(callIntent)
            Log.i(TAG, "Call intent sent for ${maskNumber(number)}")
        } catch (e: SecurityException) {
            log(IvrState.ERROR, "CALL_PHONE permission not granted")
            _currentState.value = IvrState.ERROR
            _errorMessage.value = "Phone call permission is required. Please grant the permission and try again."
            throw e
        } catch (e: Exception) {
            log(IvrState.ERROR, "Failed to place call: ${e.message}")
            _currentState.value = IvrState.ERROR
            _errorMessage.value = "Failed to place the call: ${e.message}"
            throw e
        }
    }

    private suspend fun waitForCallEnd() {
        // Wait until the first call ends (detected by CallStateReceiver)
        while (!isFirstCallCompleted) {
            delay(500)
        }
        log(_currentState.value, "First call has ended")
    }

    private suspend fun waitForCallback(): Boolean {
        return withTimeoutOrNull(config.callbackTimeoutMs) {
            while (!isCallbackReceived) {
                delay(500)
            }
            true
        } ?: false
    }

    private fun transitionTo(newState: IvrState, message: String) {
        val prevState = _currentState.value
        _currentState.value = newState
        log(newState, message)
        Log.i(TAG, "State: $prevState → $newState | $message")
    }

    private fun log(state: IvrState, message: String) {
        val entry = LogEntry(state = state, message = message)
        _logs.value = _logs.value + entry
    }

    /**
     * Masks phone numbers for safe logging.
     */
    private fun maskNumber(number: String): String {
        if (number.length <= 4) return "****"
        return "${number.take(2)}${"*".repeat(number.length - 4)}${number.takeLast(2)}"
    }

    // ── CallStateListener implementation ──────────────────────

    override fun onOutgoingCallStarted() {
        log(_currentState.value, "Outgoing call detected")
    }

    override fun onCallConnected() {
        log(_currentState.value, "Call connected")
    }

    override fun onCallEnded() {
        if (!isFirstCallCompleted) {
            isFirstCallCompleted = true
            log(_currentState.value, "First call ended — will wait for callback")
        } else {
            log(_currentState.value, "Subsequent call ended")
        }
    }

    override fun onIncomingCallRinging() {
        if (isFirstCallCompleted && _currentState.value == IvrState.WAITING_FOR_CALLBACK) {
            _currentState.value = IvrState.CALLBACK_RINGING
            log(IvrState.CALLBACK_RINGING, "Callback call ringing!")
        }
    }

    override fun onIncomingCallAnswered() {
        if (_currentState.value == IvrState.CALLBACK_RINGING ||
            _currentState.value == IvrState.WAITING_FOR_CALLBACK
        ) {
            isCallbackReceived = true
            _currentState.value = IvrState.CALLBACK_CONNECTED
            log(IvrState.CALLBACK_CONNECTED, "Callback answered")
        }
    }
}
