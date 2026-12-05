package com.flowpay.viewmodel;

import androidx.lifecycle.ViewModel;
import com.flowpay.util.QRCodeGenerator;
import dagger.hilt.android.lifecycle.HiltViewModel;
import kotlinx.coroutines.flow.StateFlow;
import javax.inject.Inject;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0003\b\u0007\u0018\u00002\u00020\u0001B\u0007\b\u0007\u00a2\u0006\u0002\u0010\u0002J\u0006\u0010\n\u001a\u00020\u000bJ\u000e\u0010\f\u001a\u00020\u000b2\u0006\u0010\r\u001a\u00020\u0005R\u0016\u0010\u0003\u001a\n\u0012\u0006\u0012\u0004\u0018\u00010\u00050\u0004X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u0019\u0010\u0006\u001a\n\u0012\u0006\u0012\u0004\u0018\u00010\u00050\u0007\u00a2\u0006\b\n\u0000\u001a\u0004\b\b\u0010\t\u00a8\u0006\u000e"}, d2 = {"Lcom/flowpay/viewmodel/ScanQRViewModel;", "Landroidx/lifecycle/ViewModel;", "()V", "_scannedHandle", "Lkotlinx/coroutines/flow/MutableStateFlow;", "", "scannedHandle", "Lkotlinx/coroutines/flow/StateFlow;", "getScannedHandle", "()Lkotlinx/coroutines/flow/StateFlow;", "clearScanned", "", "onQRScanned", "qrData", "app_debug"})
@dagger.hilt.android.lifecycle.HiltViewModel()
public final class ScanQRViewModel extends androidx.lifecycle.ViewModel {
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.MutableStateFlow<java.lang.String> _scannedHandle = null;
    @org.jetbrains.annotations.NotNull()
    private final kotlinx.coroutines.flow.StateFlow<java.lang.String> scannedHandle = null;
    
    @javax.inject.Inject()
    public ScanQRViewModel() {
        super();
    }
    
    @org.jetbrains.annotations.NotNull()
    public final kotlinx.coroutines.flow.StateFlow<java.lang.String> getScannedHandle() {
        return null;
    }
    
    public final void onQRScanned(@org.jetbrains.annotations.NotNull()
    java.lang.String qrData) {
    }
    
    public final void clearScanned() {
    }
}