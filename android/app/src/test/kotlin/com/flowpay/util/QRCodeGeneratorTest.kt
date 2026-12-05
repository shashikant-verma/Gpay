package com.flowpay.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QRCodeGeneratorTest {

    @Test
    fun `buildPayUri normalizes handle with flowpay domain`() {
        assertEquals("flowpay://pay?pa=john_doe@flowpay", QRCodeGenerator.buildPayUri("john_doe"))
        assertEquals("flowpay://pay?pa=john_doe@flowpay", QRCodeGenerator.buildPayUri("@john_doe@flowpay"))
    }

    @Test
    fun `parseHandleFromUri extracts handle for valid flowpay uri`() {
        assertEquals("jane_smith@flowpay", QRCodeGenerator.parseHandleFromUri("flowpay://pay?pa=jane_smith@flowpay"))
        assertNull(QRCodeGenerator.parseHandleFromUri("https://example.com/pay"))
        assertNull(QRCodeGenerator.parseHandleFromUri("flowpay://pay"))
    }
}
