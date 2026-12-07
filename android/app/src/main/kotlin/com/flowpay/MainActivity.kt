package com.flowpay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.flowpay.ui.screens.auth.SigninScreen
import com.flowpay.ui.screens.auth.SignupScreen
import com.flowpay.ui.screens.home.HomeScreen
import com.flowpay.ui.screens.home.TransactionDetailScreen
import com.flowpay.ui.screens.home.TransactionListScreen
import com.flowpay.ui.screens.payment.AmountEntryBottomSheet
import com.flowpay.ui.screens.payment.PaymentFailedScreen
import com.flowpay.ui.screens.payment.ProcessingAnimation
import com.flowpay.ui.screens.payment.ReceiptScreen
import com.flowpay.ui.screens.qr.ExternalUpiPreviewScreen
import com.flowpay.ui.screens.qr.MyQRScreen
import com.flowpay.ui.screens.qr.ScanQRScreen
import com.flowpay.ui.theme.FlowPayTheme
import com.flowpay.viewmodel.AuthViewModel
import com.flowpay.viewmodel.ExternalUpiState
import com.flowpay.viewmodel.ExternalUpiViewModel
import com.flowpay.viewmodel.HomeViewModel
import com.flowpay.viewmodel.PaymentState
import com.flowpay.viewmodel.PaymentViewModel
import com.flowpay.viewmodel.QRViewModel
import com.flowpay.viewmodel.ScanQRViewModel
import com.flowpay.viewmodel.TransactionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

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
    val authViewModel: AuthViewModel = hiltViewModel()
    val paymentViewModel: PaymentViewModel = hiltViewModel()
    val externalUpiViewModel: ExternalUpiViewModel = hiltViewModel()
    val paymentState by paymentViewModel.paymentState.collectAsState()
    val externalUpiState by externalUpiViewModel.uiState.collectAsState()
    val availableBalance by paymentViewModel.availableBalance.collectAsState()
    val recipientState by paymentViewModel.recipientState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var startDestination by remember { mutableStateOf<String?>(null) }
    var showAmountSheet by remember { mutableStateOf(false) }
    var pendingRecipientHandle by remember { mutableStateOf("") }
    var homeRefreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        startDestination = if (authViewModel.hasActiveSession()) "home" else "signin"
    }

    if (startDestination == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(navController = navController, startDestination = startDestination!!) {
        composable("signin") {
            val viewModel: AuthViewModel = hiltViewModel()
            SigninScreen(
                viewModel = viewModel,
                onNavigateToHome = {
                    homeRefreshTrigger++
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
                    homeRefreshTrigger++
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
                refreshTrigger = homeRefreshTrigger,
                onSendMoney = {
                    pendingRecipientHandle = ""
                    paymentViewModel.reset(clearIdempotencyKey = true)
                    paymentViewModel.clearRecipientLookup()
                    paymentViewModel.loadBalance()
                    showAmountSheet = true
                },
                onScanQr = { navController.navigate("scan_qr") },
                onMyQr = { navController.navigate("my_qr") },
                onNavigateToTransactions = { navController.navigate("transactions") },
                onTransactionClick = { referenceId ->
                    navController.navigate("transaction_detail/$referenceId")
                },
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
                onTransactionClick = { referenceId ->
                    navController.navigate("transaction_detail/$referenceId")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "transaction_detail/{referenceId}",
            arguments = listOf(navArgument("referenceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val referenceId = backStackEntry.arguments?.getString("referenceId").orEmpty()
            val viewModel: TransactionViewModel = hiltViewModel()
            TransactionDetailScreen(
                referenceId = referenceId,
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
                onFlowPayScanned = { handle ->
                    navController.popBackStack()
                    pendingRecipientHandle = handle
                    paymentViewModel.reset(clearIdempotencyKey = true)
                    paymentViewModel.clearRecipientLookup()
                    paymentViewModel.loadBalance()
                    showAmountSheet = true
                },
                onExternalUpiScanned = { upiData ->
                    navController.popBackStack()
                    externalUpiViewModel.startPreview(upiData)
                    navController.navigate("external_upi_flow")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("external_upi_flow") {
            when (val state = externalUpiState) {
                is ExternalUpiState.Preview -> ExternalUpiPreviewScreen(
                    data = state.data,
                    onContinue = { amount -> externalUpiViewModel.confirmSimulation(amount) },
                    onCancel = {
                        externalUpiViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is ExternalUpiState.Processing -> ProcessingAnimation()
                is ExternalUpiState.Success -> ReceiptScreen(
                    transaction = state.transaction,
                    onDone = {
                        externalUpiViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is ExternalUpiState.Error -> PaymentFailedScreen(
                    error = state.message,
                    onRetry = { externalUpiViewModel.retryPreview() },
                    onCancel = {
                        externalUpiViewModel.reset()
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is ExternalUpiState.Idle -> Unit
            }
        }
        composable("payment_flow") {
            when (val state = paymentState) {
                is PaymentState.Processing -> ProcessingAnimation()
                is PaymentState.Success -> ReceiptScreen(
                    transaction = state.transaction,
                    onDone = {
                        paymentViewModel.reset(clearIdempotencyKey = true)
                        homeRefreshTrigger++
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is PaymentState.Error -> PaymentFailedScreen(
                    error = state.message,
                    onRetry = {
                        paymentViewModel.reset(clearIdempotencyKey = false)
                        navController.popBackStack("home", inclusive = false)
                        showAmountSheet = true
                    },
                    onCancel = {
                        paymentViewModel.reset(clearIdempotencyKey = true)
                        navController.popBackStack("home", inclusive = false)
                    }
                )
                is PaymentState.Unauthorized -> {
                    LaunchedEffect(state) {
                        coroutineScope.launch {
                            authViewModel.clearSession()
                            paymentViewModel.reset(clearIdempotencyKey = true)
                            navController.navigate("signin") {
                                popUpTo("home") { inclusive = true }
                            }
                        }
                    }
                }
                is PaymentState.Idle -> Unit
            }
        }
    }

    if (showAmountSheet) {
        AmountEntryBottomSheet(
            initialRecipientHandle = pendingRecipientHandle,
            availableBalance = availableBalance,
            recipientState = recipientState,
            onLookupRecipient = { handle -> paymentViewModel.lookupRecipient(handle) },
            onConfirm = { recipientHandle, amount, pin, description ->
                showAmountSheet = false
                paymentViewModel.initiatePayment(recipientHandle, amount, pin, description)
                navController.navigate("payment_flow")
            },
            onDismiss = {
                paymentViewModel.reset(clearIdempotencyKey = true)
                showAmountSheet = false
            }
        )
    }
}
