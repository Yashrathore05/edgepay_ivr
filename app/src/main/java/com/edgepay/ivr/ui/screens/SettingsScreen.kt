package com.edgepay.ivr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edgepay.ivr.data.IvrConfig
import com.edgepay.ivr.ui.theme.SuccessGreen
import com.edgepay.ivr.viewmodel.SettingsViewModel

/**
 * Settings screen for configuring IVR timing parameters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val currentConfig by viewModel.ivrConfig.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val saveSuccess by viewModel.saveSuccess.collectAsState()

    // Local mutable state for editing
    var ivrNumber by remember(currentConfig) { mutableStateOf(currentConfig.ivrPhoneNumber) }
    var delayConnect by remember(currentConfig) { mutableStateOf(currentConfig.delayAfterConnect.toString()) }
    var delayMenu by remember(currentConfig) { mutableStateOf(currentConfig.delayAfterMenuSelection.toString()) }
    var delayRecipient by remember(currentConfig) { mutableStateOf(currentConfig.delayAfterRecipientNumber.toString()) }
    var delayAmount by remember(currentConfig) { mutableStateOf(currentConfig.delayAfterAmount.toString()) }
    var delayConfirmation by remember(currentConfig) { mutableStateOf(currentConfig.delayAfterConfirmation.toString()) }
    var callbackTimeout by remember(currentConfig) { mutableStateOf(currentConfig.callbackTimeoutMs.toString()) }
    var toneDuration by remember(currentConfig) { mutableStateOf(currentConfig.dtmfToneDurationMs.toString()) }
    var interDigitGap by remember(currentConfig) { mutableStateOf(currentConfig.dtmfInterDigitGapMs.toString()) }
    var menuDigit by remember(currentConfig) { mutableStateOf(currentConfig.menuSelectionDigit) }
    var confirmDigit by remember(currentConfig) { mutableStateOf(currentConfig.confirmationDigit) }

    // Dismiss save success snackbar
    LaunchedEffect(saveSuccess) {
        if (saveSuccess) {
            kotlinx.coroutines.delay(2000)
            viewModel.dismissSaveSuccess()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Settings", fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.resetToDefaults() }
                    ) {
                        Text("Reset")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Save success indicator
            if (saveSuccess) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SuccessGreen.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                        Text("Settings saved", color = SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // ── IVR Number ───────────────────────────────
            SectionHeader("IVR Configuration")
            SettingField(
                label = "IVR Phone Number",
                value = ivrNumber,
                onValueChange = { ivrNumber = it },
                keyboardType = KeyboardType.Phone
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingField(
                    label = "Menu Digit",
                    value = menuDigit,
                    onValueChange = { if (it.length <= 1) menuDigit = it },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                SettingField(
                    label = "Confirm Digit",
                    value = confirmDigit,
                    onValueChange = { if (it.length <= 1) confirmDigit = it },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Delays ───────────────────────────────────
            SectionHeader("Timing Delays (milliseconds)")

            SettingField(
                label = "Delay after connect",
                value = delayConnect,
                onValueChange = { delayConnect = it },
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingField(
                label = "Delay after menu selection",
                value = delayMenu,
                onValueChange = { delayMenu = it },
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingField(
                label = "Delay after recipient number",
                value = delayRecipient,
                onValueChange = { delayRecipient = it },
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingField(
                label = "Delay after amount",
                value = delayAmount,
                onValueChange = { delayAmount = it },
                keyboardType = KeyboardType.Number
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingField(
                label = "Delay after confirmation",
                value = delayConfirmation,
                onValueChange = { delayConfirmation = it },
                keyboardType = KeyboardType.Number
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── DTMF Settings ────────────────────────────
            SectionHeader("DTMF Tone Settings")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingField(
                    label = "Tone Duration (ms)",
                    value = toneDuration,
                    onValueChange = { toneDuration = it },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                SettingField(
                    label = "Inter-digit Gap (ms)",
                    value = interDigitGap,
                    onValueChange = { interDigitGap = it },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Callback Timeout ─────────────────────────
            SectionHeader("Callback")

            SettingField(
                label = "Callback Timeout (ms)",
                value = callbackTimeout,
                onValueChange = { callbackTimeout = it },
                keyboardType = KeyboardType.Number
            )

            Spacer(modifier = Modifier.height(32.dp))

            // ── Save Button ──────────────────────────────
            Button(
                onClick = {
                    val newConfig = IvrConfig(
                        ivrPhoneNumber = ivrNumber.ifBlank { IvrConfig.DEFAULT.ivrPhoneNumber },
                        delayAfterConnect = delayConnect.toLongOrNull() ?: IvrConfig.DEFAULT.delayAfterConnect,
                        delayAfterMenuSelection = delayMenu.toLongOrNull() ?: IvrConfig.DEFAULT.delayAfterMenuSelection,
                        delayAfterRecipientNumber = delayRecipient.toLongOrNull() ?: IvrConfig.DEFAULT.delayAfterRecipientNumber,
                        delayAfterAmount = delayAmount.toLongOrNull() ?: IvrConfig.DEFAULT.delayAfterAmount,
                        delayAfterConfirmation = delayConfirmation.toLongOrNull() ?: IvrConfig.DEFAULT.delayAfterConfirmation,
                        callbackTimeoutMs = callbackTimeout.toLongOrNull() ?: IvrConfig.DEFAULT.callbackTimeoutMs,
                        dtmfToneDurationMs = toneDuration.toIntOrNull() ?: IvrConfig.DEFAULT.dtmfToneDurationMs,
                        dtmfInterDigitGapMs = interDigitGap.toLongOrNull() ?: IvrConfig.DEFAULT.dtmfInterDigitGapMs,
                        menuSelectionDigit = menuDigit.ifBlank { IvrConfig.DEFAULT.menuSelectionDigit },
                        confirmationDigit = confirmDigit.ifBlank { IvrConfig.DEFAULT.confirmationDigit }
                    )
                    viewModel.saveConfig(newConfig)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Settings", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
private fun SettingField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge
    )
}
