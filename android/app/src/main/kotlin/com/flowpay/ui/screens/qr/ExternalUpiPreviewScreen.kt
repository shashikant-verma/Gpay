package com.flowpay.ui.screens.qr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.flowpay.ui.components.PrimaryButton
import com.flowpay.ui.components.SecondaryButton
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.util.UpiPaymentData

@Composable
fun ExternalUpiPreviewScreen(
    data: UpiPaymentData,
    onContinue: (amount: String) -> Unit,
    onCancel: () -> Unit
) {
    val isAmountLocked = !data.amount.isNullOrBlank()
    var amount by remember(data) { mutableStateOf(data.amount.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel")
            }
            Text(
                text = "External QR Preview",
                style = MaterialTheme.typography.titleMedium,
                color = FlowPayColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            SandboxBadge()
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = FlowPayColors.SandboxBg,
            border = BorderStroke(1.dp, FlowPayColors.WarningOrange)
        ) {
            Text(
                text = "EXTERNAL UPI QR — UNVERIFIED",
                style = MaterialTheme.typography.titleMedium,
                color = FlowPayColors.SandboxText,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = FlowPayColors.CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PreviewField("Masked UPI ID", data.maskedUpiId)
                if (!data.payeeName.isNullOrBlank()) {
                    PreviewField("Payee Name (Unverified)", data.payeeName)
                }
                PreviewField("Currency", data.currency)
                if (!data.merchantCategory.isNullOrBlank()) {
                    PreviewField("Merchant Category", data.merchantCategory)
                }
                if (!data.note.isNullOrBlank()) {
                    PreviewField("Note", data.note)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { if (!isAmountLocked) amount = it },
            readOnly = isAmountLocked,
            label = {
                Text(if (isAmountLocked) "Amount from QR (Fixed)" else "Enter Simulated Amount")
            },
            prefix = { Text("₹") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        if (!validationError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = validationError!!,
                color = FlowPayColors.ErrorRed,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Sandbox Warning: This external UPI QR is simulated locally inside FlowPay. " +
                "No real money will be moved, and the QR owner will not receive any funds or notifications.",
            style = MaterialTheme.typography.bodyMedium,
            color = FlowPayColors.TextSecondary
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(16.dp))

        DemoLabel()
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            PrimaryButton(
                text = "Continue",
                onClick = {
                    val parsed = amount.trim().toBigDecimalOrNull()
                    if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                        parsed > java.math.BigDecimal("100000.00")
                    ) {
                        validationError = "Enter a valid simulated amount between ₹0.01 and ₹100,000.00"
                    } else {
                        validationError = null
                        onContinue(amount.trim())
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PreviewField(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FlowPayColors.TextSecondary)
        Spacer(modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = FlowPayColors.TextPrimary)
    }
}
