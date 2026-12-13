package com.openmonetis.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoneyAndPeriodFormatterTest {

    @Test
    fun `formatBrl formats positive, negative, zero, and plus sign values`() {
        assertEquals("R$ 0,00", MoneyFormatter.formatBrl(0.0))
        assertEquals("R$ 0,00", MoneyFormatter.formatBrl(-0.001))
        assertEquals("R$ 1.250,50", MoneyFormatter.formatBrl(1250.5))
        assertEquals("+R$ 1.250,50", MoneyFormatter.formatBrl(1250.5, showPlusSign = true))
        assertEquals("-R$ 89,90", MoneyFormatter.formatBrl(-89.9))
        assertEquals("R$ 100.000,00", MoneyFormatter.formatBrl(100000.0))
    }

    @Test
    fun `formatCompactDatePtBr handles relative dates and compact day-month format`() {
        val today = LocalDate.now()
        assertEquals("Hoje", MoneyFormatter.formatCompactDatePtBr(today.toString()))
        assertEquals("Ontem", MoneyFormatter.formatCompactDatePtBr(today.minusDays(1).toString()))
        assertEquals("Amanhã", MoneyFormatter.formatCompactDatePtBr(today.plusDays(1).toString()))
        assertEquals("07 abr", MoneyFormatter.formatCompactDatePtBr("2024-04-07"))
        assertEquals("25 dez", MoneyFormatter.formatCompactDatePtBr("2024-12-25T10:00:00Z"))
    }

    @Test
    fun `YearMonthPeriod navigates across year boundaries and parses safely`() {
        val jan = YearMonthPeriod(2026, 1)
        assertEquals("2026-01", jan.apiValue)
        assertEquals(YearMonthPeriod(2025, 12), jan.previous())
        assertEquals("Janeiro de 2026", jan.fullLabelPtBr())

        val dec = YearMonthPeriod(2026, 12)
        assertEquals(YearMonthPeriod(2027, 1), dec.next())
        assertEquals("Dez 2026", dec.shortLabelPtBr())

        assertEquals(YearMonthPeriod(2026, 7), YearMonthPeriod.parse("2026-07"))
        assertNull(YearMonthPeriod.parse("2026-13"))
        assertNull(YearMonthPeriod.parse("invalid"))
    }
}
