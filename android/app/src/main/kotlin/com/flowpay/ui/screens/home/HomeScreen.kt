package com.flowpay.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.flowpay.ui.components.TransactionCard
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.viewmodel.HomeUiState
import com.flowpay.viewmodel.HomeViewModel

private data class QuickAction(val title: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    refreshTrigger: Int,
    onSendMoney: () -> Unit,
    onScanQr: () -> Unit,
    onMyQr: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onTransactionClick: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(refreshTrigger) {
        viewModel.loadDashboard()
    }

    LaunchedEffect(uiState) {
        if (uiState is HomeUiState.Unauthorized) {
            onSignedOut()
        }
    }

    val quickActions = listOf(
        QuickAction("Send Money", Icons.AutoMirrored.Filled.Send, onSendMoney),
        QuickAction("Scan QR", Icons.Default.QrCodeScanner, onScanQr),
        QuickAction("My QR", Icons.Default.QrCode, onMyQr),
        QuickAction("History", Icons.AutoMirrored.Filled.List, onNavigateToTransactions)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FlowPay",
                style = MaterialTheme.typography.headlineSmall,
                color = FlowPayColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            SandboxBadge()
            IconButton(onClick = { viewModel.signOut(onSignedOut) }) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is HomeUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            is HomeUiState.Unauthorized -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            is HomeUiState.Error -> {
                Text(
                    text = state.message,
                    color = FlowPayColors.ErrorRed,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { viewModel.loadDashboard() }) {
                    Text("Retry")
                }
            }
            is HomeUiState.Success -> {
                BalanceCard(handle = state.handle, balance = state.balance)

                Spacer(modifier = Modifier.height(16.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(quickActions) { action ->
                        Card(
                            onClick = action.onClick,
                            colors = CardDefaults.cardColors(containerColor = FlowPayColors.CardWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.title,
                                    tint = FlowPayColors.PrimaryBlue
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = action.title, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        color = FlowPayColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onNavigateToTransactions) {
                        Text("View All")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.transactions.isEmpty()) {
                        item {
                            Text(
                                text = "No demo transactions yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlowPayColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(state.transactions, key = { it.transactionId }) { tx ->
                            TransactionCard(
                                transaction = tx,
                                onClick = { onTransactionClick(tx.referenceId ?: tx.transactionId) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        DemoLabel()
    }
}
