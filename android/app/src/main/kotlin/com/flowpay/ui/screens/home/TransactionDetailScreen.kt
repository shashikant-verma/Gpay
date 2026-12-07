package com.flowpay.ui.screens.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.viewmodel.TransactionDetailState
import com.flowpay.viewmodel.TransactionViewModel

@Composable
fun TransactionDetailScreen(
    referenceId: String,
    viewModel: TransactionViewModel,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsState()

    LaunchedEffect(referenceId) {
        viewModel.loadDetail(referenceId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Transaction Details",
                style = MaterialTheme.typography.headlineSmall,
                color = FlowPayColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            SandboxBadge()
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = detailState) {
            is TransactionDetailState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            is TransactionDetailState.Error -> {
                Text(text = state.message, color = FlowPayColors.ErrorRed)
            }
            is TransactionDetailState.Success -> {
                val tx = state.detail
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = FlowPayColors.CardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "₹${tx.amount}",
                            style = MaterialTheme.typography.displayLarge,
                            color = if (tx.type == "SENT") FlowPayColors.ErrorRed else FlowPayColors.SuccessGreen
                        )
                        Text(
                            text = "${tx.type} • ${tx.status}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlowPayColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        DetailRow("Reference ID", tx.referenceId)
                        DetailRow("From", "@${tx.senderHandle}")
                        DetailRow("To", "@${tx.recipientHandle}")
                        if (!tx.description.isNullOrBlank()) {
                            DetailRow("Note", tx.description)
                        }
                        DetailRow("Time", tx.timestamp)
                        if (tx.type == "SENT" && !tx.senderBalanceAfter.isNullOrBlank()) {
                            DetailRow("Your Balance After", "₹${tx.senderBalanceAfter}")
                        } else if (tx.type == "RECEIVED" && !tx.recipientBalanceAfter.isNullOrBlank()) {
                            DetailRow("Your Balance After", "₹${tx.recipientBalanceAfter}")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        DemoLabel()
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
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
