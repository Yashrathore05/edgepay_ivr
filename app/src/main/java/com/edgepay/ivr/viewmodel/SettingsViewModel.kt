package com.edgepay.ivr.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgepay.ivr.data.IvrConfig
import com.edgepay.ivr.data.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the settings screen.
 * Manages IVR timing configuration with real-time DataStore persistence.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsDataStore = SettingsDataStore(application)

    val ivrConfig: StateFlow<IvrConfig> = settingsDataStore.ivrConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, IvrConfig.DEFAULT)

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    fun saveConfig(config: IvrConfig) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                settingsDataStore.saveConfig(config)
                _saveSuccess.value = true
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                settingsDataStore.resetToDefaults()
                _saveSuccess.value = true
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun dismissSaveSuccess() {
        _saveSuccess.value = false
    }
}
