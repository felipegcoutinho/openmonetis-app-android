package com.openmonetis.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReportLabelsTest {

    @Test
    fun `percentage keeps one decimal with a comma and drops a trailing zero`() {
        assertEquals("45,5%", ReportLabels.percentage(45.46))
        assertEquals("60%", ReportLabels.percentage(60.0))
        assertEquals("0%", ReportLabels.percentage(0.0))
        assertEquals("112,3%", ReportLabels.percentage(112.34))
    }

    @Test
    fun `percentage without expected income shows a dash`() {
        assertEquals("—", ReportLabels.percentage(null))
    }

    @Test
    fun `labels translate the API enums to PT-BR`() {
        assertEquals("Cartão de crédito", ReportLabels.paymentMethod("credit_card"))
        assertEquals("/mês", ReportLabels.frequencySuffix("monthly"))
        assertEquals("Quinzenal", ReportLabels.frequency("biweekly"))
        assertEquals("Pausada", ReportLabels.recurringStatus("paused"))
        assertEquals("Atenção", ReportLabels.commitmentStatus("attention"))
    }
}
