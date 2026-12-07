package com.flowpay.ui.screens.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowpay.data.models.Transaction
import com.flowpay.ui.components.PrimaryButton
import com.flowpay.ui.components.SecondaryButton
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.util.ReceiptImageGenerator

@Composable
fun ReceiptScreen(
    transaction: Transaction,
    onDone: () -> Unit
) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "SANDBOX • DEMO",
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.Center)
                .rotate(-45f)
                .alpha(0.08f),
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Payment Successful", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.weight(1f))
                SandboxBadge()
            }

            Spacer(modifier = Modifier.height(24.dp))

            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Success",
                tint = FlowPayColors.SuccessGreen,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("Demo Payment Sent", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = FlowPayColors.CardWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FlowPayColors.DemoBg)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "DEMO RECEIPT",
                            style = MaterialTheme.typography.labelMedium,
                            color = FlowPayColors.DemoText,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    val recipientDisplay = if (transaction.recipientHandle.startsWith("EXTERNAL UPI QR")) {
                        transaction.recipientHandle
                    } else {
                        "@${transaction.recipientHandle}"
                    }
                    ReceiptRow("Reference ID", transaction.referenceId ?: transaction.transactionId)
                    Spacer(modifier = Modifier.height(8.dp))
                    ReceiptRow("To", recipientDisplay)
                    Spacer(modifier = Modifier.height(8.dp))
                    ReceiptRow(
                        label = "Amount",
                        value = "₹${transaction.amount}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = FlowPayColors.SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ReceiptRow("Time", transaction.timestamp)

                    Spacer(modifier = Modifier.height(16.dp))
                    DemoLabel()
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            PrimaryButton(
                text = "Share Receipt",
                onClick = {
                    val bmp = ReceiptImageGenerator.generateReceiptImage(transaction)
                    ReceiptImageGenerator.shareReceiptImage(context, bmp)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            SecondaryButton(
                text = "Done",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FlowPayColors.TextSecondary)
        Spacer(modifier = Modifier.weight(1f))
        Text(value, style = style, color = color)
    }
}

@Composable
fun PaymentFailedScreen(
    error: String,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SandboxBadge()
        Spacer(modifier = Modifier.height(24.dp))
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Error",
            tint = FlowPayColors.ErrorRed,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("Payment Failed", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(error, style = MaterialTheme.typography.bodyMedium, color = FlowPayColors.TextSecondary)
        Spacer(modifier = Modifier.height(20.dp))
        DemoLabel()
        Spacer(modifier = Modifier.height(24.dp))
        PrimaryButton(text = "Try Again", onClick = onRetry, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        SecondaryButton(text = "Cancel", onClick = onCancel, modifier = Modifier.fillMaxWidth())
    }
}
