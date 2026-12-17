package com.openmonetis.core.model

import com.openmonetis.core.model.CategoryTrends.at
import com.openmonetis.core.model.CategoryTrends.hasMovement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTrendsPresentationTest {

    private fun value(
        period: String,
        total: Double = 0.0,
        previous: Double = 0.0,
        change: Double = total - previous,
        pct: Double? = null,
        kind: String = "stable",
    ) = CategoryTrendValue(
        period = period,
        actualAmount = total,
        totalAmount = total,
        previousAmount = previous,
        changeAmount = change,
        changePercentage = pct,
        changeKind = kind,
    )

    private fun entry(
        name: String,
        type: String = "expense",
        total: Double = 0.0,
        average: Double = 0.0,
        values: List<CategoryTrendValue> = emptyList(),
    ) = CategoryTrendEntry(
        categoryId = name,
        name = name,
        type = type,
        totalAmount = total,
        averageAmount = average,
        values = values,
    )

    @Test
    fun `default range is the current month and the six before it`() {
        assertEquals("2026-06" to "2026-12", CategoryTrends.defaultRange(YearMonthPeriod(2026, 12)))
    }

    @Test
    fun `default range crosses the year boundary`() {
        assertEquals("2025-09" to "2026-03", CategoryTrends.defaultRange(YearMonthPeriod(2026, 3)))
    }

    @Test
    fun `change label follows the web wording`() {
        assertEquals("Novo", CategoryTrends.formatChange(null, "started"))
        assertEquals("Sem base", CategoryTrends.formatChange(null, "increase"))
        assertEquals("+50,1%", CategoryTrends.formatChange(50.1, "increase"))
        assertEquals("-12%", CategoryTrends.formatChange(-12.0, "decrease"))
        assertEquals("0%", CategoryTrends.formatChange(0.0, "stable"))
        assertEquals("+7%", CategoryTrends.formatChange(7.04, "increase"))
    }

    @Test
    fun `an expense that rises is unfavorable and an income that rises is favorable`() {
        val up = value("2026-12", total = 10.0, previous = 5.0, kind = "increase")
        val down = value("2026-12", total = 5.0, previous = 10.0, kind = "decrease")
        assertEquals(CategoryTrendTone.UNFAVORABLE, CategoryTrends.tone("expense", up))
        assertEquals(CategoryTrendTone.FAVORABLE, CategoryTrends.tone("expense", down))
        assertEquals(CategoryTrendTone.FAVORABLE, CategoryTrends.tone("income", up))
        assertEquals(CategoryTrendTone.UNFAVORABLE, CategoryTrends.tone("income", down))
    }

    @Test
    fun `stable and started changes are neutral`() {
        assertEquals(CategoryTrendTone.NEUTRAL, CategoryTrends.tone("expense", value("2026-12", kind = "stable")))
        assertEquals(CategoryTrendTone.NEUTRAL, CategoryTrends.tone("expense", value("2026-12", total = 9.0, kind = "started")))
    }

    @Test
    fun `a month with nothing at all has no movement`() {
        assertFalse(value("2026-12").hasMovement)
        assertTrue(value("2026-12", previous = 3.0).hasMovement)
    }

    @Test
    fun `sorting by month uses the focused month and breaks ties by name`() {
        val a = entry("Bares", values = listOf(value("2026-12", total = 100.0)))
        val b = entry("Mercado", values = listOf(value("2026-12", total = 300.0)))
        val c = entry("Aluguel", values = listOf(value("2026-12", total = 100.0)))
        val sorted = CategoryTrends.sort(listOf(a, b, c), CategoryTrendSort.MONTH, "2026-12")
        assertEquals(listOf("Mercado", "Aluguel", "Bares"), sorted.map { it.name })
    }

    @Test
    fun `sorting by total and average uses the period figures from the API`() {
        val a = entry("A", total = 10.0, average = 9.0)
        val b = entry("B", total = 20.0, average = 1.0)
        assertEquals(listOf("B", "A"), CategoryTrends.sort(listOf(a, b), CategoryTrendSort.TOTAL, null).map { it.name })
        assertEquals(listOf("A", "B"), CategoryTrends.sort(listOf(a, b), CategoryTrendSort.AVERAGE, null).map { it.name })
    }

    @Test
    fun `sorting by change ranks the biggest move up or down first`() {
        val up = entry("Sobe", values = listOf(value("2026-12", total = 150.0, previous = 100.0, change = 50.0)))
        val down = entry("Cai", values = listOf(value("2026-12", total = 10.0, previous = 100.0, change = -90.0)))
        val flat = entry("Igual", values = listOf(value("2026-12", total = 5.0, previous = 5.0, change = 0.0)))
        val sorted = CategoryTrends.sort(listOf(flat, up, down), CategoryTrendSort.CHANGE, "2026-12")
        assertEquals(listOf("Cai", "Sobe", "Igual"), sorted.map { it.name })
    }

    @Test
    fun `biggest increase ignores income, new categories and drops`() {
        val big = entry("Bares", values = listOf(value("2026-12", total = 300.0, previous = 100.0, change = 200.0, pct = 200.0, kind = "increase")))
        val small = entry("Mercado", values = listOf(value("2026-12", total = 110.0, previous = 100.0, change = 10.0, pct = 10.0, kind = "increase")))
        val income = entry("Salário", type = "income", values = listOf(value("2026-12", total = 9000.0, previous = 1000.0, change = 8000.0, pct = 800.0, kind = "increase")))
        val started = entry("Novo", values = listOf(value("2026-12", total = 900.0, previous = 0.0, change = 900.0, pct = null, kind = "started")))
        val drop = entry("Cai", values = listOf(value("2026-12", total = 10.0, previous = 500.0, change = -490.0, pct = -98.0, kind = "decrease")))

        val result = CategoryTrends.biggestIncrease(listOf(small, income, started, drop, big), "2026-12")

        assertEquals("Bares", result?.first?.name)
        assertEquals(200.0, result?.second?.changeAmount ?: 0.0, 0.001)
    }

    @Test
    fun `biggest increase is null when nothing rose`() {
        val drop = entry("Cai", values = listOf(value("2026-12", total = 10.0, previous = 500.0, change = -490.0, pct = -98.0, kind = "decrease")))
        assertNull(CategoryTrends.biggestIncrease(listOf(drop), "2026-12"))
        assertNull(CategoryTrends.biggestIncrease(listOf(drop), null))
    }

    @Test
    fun `direct category row only appears when something was posted there`() {
        val empty = CategoryTrendSubcategory(categoryId = "x", name = "Mercado", values = listOf(value("2026-12")))
        val used = CategoryTrendSubcategory(categoryId = "x", name = "Mercado", values = listOf(value("2026-12", total = 40.0)))
        assertFalse(CategoryTrends.hasDirectMovement(null))
        assertFalse(CategoryTrends.hasDirectMovement(empty))
        assertTrue(CategoryTrends.hasDirectMovement(used))
    }

    @Test
    fun `monthly totals follow the selected type`() {
        val report = CategoryTrendsReport(
            periods = listOf(
                CategoryTrendPeriod(period = "2026-11", incomeAmount = 5000.0, expenseAmount = 3000.0),
                CategoryTrendPeriod(period = "2026-12", incomeAmount = 5332.14, expenseAmount = 5712.87),
            ),
        )
        assertEquals(listOf("2026-11" to 3000.0, "2026-12" to 5712.87), CategoryTrends.monthlyTotals(report, "expense"))
        assertEquals(listOf("2026-11" to 5000.0, "2026-12" to 5332.14), CategoryTrends.monthlyTotals(report, "income"))
    }

    @Test
    fun `value lookup finds a period or returns null`() {
        val values = listOf(value("2026-11", total = 1.0), value("2026-12", total = 2.0))
        assertEquals(2.0, values.at("2026-12")?.totalAmount ?: 0.0, 0.001)
        assertNull(values.at("2027-01"))
        assertNull(values.at(null))
    }
}
