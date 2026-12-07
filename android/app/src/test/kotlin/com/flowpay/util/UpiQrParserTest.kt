package com.flowpay.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiQrParserTest {

    @Test
    fun `parses valid synthetic UPI QR with all fields and masks pa`() {
        val qr = "upi://pay?pa=demo@example&pn=Demo%20Merchant&am=10.00&cu=INR&tn=Coffee%20Order&mc=5812"
        val result = UpiQrParser.parse(qr)

        assertTrue(result is QrParseResult.ExternalUpiQr)
        val data = (result as QrParseResult.ExternalUpiQr).data
        assertEquals("demo@example", data.upiId)
        assertEquals("de***@example", data.maskedUpiId)
        assertEquals("Demo Merchant", data.payeeName)
        assertEquals("10.00", data.amount)
        assertEquals("INR", data.currency)
        assertEquals("Coffee Order", data.note)
        assertEquals("5812", data.merchantCategory)
    }

    @Test
    fun `handles missing payee name and missing amount`() {
        val qr = "upi://pay?pa=merchant12@sandboxbank&cu=INR"
        val result = UpiQrParser.parse(qr)

        assertTrue(result is QrParseResult.ExternalUpiQr)
        val data = (result as QrParseResult.ExternalUpiQr).data
        assertEquals("me***@sandboxbank", data.maskedUpiId)
        assertNull(data.payeeName)
        assertNull(data.amount)
    }

    @Test
    fun `parses FlowPay QR separately from external UPI`() {
        val result = UpiQrParser.parse("flowpay://pay?pa=alice@flowpay")
        assertTrue(result is QrParseResult.FlowPayQr)
        assertEquals("alice@flowpay", (result as QrParseResult.FlowPayQr).handle)
    }

    @Test
    fun `rejects invalid, malformed, and unsupported QR codes`() {
        assertTrue(UpiQrParser.parse("") is QrParseResult.InvalidQr)
        assertTrue(UpiQrParser.parse("https://example.com/pay") is QrParseResult.InvalidQr)
        assertTrue(UpiQrParser.parse("upi://pay?pn=NoAddress") is QrParseResult.InvalidQr)
        assertTrue(UpiQrParser.parse("upi://pay?pa=demo@example&am=-5.00") is QrParseResult.InvalidQr)
        assertTrue(UpiQrParser.parse("upi://pay?pa=demo@example&cu=USD") is QrParseResult.InvalidQr)
        assertTrue(UpiQrParser.parse("upi://pay?pa=not valid") is QrParseResult.InvalidQr)
    }
}
