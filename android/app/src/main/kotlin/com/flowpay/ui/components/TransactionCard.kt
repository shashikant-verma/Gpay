package com.flowpay.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flowpay.data.models.Transaction
import com.flowpay.ui.theme.FlowPayColors

@Composable
fun TransactionCard(
    transaction: Transaction,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSent = transaction.type.equals("SENT", ignoreCase = true)
    val counterparty = if (isSent) transaction.recipientHandle else transaction.senderHandle
    val amountPrefix = if (isSent) "-" else "+"
    val amountColor = if (isSent) FlowPayColors.ErrorRed else FlowPayColors.SuccessGreen

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = FlowPayColors.CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSent) "Paid to $counterparty" else "Received from $counterparty",
                    style = MaterialTheme.typography.titleMedium,
                    color = FlowPayColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ref: ${transaction.referenceId ?: transaction.transactionId} • ${transaction.status}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlowPayColors.TextSecondary
                )
            }
            Text(
                text = "${amountPrefix}₹${transaction.amount}",
                style = MaterialTheme.typography.titleMedium,
                color = amountColor
            )
        }
    }
}
