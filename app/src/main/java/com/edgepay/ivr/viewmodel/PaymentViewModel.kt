package com.edgepay.ivr.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgepay.ivr.data.IvrConfig
import com.edgepay.ivr.data.SettingsDataStore
import com.edgepay.ivr.engine.IvrFlowEngine
import com.edgepay.ivr.service.DtmfService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the payment flow screen.
 * Manages user input, IVR engine state, and payment lifecycle.
 */
class PaymentViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsDataStore = SettingsDataStore(application)
    private val dtmfService = DtmfService(application)
    val engine = IvrFlowEngine(application, dtmfService)

    // IVR config from DataStore
    val ivrConfig: StateFlow<IvrConfig> = settingsDataStore.ivrConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, IvrConfig.DEFAULT)

    // User input state
    private val _recipientNumber = MutableStateFlow("")
    val recipientNumber: StateFlow<String> = _recipientNumber.asStateFlow()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    // Validation state
    private val _recipientError = MutableStateFlow<String?>(null)
    val recipientError: StateFlow<String?> = _recipientError.asStateFlow()

    private val _amountError = MutableStateFlow<String?>(null)
    val amountError: StateFlow<String?> = _amountError.asStateFlow()

    fun updateRecipientNumber(number: String) {
        // Allow only digits, max 10
        val filtered = number.filter { it.isDigit() }.take(10)
        _recipientNumber.value = filtered
        _recipientError.value = null
    }

    fun updateAmount(value: String) {
        // Allow only digits, max 6 (up to ₹999999)
        val filtered = value.filter { it.isDigit() }.take(6)
        _amount.value = filtered
        _amountError.value = null
    }

    /**
     * Validates inputs and starts the payment flow.
     * Returns true if validation passed and flow started.
     */
    fun startPayment(): Boolean {
        val recipient = _recipientNumber.value
        val amt = _amount.value

        // Validate recipient
        if (recipient.length != 10) {
            _recipientError.value = "Enter a valid 10-digit mobile number"
            return false
        }
        if (!recipient.first().let { it in '6'..'9' }) {
            _recipientError.value = "Mobile number must start with 6-9"
            return false
        }

        // Validate amount
        if (amt.isEmpty()) {
            _amountError.value = "Enter an amount"
            return false
        }
        val amountInt = amt.toIntOrNull() ?: 0
        if (amountInt < 1) {
            _amountError.value = "Amount must be at least ₹1"
            return false
        }
        if (amountInt > 100000) {
            _amountError.value = "Amount cannot exceed ₹1,00,000"
            return false
        }

        // Start the flow
        engine.startPayment(recipient, amt, ivrConfig.value)
        return true
    }

    fun cancelPayment() {
        engine.cancelFlow()
    }

    fun resetFlow() {
        engine.reset()
        _recipientNumber.value = ""
        _amount.value = ""
        _recipientError.value = null
        _amountError.value = null
    }

    override fun onCleared() {
        super.onCleared()
        dtmfService.release()
        engine.cancelFlow()
    }
}
