package com.flowpay.ui.screens.qr

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.flowpay.ui.components.PrimaryButton
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.util.ReceiptImageGenerator
import com.flowpay.viewmodel.QRUiState
import com.flowpay.viewmodel.QRViewModel

@Composable
fun MyQRScreen(
    viewModel: QRViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadMyQR()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "My QR Code",
                style = MaterialTheme.typography.titleMedium,
                color = FlowPayColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            SandboxBadge()
        }

        Spacer(modifier = Modifier.weight(1f))

        when (val state = uiState) {
            is QRUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            is QRUiState.Error -> {
                Text(
                    text = state.message,
                    color = FlowPayColors.ErrorRed,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            is QRUiState.Success -> {
                Text(
                    text = "@${state.handle}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = FlowPayColors.TextPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Image(
                    bitmap = state.qrCodeBitmap.asImageBitmap(),
                    contentDescription = "My FlowPay QR Code",
                    modifier = Modifier
                        .size(240.dp)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(16.dp))
                DemoLabel()
                Spacer(modifier = Modifier.weight(1f))
                PrimaryButton(
                    text = "Share QR",
                    onClick = { ReceiptImageGenerator.shareQrImage(context, state.qrCodeBitmap) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
