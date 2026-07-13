package com.edgepay.ivr.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edgepay.ivr.engine.IvrFlowEngine
import com.edgepay.ivr.ui.theme.*
import com.edgepay.ivr.viewmodel.PaymentViewModel

/**
 * Payment screen with recipient number, amount input, and IVR flow status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: PaymentViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLogs: () -> Unit
) {
    val recipientNumber by viewModel.recipientNumber.collectAsState()
    val amount by viewModel.amount.collectAsState()
    val recipientError by viewModel.recipientError.collectAsState()
    val amountError by viewModel.amountError.collectAsState()
    val currentState by viewModel.engine.currentState.collectAsState()
    val errorMessage by viewModel.engine.errorMessage.collectAsState()
    val focusManager = LocalFocusManager.current

    val isFlowActive = currentState != IvrFlowEngine.IvrState.IDLE &&
            currentState != IvrFlowEngine.IvrState.ERROR &&
            currentState != IvrFlowEngine.IvrState.COMPLETED &&
            currentState != IvrFlowEngine.IvrState.CANCELLED

    val isUpiPinRequired = currentState == IvrFlowEngine.IvrState.UPI_PIN_REQUIRED

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Payment",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (!isFlowActive) onNavigateBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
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
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ── Input Section (visible when flow is idle) ────
            AnimatedVisibility(
                visible = !isFlowActive && !isUpiPinRequired,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    // Recipient Number Input
                    Text(
                        text = "Recipient Mobile Number",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = recipientNumber,
                        onValueChange = { viewModel.updateRecipientNumber(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter 10-digit mobile number") },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null)
                        },
                        trailingIcon = {
                            if (recipientNumber.length == 10) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Valid",
                                    tint = SuccessGreen
                                )
                            }
                        },
                        isError = recipientError != null,
                        supportingText = {
                            if (recipientError != null) {
                                Text(recipientError!!, color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("${recipientNumber.length}/10 digits")
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Amount Input
                    Text(
                        text = "Amount (₹)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { viewModel.updateAmount(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter amount") },
                        leadingIcon = {
                            Text(
                                "₹",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        },
                        isError = amountError != null,
                        supportingText = {
                            if (amountError != null) {
                                Text(amountError!!, color = MaterialTheme.colorScheme.error)
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Start Payment Button
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.startPayment()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            Icons.Default.Payment,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Start Payment",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Error from previous attempt
                    if (currentState == IvrFlowEngine.IvrState.ERROR && errorMessage != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = ErrorRed.copy(alpha = 0.1f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Error,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ErrorRed
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // ── Flow Progress (visible when flow is active) ──
            AnimatedVisibility(
                visible = isFlowActive || isUpiPinRequired,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // State indicator
                    FlowProgressIndicator(currentState)

                    Spacer(modifier = Modifier.height(24.dp))

                    // Current state description
                    Text(
                        text = stateDisplayName(currentState),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stateDescription(currentState),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // UPI PIN Warning
                    if (isUpiPinRequired) {
                        Spacer(modifier = Modifier.height(24.dp))
                        UpiPinWarningCard()
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Action buttons
                    if (isFlowActive && !isUpiPinRequired) {
                        OutlinedButton(
                            onClick = { viewModel.cancelPayment() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = ErrorRed
                            )
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cancel Payment")
                        }
                    }

                    if (currentState == IvrFlowEngine.IvrState.COMPLETED ||
                        currentState == IvrFlowEngine.IvrState.CANCELLED ||
                        currentState == IvrFlowEngine.IvrState.ERROR
                    ) {
                        Button(
                            onClick = { viewModel.resetFlow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("New Payment")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // View Logs button
                    TextButton(onClick = onNavigateToLogs) {
                        Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View Debug Logs")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FlowProgressIndicator(state: IvrFlowEngine.IvrState) {
    val isActive = state != IvrFlowEngine.IvrState.IDLE &&
            state != IvrFlowEngine.IvrState.ERROR &&
            state != IvrFlowEngine.IvrState.COMPLETED &&
            state != IvrFlowEngine.IvrState.CANCELLED

    val isUpiPin = state == IvrFlowEngine.IvrState.UPI_PIN_REQUIRED
    val isError = state == IvrFlowEngine.IvrState.ERROR
    val isCompleted = state == IvrFlowEngine.IvrState.COMPLETED

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val iconColor = when {
        isUpiPin -> WarningAmber
        isError -> ErrorRed
        isCompleted -> SuccessGreen
        else -> BrandGreen
    }

    val icon = when {
        isUpiPin -> Icons.Default.Lock
        isError -> Icons.Default.Error
        isCompleted -> Icons.Default.CheckCircle
        else -> Icons.Default.Phone
    }

    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(
                iconColor.copy(alpha = if (isActive && !isUpiPin) pulseAlpha * 0.15f else 0.15f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    iconColor.copy(alpha = if (isActive && !isUpiPin) pulseAlpha * 0.25f else 0.25f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun UpiPinWarningCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = WarningAmber.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Enter Your UPI PIN Manually",
                style = MaterialTheme.typography.titleMedium,
                color = WarningAmber,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "All automation has been stopped.\n" +
                        "Please switch to the active call and enter your UPI PIN using the phone keypad.\n\n" +
                        "Your PIN is NEVER captured, stored, or transmitted by this app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun stateDisplayName(state: IvrFlowEngine.IvrState): String = when (state) {
    IvrFlowEngine.IvrState.IDLE -> "Ready"
    IvrFlowEngine.IvrState.DIALING -> "Dialing..."
    IvrFlowEngine.IvrState.CALL_CONNECTED -> "Call Connected"
    IvrFlowEngine.IvrState.SENDING_MENU_SELECTION -> "Selecting Menu"
    IvrFlowEngine.IvrState.WAITING_AFTER_MENU -> "Processing..."
    IvrFlowEngine.IvrState.SENDING_RECIPIENT_NUMBER -> "Sending Number"
    IvrFlowEngine.IvrState.WAITING_AFTER_RECIPIENT -> "Processing..."
    IvrFlowEngine.IvrState.SENDING_AMOUNT -> "Sending Amount"
    IvrFlowEngine.IvrState.WAITING_AFTER_AMOUNT -> "Processing..."
    IvrFlowEngine.IvrState.SENDING_CONFIRMATION -> "Confirming"
    IvrFlowEngine.IvrState.WAITING_AFTER_CONFIRMATION -> "Processing..."
    IvrFlowEngine.IvrState.FIRST_CALL_ENDED -> "Call Ended"
    IvrFlowEngine.IvrState.WAITING_FOR_CALLBACK -> "Waiting for Callback"
    IvrFlowEngine.IvrState.CALLBACK_RINGING -> "Callback Ringing!"
    IvrFlowEngine.IvrState.CALLBACK_CONNECTED -> "Callback Connected"
    IvrFlowEngine.IvrState.NAVIGATING_CALLBACK_IVR -> "Navigating Callback"
    IvrFlowEngine.IvrState.UPI_PIN_REQUIRED -> "UPI PIN Required"
    IvrFlowEngine.IvrState.COMPLETED -> "Payment Complete"
    IvrFlowEngine.IvrState.ERROR -> "Error"
    IvrFlowEngine.IvrState.CANCELLED -> "Cancelled"
}

private fun stateDescription(state: IvrFlowEngine.IvrState): String = when (state) {
    IvrFlowEngine.IvrState.IDLE -> "Enter details and tap Start Payment."
    IvrFlowEngine.IvrState.DIALING -> "Placing the IVR call..."
    IvrFlowEngine.IvrState.CALL_CONNECTED -> "Connected. Waiting before sending menu selection..."
    IvrFlowEngine.IvrState.SENDING_MENU_SELECTION -> "Sending menu selection DTMF tone..."
    IvrFlowEngine.IvrState.WAITING_AFTER_MENU -> "Waiting for IVR to process menu selection..."
    IvrFlowEngine.IvrState.SENDING_RECIPIENT_NUMBER -> "Sending recipient mobile number..."
    IvrFlowEngine.IvrState.WAITING_AFTER_RECIPIENT -> "Waiting for IVR to process number..."
    IvrFlowEngine.IvrState.SENDING_AMOUNT -> "Sending payment amount..."
    IvrFlowEngine.IvrState.WAITING_AFTER_AMOUNT -> "Waiting for IVR to process amount..."
    IvrFlowEngine.IvrState.SENDING_CONFIRMATION -> "Sending confirmation..."
    IvrFlowEngine.IvrState.WAITING_AFTER_CONFIRMATION -> "Waiting for IVR to confirm..."
    IvrFlowEngine.IvrState.FIRST_CALL_ENDED -> "First IVR call has ended."
    IvrFlowEngine.IvrState.WAITING_FOR_CALLBACK -> "Waiting for the bank to call back..."
    IvrFlowEngine.IvrState.CALLBACK_RINGING -> "Callback is ringing! Answer the call."
    IvrFlowEngine.IvrState.CALLBACK_CONNECTED -> "Callback connected. Navigating IVR..."
    IvrFlowEngine.IvrState.NAVIGATING_CALLBACK_IVR -> "Navigating callback IVR menu..."
    IvrFlowEngine.IvrState.UPI_PIN_REQUIRED -> "Enter your UPI PIN manually on the call."
    IvrFlowEngine.IvrState.COMPLETED -> "The payment flow has completed successfully."
    IvrFlowEngine.IvrState.ERROR -> "An error occurred. Check logs for details."
    IvrFlowEngine.IvrState.CANCELLED -> "Payment was cancelled."
}
