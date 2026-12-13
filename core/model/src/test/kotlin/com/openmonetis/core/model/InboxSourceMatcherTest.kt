package com.openmonetis.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InboxSourceMatcherTest {
    private val sampleAccount = AccountItem(
        id = "acc-1",
        name = "Nubank Conta",
        type = "checking",
        logo = "/logos/nubank.png",
        openingBalance = 0.0,
        income = 0.0,
        expenses = 0.0,
        netAmount = 0.0,
        balance = 100.0,
    )

    private val sampleCard = CardItem(
        id = "card-1",
        accountId = "acc-1",
        name = "Nubank Ultravioleta",
        brand = "mastercard",
        status = "active",
        limit = 5000.0,
        logo = "/logos/nubank-ultravioleta.png",
        dueDay = 10,
        invoiceSummary = CardInvoiceSummary(
            period = "2026-12",
            amount = 0.0,
            paidAmount = 0.0,
            remainingAmount = 0.0,
            status = "open",
            closingDate = "2026-12-03",
            dueDate = "2026-12-10",
            totalLimit = 5000.0,
            usedLimit = 0.0,
            availableLimit = 5000.0,
            usagePercentage = 0.0,
        ),
    )

    @Test
    fun `prefers matching active card on tie with account`() {
        val match = InboxSourceMatcher.resolve("Nubank", listOf(sampleAccount), listOf(sampleCard))
        assertNotNull(match)
        assertTrue(match.isCard)
        assertEquals("card-1", match.id)
    }

    @Test
    fun `matches account when no card matches`() {
        val match = InboxSourceMatcher.resolve("Nubank Conta", listOf(sampleAccount), emptyList())
        assertNotNull(match)
        assertFalse(match.isCard)
        assertEquals("acc-1", match.id)
    }

    @Test
    fun `converts late-night UTC timestamp to Brazil calendar date`() {
        // 2026-12-13T01:30:00Z is 2026-12-12 22:30 in America/Sao_Paulo (-03:00)
        assertEquals("2026-12-12", InboxSourceMatcher.parseBrazilPurchaseDate("2026-12-13T01:30:00Z"))
    }
}
