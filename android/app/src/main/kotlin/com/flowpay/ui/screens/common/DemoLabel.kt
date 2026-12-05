package com.flowpay.ui.screens.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.flowpay.ui.theme.FlowPayColors

@Composable
fun DemoLabel(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = FlowPayColors.DemoBg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = "DEMO TRANSACTION — SIMULATED FUNDS ONLY",
            style = MaterialTheme.typography.labelMedium,
            color = FlowPayColors.DemoText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
