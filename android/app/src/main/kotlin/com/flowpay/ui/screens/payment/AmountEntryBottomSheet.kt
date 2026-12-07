package com.flowpay.ui.screens.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.flowpay.ui.components.PINInput
import com.flowpay.ui.components.PrimaryButton
import com.flowpay.ui.components.SecondaryButton
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.viewmodel.RecipientLookupState
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmountEntryBottomSheet(
    initialRecipientHandle: String,
    availableBalance: String,
    recipientState: RecipientLookupState,
    onLookupRecipient: (String) -> Unit,
    onConfirm: (recipientHandle: String, amount: String, pin: String, description: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var recipientHandle by remember { mutableStateOf(initialRecipientHandle) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialRecipientHandle) {
        if (initialRecipientHandle.isNotBlank()) {
            onLookupRecipient(initialRecipientHandle)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .background(FlowPayColors.BorderLight, RoundedCornerShape(2.dp))
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (initialRecipientHandle.isNotBlank()) {
                Text(
                    text = "Paying @$initialRecipientHandle",
                    style = MaterialTheme.typography.titleMedium,
                    color = FlowPayColors.TextPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = recipientHandle,
                        onValueChange = { recipientHandle = it },
                        label = { Text("Recipient Handle (e.g. jane_smith)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { onLookupRecipient(recipientHandle) }) {
                        Text("Verify")
                    }
                }
            }

            when (recipientState) {
                is RecipientLookupState.Loading -> {
                    Text(
                        text = "Verifying recipient...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlowPayColors.TextSecondary
                    )
                }
                is RecipientLookupState.Found -> {
                    Text(
                        text = "Verified: ${recipientState.recipient.name} (@${recipientState.recipient.handle})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlowPayColors.SuccessGreen
                    )
                }
                is RecipientLookupState.NotFound -> {
                    Text(
                        text = recipientState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlowPayColors.ErrorRed
                    )
                }
                is RecipientLookupState.Idle -> Unit
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Enter Amount") },
                prefix = { Text("₹") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Available: ₹$availableBalance",
                style = MaterialTheme.typography.bodyMedium,
                color = FlowPayColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            PINInput(
                pin = pin,
                onPinChange = { pin = it },
                label = "Confirm with 4-digit PIN"
            )

            if (!validationError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError!!,
                    color = FlowPayColors.ErrorRed,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            DemoLabel()
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                SecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                PrimaryButton(
                    text = "Confirm",
                    onClick = {
                        val parsedAmount = amount.toBigDecimalOrNull()
                        val parsedBalance = availableBalance.toBigDecimalOrNull()
                        when {
                            recipientHandle.isBlank() ->
                                validationError = "Enter recipient handle"
                            recipientState is RecipientLookupState.NotFound ->
                                validationError = recipientState.message
                            parsedAmount == null || parsedAmount <= BigDecimal.ZERO ->
                                validationError = "Enter a valid amount greater than 0"
                            parsedAmount > BigDecimal("100000.00") ->
                                validationError = "Maximum demo transfer is ₹100,000.00"
                            parsedBalance != null && parsedAmount > parsedBalance ->
                                validationError = "Insufficient virtual balance (₹$availableBalance)"
                            pin.length != 4 ->
                                validationError = "Enter your 4-digit PIN"
                            else -> {
                                validationError = null
                                onConfirm(recipientHandle, amount, pin, description.takeIf { it.isNotBlank() })
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
