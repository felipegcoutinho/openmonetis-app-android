package com.openmonetis.core.model

import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.round

/** How the category list of the "Evolução por categoria" report is ordered. */
enum class CategoryTrendSort(val label: String) {
    /** Biggest value in the month in focus first. */
    MONTH("Mês"),
    TOTAL("Total"),
    AVERAGE("Média"),
    /** Biggest move (up or down) in the month in focus first. */
    CHANGE("Variação"),
}

/** Whether a change is good news for the user: spending less or earning more. */
enum class CategoryTrendTone { FAVORABLE, UNFAVORABLE, NEUTRAL }

/**
 * Display rules of the category trends report. The API computes every amount and change; these only
 * pick, order and label what it returned.
 */
object CategoryTrends {
    /** The report looks at the current month and the six before it, as the web does by default. */
    const val DEFAULT_MONTHS = 7

    /** First and last period (API values) of a window of [months] ending at [current]. */
    fun defaultRange(current: YearMonthPeriod, months: Int = DEFAULT_MONTHS): Pair<String, String> {
        val end = YearMonth.of(current.year, current.month)
        val start = end.minusMonths((months - 1).toLong())
        return YearMonthPeriod(start.year, start.monthValue).apiValue to current.apiValue
    }

    fun List<CategoryTrendValue>.at(period: String?): CategoryTrendValue? =
        if (period == null) null else firstOrNull { it.period == period }

    /** A month with nothing recorded, forecast or compared against shows a dash instead of a change. */
    val CategoryTrendValue.hasMovement: Boolean
        get() = totalAmount != 0.0 || previousAmount != 0.0 || actualAmount != 0.0 || recurringAmount != 0.0

    fun tone(type: String, value: CategoryTrendValue): CategoryTrendTone {
        val up = value.changeKind == "increase"
        val down = value.changeKind == "decrease"
        return when {
            !up && !down -> CategoryTrendTone.NEUTRAL
            (type == "expense") == down -> CategoryTrendTone.FAVORABLE
            else -> CategoryTrendTone.UNFAVORABLE
        }
    }

    /** "Novo", "Sem base" or a signed percentage such as "+12,5%" / "-8%". */
    fun formatChange(percentage: Double?, kind: String): String {
        if (kind == "started") return "Novo"
        if (percentage == null) return "Sem base"
        val rounded = round(percentage * 10.0) / 10.0
        val body = if (rounded % 1.0 == 0.0) abs(rounded).toLong().toString() else abs(rounded).toString().replace('.', ',')
        val sign = when {
            rounded > 0 -> "+"
            rounded < 0 -> "-"
            else -> ""
        }
        return "$sign$body%"
    }

    fun sort(entries: List<CategoryTrendEntry>, sort: CategoryTrendSort, period: String?): List<CategoryTrendEntry> {
        val byName = compareBy<CategoryTrendEntry> { it.name.lowercase() }
        return when (sort) {
            CategoryTrendSort.MONTH -> entries.sortedWith(
                compareByDescending<CategoryTrendEntry> { it.values.at(period)?.totalAmount ?: 0.0 }.then(byName),
            )
            CategoryTrendSort.TOTAL -> entries.sortedWith(compareByDescending<CategoryTrendEntry> { it.totalAmount }.then(byName))
            CategoryTrendSort.AVERAGE -> entries.sortedWith(compareByDescending<CategoryTrendEntry> { it.averageAmount }.then(byName))
            CategoryTrendSort.CHANGE -> entries.sortedWith(
                compareByDescending<CategoryTrendEntry> { abs(it.values.at(period)?.changeAmount ?: 0.0) }.then(byName),
            )
        }
    }

    /** The expense category whose spending rose the most in [period], as the web highlights it. */
    fun biggestIncrease(entries: List<CategoryTrendEntry>, period: String?): Pair<CategoryTrendEntry, CategoryTrendValue>? {
        if (period == null) return null
        return entries
            .filter { it.type == "expense" }
            .mapNotNull { entry ->
                entry.values.at(period)
                    ?.takeIf { it.previousAmount > 0 && it.changePercentage != null }
                    ?.let { entry to it }
            }
            .sortedWith(
                compareByDescending<Pair<CategoryTrendEntry, CategoryTrendValue>> { abs(it.second.changeAmount) }
                    .thenByDescending { abs(it.second.changePercentage ?: 0.0) }
                    .thenBy { it.first.name.lowercase() },
            )
            .firstOrNull { it.second.changeKind == "increase" }
    }

    /** Whether what was posted straight to a parent category is worth its own "Sem subcategoria" row. */
    fun hasDirectMovement(direct: CategoryTrendSubcategory?): Boolean =
        direct != null && direct.values.any { it.totalAmount != 0.0 || it.previousAmount != 0.0 }

    /** Month-by-month totals of one [type] ("expense" or "income") across the whole report. */
    fun monthlyTotals(report: CategoryTrendsReport, type: String): List<Pair<String, Double>> =
        report.periods.map { it.period to if (type == "income") it.incomeAmount else it.expenseAmount }
}
