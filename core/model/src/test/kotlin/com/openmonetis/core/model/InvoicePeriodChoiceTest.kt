package com.openmonetis.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InvoicePeriodChoiceTest {

    @Test
    fun `new entry sends only the invoice picked by hand`() {
        assertNull(InvoicePeriodChoice(quoted = "2027-01").periodForCreate())
        assertEquals("2027-02", InvoicePeriodChoice(selected = "2027-02", quoted = "2027-01").periodForCreate())
    }

    @Test
    fun `edit leaves an unchanged invoice out`() {
        val choice = InvoicePeriodChoice(selected = "2026-12", quoted = "2027-01", original = "2026-12")
        assertEquals("2026-12", choice.effective)
        assertNull(choice.periodForUpdate())
    }

    @Test
    fun `edit sends the picked invoice or the quote after going back to automatic`() {
        assertEquals(
            "2027-03",
            InvoicePeriodChoice(selected = "2027-03", quoted = "2027-01", original = "2026-12").periodForUpdate(),
        )
        assertEquals("2027-01", InvoicePeriodChoice(quoted = "2027-01", original = "2026-12").periodForUpdate())
    }
}
