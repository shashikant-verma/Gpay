package com.flowpay.ui.screens.payment

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors

@Composable
fun ProcessingAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "processing_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SandboxBadge()
        Spacer(modifier = Modifier.height(32.dp))
        Box(
            modifier = Modifier
                .size(64.dp)
                .rotate(rotation)
                .border(4.dp, FlowPayColors.PrimaryBlue, CircleShape)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Processing Demo Payment...",
            style = MaterialTheme.typography.headlineSmall,
            color = FlowPayColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(24.dp))
        DemoLabel()
    }
}
