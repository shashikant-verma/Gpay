package com.flowpay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.flowpay.ui.screens.auth.SigninScreen
import com.flowpay.ui.screens.auth.SignupScreen
import com.flowpay.ui.screens.home.HomeScreen
import com.flowpay.ui.screens.home.TransactionListScreen
import com.flowpay.ui.screens.payment.AmountEntryBottomSheet
import com.flowpay.ui.screens.payment.PaymentFailedScreen
import com.flowpay.ui.screens.payment.ProcessingAnimation
import com.flowpay.ui.screens.payment.ReceiptScreen
import com.flowpay.ui.screens.qr.MyQRScreen
import com.flowpay.ui.screens.qr.ScanQRScreen
import com.flowpay.ui.theme.FlowPayTheme
import com.flowpay.viewmodel.AuthViewModel
import com.flowpay.viewmodel.HomeViewModel
import com.flowpay.viewmodel.PaymentState
import com.flowpay.viewmodel.PaymentViewModel
import com.flowpay.viewmodel.QRViewModel
import com.flowpay.viewmodel.ScanQRViewModel
import com.flowpay.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FlowPayTheme {
                val navController = rememberNavController()
                FlowPayNavGraph(navController = navController)
            }
        }
    }
}

@Composable
fun FlowPayNavGraph(navController: NavHostController) {
    val paymentViewModel: PaymentViewModel = hiltViewModel()
    val paymentState by paymentViewModel.paymentState.collectAsState()
    val availableBalance by paymentViewModel.availableBalance.collectAsState()

    var showAmountSheet by remember { mutableStateOf(false) }
    var pendingRecipientHandle by remember { mutableStateOf("") }

    NavHost(navController = navController, startDestination = "signin") {
        composable("signin") {
            val viewModel: AuthViewModel = hiltViewModel()
            SigninScreen(
                viewModel = viewModel,
                onNavigateToHome = {
                    navController.navigate("home") {
                        popUpTo("signin") { inclusive = true }
                    }
                },
                onNavigateToSignup = { navController.navigate("signup") }
            )
        }
        composable("signup") {
            val viewModel: AuthViewModel = hiltViewModel()
            SignupScreen(
                viewModel = viewModel,
                onNavigateToHome = {
                    navController.navigate("home") {
                        popUpTo("signin") { inclusive = true }
                    }
                },
                onNavigateToSignin = { navController.popBackStack() }
            )
        }
        composable("home") {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onSendMoney = {
                    pendingRecipientHandle = ""
                    paymentViewModel.loadBalance()
                    showAmountSheet = true
                },
                onScanQr = { navController.navigate("scan_qr") },
                onMyQr = { navController.navigate("my_qr") },
                onNavigateToTransactions = { navController.navigate("transactions") },
                onSignedOut = {
                    navController.navigate("signin") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }
        composable("transactions") {
            val viewModel: TransactionViewModel = hiltViewModel()
            TransactionListScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("my_qr") {
            val viewModel: QRViewModel = hiltViewModel()
            MyQRScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("scan_qr") {
            val viewModel: ScanQRViewModel = hiltViewModel()
            ScanQRScreen(
                viewModel = viewModel,
                onHandleScanned = { handle ->
                    navController.popBackStack()
                    pendingRecipientHandle = handle
                    paymentViewModel.loadBalance()
                    showAmountSheet = true
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("payment_flow") {
            when (val state = paymentState) {
                is PaymentState.Processing -> ProcessingAnimation()
                is PaymentState.Success -> ReceiptScreen(
                    transaction = state.transaction,
                    onDone = {
                        paymentViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is PaymentState.Error -> PaymentFailedScreen(
                    error = state.message,
                    onRetry = {
                        paymentViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                        showAmountSheet = true
                    },
                    onCancel = {
                        paymentViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is PaymentState.Idle -> Unit
            }
        }
    }

    if (showAmountSheet) {
        AmountEntryBottomSheet(
            initialRecipientHandle = pendingRecipientHandle,
            availableBalance = availableBalance,
            onConfirm = { recipientHandle, amount, pin ->
                showAmountSheet = false
                paymentViewModel.initiatePayment(recipientHandle, amount, pin)
                navController.navigate("payment_flow")
            },
            onDismiss = { showAmountSheet = false }
        )
    }
}
