package com.flowpay.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import androidx.core.content.FileProvider;
import com.flowpay.data.models.Transaction;
import java.io.File;
import java.io.FileOutputStream;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\b\u00c7\u0002\u0018\u00002\u00020\u0001B\u0007\b\u0002\u00a2\u0006\u0002\u0010\u0002J\u000e\u0010\u0003\u001a\u00020\u00042\u0006\u0010\u0005\u001a\u00020\u0006J\u0016\u0010\u0007\u001a\u00020\b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\u0004J\u0016\u0010\f\u001a\u00020\b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\u0004\u00a8\u0006\r"}, d2 = {"Lcom/flowpay/util/ReceiptImageGenerator;", "", "()V", "generateReceiptImage", "Landroid/graphics/Bitmap;", "transaction", "Lcom/flowpay/data/models/Transaction;", "shareQrImage", "", "context", "Landroid/content/Context;", "bitmap", "shareReceiptImage", "app_debug"})
public final class ReceiptImageGenerator {
    @org.jetbrains.annotations.NotNull()
    public static final com.flowpay.util.ReceiptImageGenerator INSTANCE = null;
    
    private ReceiptImageGenerator() {
        super();
    }
    
    @org.jetbrains.annotations.NotNull()
    public final android.graphics.Bitmap generateReceiptImage(@org.jetbrains.annotations.NotNull()
    com.flowpay.data.models.Transaction transaction) {
        return null;
    }
    
    public final void shareReceiptImage(@org.jetbrains.annotations.NotNull()
    android.content.Context context, @org.jetbrains.annotations.NotNull()
    android.graphics.Bitmap bitmap) {
    }
    
    public final void shareQrImage(@org.jetbrains.annotations.NotNull()
    android.content.Context context, @org.jetbrains.annotations.NotNull()
    android.graphics.Bitmap bitmap) {
    }
}