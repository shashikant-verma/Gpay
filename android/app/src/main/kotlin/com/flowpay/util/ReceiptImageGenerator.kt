package com.flowpay.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.flowpay.data.models.Transaction
import java.io.File
import java.io.FileOutputStream

object ReceiptImageGenerator {

    fun generateReceiptImage(transaction: Transaction): Bitmap {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // White background
        canvas.drawColor(Color.WHITE)

        // Top sandbox banner
        paint.color = Color.parseColor("#FEF3C7")
        canvas.drawRect(0f, 0f, width.toFloat(), 120f, paint)
        paint.color = Color.parseColor("#92400E")
        paint.textSize = 36f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("SANDBOX MODE • NO REAL MONEY", width / 2f, 75f, paint)

        // Header
        paint.color = Color.parseColor("#2563EB")
        paint.textSize = 64f
        canvas.drawText("FlowPay Demo Receipt", width / 2f, 260f, paint)

        // Amount
        paint.color = Color.parseColor("#10B981")
        paint.textSize = 96f
        canvas.drawText("₹${transaction.amount}", width / 2f, 430f, paint)

        // Details
        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 40f
        paint.typeface = Typeface.DEFAULT
        val ref = transaction.referenceId ?: transaction.transactionId
        canvas.drawText("Reference ID: $ref", 100f, 600f, paint)
        canvas.drawText("From: @${transaction.senderHandle}", 100f, 680f, paint)
        canvas.drawText("To: @${transaction.recipientHandle}", 100f, 760f, paint)
        canvas.drawText("Status: ${transaction.status}", 100f, 840f, paint)
        canvas.drawText("Time: ${transaction.timestamp}", 100f, 920f, paint)

        // Diagonal watermark
        paint.color = Color.BLACK
        paint.alpha = 40
        paint.textSize = 110f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        canvas.save()
        canvas.rotate(-45f, width / 2f, height / 2f)
        canvas.drawText("SANDBOX • DEMO", width / 2f, height / 2f, paint)
        canvas.restore()

        // Bottom disclaimer banner
        paint.alpha = 255
        paint.color = Color.parseColor("#FFE4E6")
        canvas.drawRect(0f, (height - 160).toFloat(), width.toFloat(), height.toFloat(), paint)
        paint.color = Color.parseColor("#BE185D")
        paint.textSize = 36f
        canvas.drawText("DEMO TRANSACTION — SIMULATED FUNDS ONLY", width / 2f, height - 65f, paint)

        return bitmap
    }

    fun shareReceiptImage(context: Context, bitmap: Bitmap) {
        val file = File(context.cacheDir, "flowpay_demo_receipt.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Demo Receipt"))
    }

    fun shareQrImage(context: Context, bitmap: Bitmap) {
        val file = File(context.cacheDir, "flowpay_my_qr.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share FlowPay Sandbox QR"))
    }
}
