package com.flowpay.util

import java.math.BigDecimal
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class UpiPaymentData(
    val upiId: String,
    val maskedUpiId: String,
    val payeeName: String? = null,
    val amount: String? = null,
    val currency: String = "INR",
    val note: String? = null,
    val merchantCategory: String? = null
)

sealed class QrParseResult {
    data class FlowPayQr(val handle: String) : QrParseResult()
    data class ExternalUpiQr(val data: UpiPaymentData) : QrParseResult()
    data class InvalidQr(val reason: String) : QrParseResult()
}

object UpiQrParser {

    private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9.\\-_]{2,64}@[a-zA-Z0-9.\\-]{2,64}$")
    private val MAX_AMOUNT = BigDecimal("100000.00")

    fun parse(rawQr: String): QrParseResult {
        val trimmed = rawQr.trim()
        if (trimmed.isEmpty()) {
            return QrParseResult.InvalidQr("Empty QR code.")
        }

        if (trimmed.startsWith("flowpay://", ignoreCase = true)) {
            val handle = QRCodeGenerator.parseHandleFromUri(trimmed)
            return if (!handle.isNullOrBlank()) {
                QrParseResult.FlowPayQr(handle)
            } else {
                QrParseResult.InvalidQr("Malformed FlowPay QR code.")
            }
        }

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return QrParseResult.InvalidQr("Malformed QR URI.")
        }

        if (!"upi".equals(uri.scheme, ignoreCase = true) || !"pay".equals(uri.authority, ignoreCase = true)) {
            return QrParseResult.InvalidQr("Unsupported QR format. Only FlowPay or upi://pay QR codes are supported.")
        }

        val params = parseQueryParams(uri.rawQuery)
        val pa = params["pa"]?.trim().orEmpty()
        if (pa.isEmpty() || !UPI_ID_REGEX.matches(pa)) {
            return QrParseResult.InvalidQr("Missing or invalid UPI address (pa) in QR code.")
        }

        val cu = params["cu"]?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: "INR"
        if (cu != "INR") {
            return QrParseResult.InvalidQr("Unsupported currency '$cu'. Only INR is supported in sandbox.")
        }

        val rawAm = params["am"]?.trim()?.takeIf { it.isNotEmpty() }
        val validatedAmount = if (rawAm != null) {
            val parsed = rawAm.toBigDecimalOrNull()
            if (parsed == null || parsed <= BigDecimal.ZERO || parsed > MAX_AMOUNT) {
                return QrParseResult.InvalidQr("Invalid amount '$rawAm' in QR code.")
            }
            parsed.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
        } else {
            null
        }

        val pn = params["pn"]?.trim()?.takeIf { it.isNotEmpty() }
        val tn = params["tn"]?.trim()?.takeIf { it.isNotEmpty() }
        val mc = params["mc"]?.trim()?.takeIf { it.isNotEmpty() }

        return QrParseResult.ExternalUpiQr(
            UpiPaymentData(
                upiId = pa,
                maskedUpiId = maskUpiId(pa),
                payeeName = pn,
                amount = validatedAmount,
                currency = cu,
                note = tn,
                merchantCategory = mc
            )
        )
    }

    fun maskUpiId(upiId: String): String {
        val atIndex = upiId.indexOf('@')
        if (atIndex <= 0) return "***"
        val local = upiId.substring(0, atIndex)
        val domain = upiId.substring(atIndex)
        val visiblePrefix = when {
            local.length <= 2 -> local.take(1)
            else -> local.take(2)
        }
        return "$visiblePrefix***$domain"
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (pair in rawQuery.split("&")) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val key = if (idx > 0) decode(pair.substring(0, idx)) else decode(pair)
            val value = if (idx > 0 && idx + 1 < pair.length) decode(pair.substring(idx + 1)) else ""
            if (key.isNotBlank()) {
                result[key.lowercase()] = value
            }
        }
        return result
    }

    private fun decode(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }
}
