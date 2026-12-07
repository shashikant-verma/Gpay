package com.flowpay.viewmodel;

import androidx.lifecycle.ViewModel;
import com.flowpay.data.models.Transaction;
import com.flowpay.data.models.UserSummary;
import com.flowpay.data.repository.TransactionRepository;
import com.flowpay.data.repository.UnauthorizedException;
import dagger.hilt.android.lifecycle.HiltViewModel;
import kotlinx.coroutines.flow.StateFlow;
import java.util.UUID;
import javax.inject.Inject;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\t\n\u0002\u0010\u000b\n\u0000\b\u0007\u0018\u00002\u00020\u0001B\u000f\b\u0007\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0002\u0010\u0004J\u0006\u0010\u0016\u001a\u00020\u0017J*\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u00072\u0006\u0010\u001b\u001a\u00020\u00072\u0006\u0010\u001c\u001a\u00020\u00072\n\b\u0002\u0010\u001d\u001a\u0004\u0018\u00010\u0007J\u0006\u0010\u001e\u001a\u00020\u0019J\u000e\u0010\u001f\u001a\u00020\u00192\u0006\u0010 \u001a\u00020\u0007J\u0010\u0010!\u001a\u00020\u00172\b\b\u0002\u0010\"\u001a\u00020#R\u0014\u0010\u0005\u001a\b\u0012\u0004\u0012\u00020\u00070\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0014\u0010\b\u001a\b\u0012\u0004\u0012\u00020\t0\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0014\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u000b0\u0006X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0017\u0010\f\u001a\b\u0012\u0004\u0012\u00020\u00070\r\u00a2\u0006\b\n\u0000\u001a\u0004\b\u000e\u0010\u000fR\u0010\u0010\u0010\u001a\u0004\u0018\u00010\u0007X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u0017\u0010\u0011\u001a\b\u0012\u0004\u0012\u00020\t0\r\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u000fR\u0010\u0010\u0013\u001a\u0004\u0018\u00010\u0007X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u0017\u0010\u0014\u001a\b\u0012\u0004\u0012\u00020\u000b0\r\u00a2\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u000fR\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006$"}, d2 = {"Lcom/flowpay/viewmodel/PaymentViewModel;", "Landroidx/lifecycle/ViewModel;", "transactionRepository", "Lcom/flowpay/data/repository/TransactionRepository;", "(Lcom/flowpay/data/repository/TransactionRepository;)V", "_availableBalance", "Lkotlinx/coroutines/flow/MutableStateFlow;", "", "_paymentState", "Lcom/flowpay/viewmodel/PaymentState;", "_recipientState", "Lcom/flowpay/viewmodel/RecipientLookupState;", "availableBalance", "Lkotlinx/coroutines/flow/StateFlow;", "getAvailableBalance", "()Lkotlinx/coroutines/flow/StateFlow;", "lastAttemptSignature", "paymentState", "getPaymentState", "pendingIdempotencyKey", "recipientState", "getRecipientState", "clearRecipientLookup", "", "initiatePayment", "Lkotlinx/coroutines/Job;", "recipientHandle", "amount", "pin", "description", "loadBalance", "lookupRecipient", "handle", "reset", "clearIdempotencyKey", "", "app_debug"})
@dagger.hilt.android.lifecycle.HiltViewModel()
public final class PaymentViewModel extends androidx.lifecycle.ViewModel {
    @org.jetbrains.annotations.NotNull()
    private final com.flowpay.data.repository.TransactionRepository transactionRepository = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.MutableStateFlow<com.flowpay.viewmodel.PaymentState> _paymentState = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.StateFlow<com.flowpay.viewmodel.PaymentState> paymentState = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.MutableStateFlow<java.lang.String> _availableBalance = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.StateFlow<java.lang.String> availableBalance = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.MutableStateFlow<com.flowpay.viewmodel.RecipientLookupState> _recipientState = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.StateFlow<com.flowpay.viewmodel.RecipientLookupState> recipientState = null;
    @org.jetbrains.annotations.Nullable()
    private java.lang.String pendingIdempotencyKey;
    @org.jetbrains.annotations.Nullable()
    private java.lang.String lastAttemptSignature;
    
    @javax.inject.Inject()
    public PaymentViewModel(@org.jetbrains.annotations.NotNull()
    com.flowpay.data.repository.TransactionRepository transactionRepository) {
        super();
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.flow.StateFlow<com.flowpay.viewmodel.PaymentState> getPaymentState() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.flow.StateFlow<java.lang.String> getAvailableBalance() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.flow.StateFlow<com.flowpay.viewmodel.RecipientLookupState> getRecipientState() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.Job loadBalance() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.Job lookupRecipient(@org.jetbrains.annotations.NotNull()
    java.lang.String handle) {
        return null;
    }
    
    public final void clearRecipientLookup() {
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.Job initiatePayment(@org.jetbrains.annotations.NotNull()
    java.lang.String recipientHandle, @org.jetbrains.annotations.NotNull()
    java.lang.String amount, @org.jetbrains.annotations.NotNull()
    java.lang.String pin, @org.jetbrains.annotations.Nullable()
    java.lang.String description) {
        return null;
    }
    
    public final void reset(boolean clearIdempotencyKey) {
    }
}