package com.flowpay.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.flowpay.ui.components.PINInput
import com.flowpay.ui.components.PrimaryButton
import com.flowpay.ui.screens.common.DemoLabel
import com.flowpay.ui.screens.common.SandboxBadge
import com.flowpay.ui.theme.FlowPayColors
import com.flowpay.ui.theme.FlowPayTheme
import com.flowpay.viewmodel.AuthUiState
import com.flowpay.viewmodel.AuthViewModel

@Composable
fun SignupScreen(
    viewModel: AuthViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToSignin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.SignupSuccess) {
            viewModel.resetState()
            onNavigateToHome()
        }
    }

    SignupContent(
        uiState = uiState,
        onSignup = { name, phone, pin -> viewModel.signup(name, phone, pin) },
        onNavigateToSignin = onNavigateToSignin
    )
}

@Composable
fun SignupContent(
    uiState: AuthUiState,
    onSignup: (name: String, phone: String, pin: String) -> Unit,
    onNavigateToSignin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Create Account",
                style = MaterialTheme.typography.headlineSmall,
                color = FlowPayColors.TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            SandboxBadge()
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number (+919876543210)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        PINInput(
            pin = pin,
            onPinChange = { pin = it },
            label = "Create a 4-digit PIN"
        )

        Spacer(modifier = Modifier.height(16.dp))

        PINInput(
            pin = confirmPin,
            onPinChange = { confirmPin = it },
            label = "Confirm PIN"
        )

        val errorText = validationError ?: (uiState as? AuthUiState.Error)?.message
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorText,
                color = FlowPayColors.ErrorRed,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "Get ₹10,000 Virtual Balance",
            isLoading = uiState is AuthUiState.Loading,
            onClick = {
                when {
                    name.trim().length < 2 -> validationError = "Name must be at least 2 characters"
                    !phone.trim().startsWith("+") || phone.trim().length < 11 ->
                        validationError = "Enter phone number starting with + and country code"
                    pin.length != 4 -> validationError = "PIN must be 4 digits"
                    pin != confirmPin -> validationError = "PINs do not match"
                    else -> {
                        validationError = null
                        onSignup(name, phone, pin)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onNavigateToSignin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Already have an account? Sign In")
        }

        Spacer(modifier = Modifier.height(16.dp))
        DemoLabel()
    }
}

@Preview(showBackground = true)
@Composable
private fun SignupScreenPreview() {
    FlowPayTheme {
        SignupContent(
            uiState = AuthUiState.Initial,
            onSignup = { _, _, _ -> },
            onNavigateToSignin = {}
        )
    }
}
