package com.openmonetis.core.designsystem

import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.formatPrettyDatePtBr
import com.openmonetis.core.designsystem.components.maskBrlCurrencyInput
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormInputsTest {

    @Test
    fun `formatPrettyDatePtBr formats ISO dates in Brazilian short month format`() {
        assertEquals("10 de Dez. 2026", formatPrettyDatePtBr("2026-12-10"))
        assertEquals("5 de Jan. 2026", formatPrettyDatePtBr("2026-01-05T14:30:00.000Z"))
        assertEquals("28 de Fev. 2025", formatPrettyDatePtBr("2025-02-28"))
        assertEquals("data-invalida", formatPrettyDatePtBr("data-invalida"))
    }

    @Test
    fun `maskBrlCurrencyInput applies right-to-left cents formatting`() {
        assertEquals("", maskBrlCurrencyInput(""))
        assertEquals("", maskBrlCurrencyInput("0"))
        assertEquals("", maskBrlCurrencyInput("0,00"))
        assertEquals("0,05", maskBrlCurrencyInput("5"))
        assertEquals("1,25", maskBrlCurrencyInput("125"))
        assertEquals("1.234,56", maskBrlCurrencyInput("123456"))
        assertEquals("1.250,90", maskBrlCurrencyInput("R$ 1.250,90"))
        assertEquals("12.345.678,90", maskBrlCurrencyInput("1234567890"))
    }

    @Test
    fun `formatDoubleToBrlMask and parseBrlCurrencyMask round-trip accurately`() {
        assertEquals("", formatDoubleToBrlMask(0.0))
        assertEquals("", formatDoubleToBrlMask(-10.0))
        assertEquals("49,90", formatDoubleToBrlMask(49.9))
        assertEquals("3.450,00", formatDoubleToBrlMask(3450.0))

        assertEquals(49.90, parseBrlCurrencyMask("49,90")!!, 0.0001)
        assertEquals(3450.00, parseBrlCurrencyMask("R$ 3.450,00")!!, 0.0001)
        assertNull(parseBrlCurrencyMask(""))
        assertNull(parseBrlCurrencyMask("0,00"))
    }
}
