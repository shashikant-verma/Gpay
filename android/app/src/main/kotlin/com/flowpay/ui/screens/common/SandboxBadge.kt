package com.flowpay.ui.screens.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flowpay.ui.theme.FlowPayColors

@Composable
fun SandboxBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = FlowPayColors.SandboxBg,
        border = BorderStroke(1.dp, FlowPayColors.WarningOrange)
    ) {
        Text(
            text = "SANDBOX MODE • NO REAL MONEY",
            style = MaterialTheme.typography.labelMedium,
            color = FlowPayColors.SandboxText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
