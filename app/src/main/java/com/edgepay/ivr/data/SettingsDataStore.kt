package com.edgepay.ivr.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ivr_settings")

/**
 * Persists IVR timing configuration using Jetpack DataStore.
 * All timing values are stored in milliseconds.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val IVR_PHONE_NUMBER = stringPreferencesKey("ivr_phone_number")
        val DELAY_AFTER_CONNECT = longPreferencesKey("delay_after_connect")
        val DELAY_AFTER_MENU = longPreferencesKey("delay_after_menu")
        val DELAY_AFTER_RECIPIENT = longPreferencesKey("delay_after_recipient")
        val DELAY_AFTER_AMOUNT = longPreferencesKey("delay_after_amount")
        val DELAY_AFTER_CONFIRMATION = longPreferencesKey("delay_after_confirmation")
        val CALLBACK_TIMEOUT = longPreferencesKey("callback_timeout")
        val DTMF_TONE_DURATION = intPreferencesKey("dtmf_tone_duration")
        val DTMF_INTER_DIGIT_GAP = longPreferencesKey("dtmf_inter_digit_gap")
        val MENU_SELECTION_DIGIT = stringPreferencesKey("menu_selection_digit")
        val CONFIRMATION_DIGIT = stringPreferencesKey("confirmation_digit")
    }

    val ivrConfigFlow: Flow<IvrConfig> = context.dataStore.data.map { prefs ->
        IvrConfig(
            ivrPhoneNumber = prefs[Keys.IVR_PHONE_NUMBER] ?: IvrConfig.DEFAULT.ivrPhoneNumber,
            delayAfterConnect = prefs[Keys.DELAY_AFTER_CONNECT] ?: IvrConfig.DEFAULT.delayAfterConnect,
            delayAfterMenuSelection = prefs[Keys.DELAY_AFTER_MENU] ?: IvrConfig.DEFAULT.delayAfterMenuSelection,
            delayAfterRecipientNumber = prefs[Keys.DELAY_AFTER_RECIPIENT] ?: IvrConfig.DEFAULT.delayAfterRecipientNumber,
            delayAfterAmount = prefs[Keys.DELAY_AFTER_AMOUNT] ?: IvrConfig.DEFAULT.delayAfterAmount,
            delayAfterConfirmation = prefs[Keys.DELAY_AFTER_CONFIRMATION] ?: IvrConfig.DEFAULT.delayAfterConfirmation,
            callbackTimeoutMs = prefs[Keys.CALLBACK_TIMEOUT] ?: IvrConfig.DEFAULT.callbackTimeoutMs,
            dtmfToneDurationMs = prefs[Keys.DTMF_TONE_DURATION] ?: IvrConfig.DEFAULT.dtmfToneDurationMs,
            dtmfInterDigitGapMs = prefs[Keys.DTMF_INTER_DIGIT_GAP] ?: IvrConfig.DEFAULT.dtmfInterDigitGapMs,
            menuSelectionDigit = prefs[Keys.MENU_SELECTION_DIGIT] ?: IvrConfig.DEFAULT.menuSelectionDigit,
            confirmationDigit = prefs[Keys.CONFIRMATION_DIGIT] ?: IvrConfig.DEFAULT.confirmationDigit
        )
    }

    suspend fun saveConfig(config: IvrConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IVR_PHONE_NUMBER] = config.ivrPhoneNumber
            prefs[Keys.DELAY_AFTER_CONNECT] = config.delayAfterConnect
            prefs[Keys.DELAY_AFTER_MENU] = config.delayAfterMenuSelection
            prefs[Keys.DELAY_AFTER_RECIPIENT] = config.delayAfterRecipientNumber
            prefs[Keys.DELAY_AFTER_AMOUNT] = config.delayAfterAmount
            prefs[Keys.DELAY_AFTER_CONFIRMATION] = config.delayAfterConfirmation
            prefs[Keys.CALLBACK_TIMEOUT] = config.callbackTimeoutMs
            prefs[Keys.DTMF_TONE_DURATION] = config.dtmfToneDurationMs
            prefs[Keys.DTMF_INTER_DIGIT_GAP] = config.dtmfInterDigitGapMs
            prefs[Keys.MENU_SELECTION_DIGIT] = config.menuSelectionDigit
            prefs[Keys.CONFIRMATION_DIGIT] = config.confirmationDigit
        }
    }

    suspend fun resetToDefaults() {
        saveConfig(IvrConfig.DEFAULT)
    }
}
