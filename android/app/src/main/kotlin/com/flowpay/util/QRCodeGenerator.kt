package com.flowpay.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

object QRCodeGenerator {

    fun buildPayUri(handle: String): String {
        val cleaned = handle.trim().removePrefix("@")
        val normalized = if (cleaned.endsWith("@flowpay")) cleaned else "$cleaned@flowpay"
        return "flowpay://pay?pa=$normalized"
    }

    fun parseHandleFromUri(qrData: String): String? {
        if (!qrData.startsWith("flowpay://pay")) return null
        val query = qrData.substringAfter("?", missingDelimiterValue = "")
        val pa = query.split("&")
            .firstOrNull { it.startsWith("pa=") }
            ?.substringAfter("pa=")
            ?.trim()
        return pa?.takeIf { it.isNotBlank() }
    }

    fun generateQRCode(data: String, size: Int = 512): Bitmap {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }
}
