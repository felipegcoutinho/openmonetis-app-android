package com.openmonetis.core.model

import kotlinx.serialization.Serializable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

@Serializable
data class YearMonthPeriod(
    val year: Int,
    val month: Int,
) {
    val apiValue: String
        get() = "%04d-%02d".format(Locale.US, year, month)

    fun previous(): YearMonthPeriod {
        val prev = YearMonth.of(year, month).minusMonths(1)
        return YearMonthPeriod(prev.year, prev.monthValue)
    }

    fun next(): YearMonthPeriod {
        val next = YearMonth.of(year, month).plusMonths(1)
        return YearMonthPeriod(next.year, next.monthValue)
    }

    fun shortLabelPtBr(): String {
        val monthShort = MONTH_SHORT_PT_BR[(month - 1).coerceIn(0, 11)]
        return "$monthShort $year"
    }

    fun fullLabelPtBr(): String {
        val monthFull = MONTH_FULL_PT_BR[(month - 1).coerceIn(0, 11)]
        return "$monthFull de $year"
    }

    companion object {
        private val MONTH_SHORT_PT_BR = listOf(
            "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
            "Jul", "Ago", "Set", "Out", "Nov", "Dez",
        )
        private val MONTH_FULL_PT_BR = listOf(
            "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro",
        )

        fun current(): YearMonthPeriod {
            val now = YearMonth.now()
            return YearMonthPeriod(now.year, now.monthValue)
        }

        fun parse(raw: String): YearMonthPeriod? {
            val parts = raw.trim().split('-')
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            if (month !in 1..12 || year < 1900) return null
            return YearMonthPeriod(year, month)
        }
    }
}

object MoneyFormatter {
    private val ptBrSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    private val brlFormatter = ThreadLocal.withInitial {
        DecimalFormat("#,##0.00", ptBrSymbols)
    }

    private val COMPACT_MONTHS_PT_BR = arrayOf(
        "jan", "fev", "mar", "abr", "mai", "jun",
        "jul", "ago", "set", "out", "nov", "dez",
    )

    fun formatBrl(amount: Double, showPlusSign: Boolean = false): String {
        val absFormatted = brlFormatter.get()!!.format(abs(amount))
        return when {
            amount < -0.004 -> "-R$ $absFormatted"
            amount > 0.004 && showPlusSign -> "+R$ $absFormatted"
            else -> "R$ $absFormatted"
        }
    }

    fun formatCompactDatePtBr(isoDate: String): String {
        val parsed = runCatching { LocalDate.parse(isoDate.take(10)) }.getOrNull() ?: return isoDate
        return formatRelativeLocalDatePtBr(parsed)
    }

    fun formatCompactDateTimePtBr(isoTimestamp: String): String {
        val trimmed = isoTimestamp.trim()
        if (trimmed.isEmpty()) return trimmed
        val zone = ZoneId.systemDefault()
        val localDateTime = runCatching {
            Instant.parse(trimmed).atZone(zone).toLocalDateTime()
        }.recoverCatching {
            OffsetDateTime.parse(trimmed).atZoneSameInstant(zone).toLocalDateTime()
        }.recoverCatching {
            LocalDateTime.parse(trimmed)
        }.getOrNull() ?: return formatCompactDatePtBr(trimmed)

        val dateLabel = formatRelativeLocalDatePtBr(localDateTime.toLocalDate())
        val timeLabel = "%02d:%02d".format(Locale.US, localDateTime.hour, localDateTime.minute)
        return "$dateLabel, $timeLabel"
    }

    private fun formatRelativeLocalDatePtBr(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Hoje"
            today.minusDays(1) -> "Ontem"
            today.plusDays(1) -> "Amanhã"
            else -> {
                val monthShort = COMPACT_MONTHS_PT_BR[(date.monthValue - 1).coerceIn(0, 11)]
                val day = date.dayOfMonth
                if (day < 10) "0$day $monthShort" else "$day $monthShort"
            }
        }
    }
}

@Serializable
data class UserPreferences(
    val theme: String = "system",
    val lightPalette: String = "openmonetis",
    val darkPalette: String = "openmonetis",
    val hideValuesOnStart: Boolean = false,
    val defaultPaymentMethod: String = "credit_card",
    val defaultAccountId: String? = null,
    val defaultCardId: String? = null,
    val notificationDueSoonDays: Int = 5,
    val transactionsPageSize: Int = 30,
    val mobileShortcut: String = "accounts",
    val startPage: String = "dashboard",
)

@Serializable
data class DashboardMetricPair(
    val current: Double,
    val previous: Double,
    val hasPreviousData: Boolean,
)

@Serializable
data class DashboardMetrics(
    val period: String,
    val previousPeriod: String,
    val income: DashboardMetricPair,
    val expenses: DashboardMetricPair,
    val balance: DashboardMetricPair,
    val projected: DashboardMetricPair,
    val history: List<DashboardHistoryPoint> = emptyList(),
)

@Serializable
data class DashboardAccountSummary(
    val id: String,
    val name: String,
    val type: String,
    val logo: String? = null,
    val balance: Double,
    val excludeFromBalance: Boolean = false,
)

@Serializable
data class DashboardAccountsSnapshot(
    val period: String,
    val totalBalance: Double,
    val items: List<DashboardAccountSummary>,
)

@Serializable
data class DashboardPaymentStatusBucket(
    val total: Double,
    val confirmed: Double,
    val pending: Double,
)

@Serializable
data class DashboardPaymentStatus(
    val period: String,
    val income: DashboardPaymentStatusBucket,
    val expenses: DashboardPaymentStatusBucket,
)

@Serializable
data class DashboardCategoryExpense(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String? = null,
    val amount: Double,
    val count: Int,
    val percentage: Double,
)

@Serializable
data class DashboardSnapshot(
    val metrics: DashboardMetrics,
    val accounts: DashboardAccountsSnapshot,
    val paymentStatus: DashboardPaymentStatus,
    val expenseDistribution: DashboardExpenseDistribution = DashboardExpenseDistribution(period = metrics.period),
    val topExpenseCategories: List<DashboardCategoryExpense> = emptyList(),
    val topIncomeCategories: List<DashboardCategoryExpense> = emptyList(),
    val peopleExpenses: DashboardPeopleExpenses = DashboardPeopleExpenses(period = metrics.period),
)

@Serializable
data class DashboardAttentionItem(
    val id: String,
    val kind: String,
    val severity: String,
    val title: String? = null,
    val logo: String? = null,
    val amount: Double? = null,
    val dueDate: String? = null,
    val daysUntilDue: Int? = null,
    val count: Int? = null,
    val usagePercentage: Double? = null,
    val budgetStatus: String? = null,
    val referenceId: String? = null,
    val period: String? = null,
)

@Serializable
data class TransactionSplitShare(
    val personId: String,
    val personName: String,
    val personAvatarUrl: String? = null,
    val amount: Double,
)

@Serializable
data class TransactionItem(
    val id: String,
    val recordId: String? = null,
    val recurringRuleId: String? = null,
    val seriesId: String? = null,
    val isRecurring: Boolean = false,
    val type: String,
    val origin: String? = null,
    val condition: String,
    val paymentMethod: String? = null,
    val name: String,
    val amount: Double,
    val displayAmount: Double,
    val purchaseDate: String,
    val dueDate: String? = null,
    val settledDate: String? = null,
    val boletoPaymentDate: String? = null,
    val period: String,
    val personId: String? = null,
    val personName: String? = null,
    val personAvatarUrl: String? = null,
    val accountId: String? = null,
    val accountName: String? = null,
    val accountLogo: String? = null,
    val cardId: String? = null,
    val cardName: String? = null,
    val cardLogo: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val tagIds: List<String> = emptyList(),
    val sourceAccountId: String? = null,
    val sourceAccountName: String? = null,
    val sourceAccountLogo: String? = null,
    val destinationAccountId: String? = null,
    val destinationAccountName: String? = null,
    val destinationAccountLogo: String? = null,
    val currentInstallment: Int? = null,
    val installmentCount: Int? = null,
    val recurrenceFrequency: String? = null,
    val recurrenceEndDate: String? = null,
    val isSettled: Boolean? = null,
    val splitShares: List<TransactionSplitShare> = emptyList(),
    val isDivided: Boolean = false,
    val refundSourceId: String? = null,
    val refundedAmount: Double = 0.0,
    val refundableAmount: Double = 0.0,
    val hasAttachments: Boolean = false,
    val note: String? = null,
) {
    val canToggleSettlement: Boolean
        get() = (recordId != null || recurringRuleId != null) && paymentMethod != "credit_card"

    val canEditOrDelete: Boolean
        get() = recordId != null && origin !in setOf("invoice_payment", "invoice_adjustment")

    val canRefund: Boolean
        get() = recordId != null &&
            type == "expense" &&
            refundableAmount > 0.004 &&
            origin !in setOf("invoice_payment", "invoice_adjustment", "refund")

    val supportsSeriesScope: Boolean
        get() = isRecurring || condition == "installment" || seriesId != null

    val displayLogo: String?
        get() = cardLogo ?: accountLogo ?: sourceAccountLogo ?: destinationAccountLogo
}

@Serializable
data class TransactionsPage(
    val items: List<TransactionItem>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
)

@Serializable
data class AccountItem(
    val id: String,
    val name: String,
    val type: String,
    val logo: String? = null,
    val note: String? = null,
    val excludeFromBalance: Boolean = false,
    val allowNegativeBalance: Boolean = false,
    val isArchived: Boolean = false,
    val openingBalance: Double,
    val income: Double,
    val expenses: Double,
    val netAmount: Double,
    val balance: Double,
)

@Serializable
data class UpsertAccountPayload(
    val name: String,
    val type: String,
    val logo: String? = null,
    val note: String? = null,
    val excludeFromBalance: Boolean = false,
    val allowNegativeBalance: Boolean = false,
    val isArchived: Boolean? = null,
)

@Serializable
data class CardInvoiceSummary(
    val period: String,
    val amount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val closingDate: String,
    val dueDate: String,
    val totalLimit: Double,
    val usedLimit: Double,
    val availableLimit: Double,
    val usagePercentage: Double,
)

@Serializable
data class CardItem(
    val id: String,
    val accountId: String,
    val name: String,
    val brand: String,
    val status: String,
    val limit: Double,
    val logo: String? = null,
    val note: String? = null,
    val closingDay: Int? = null,
    val dueDay: Int,
    val invoiceSummary: CardInvoiceSummary,
)

@Serializable
data class UpsertCardPayload(
    val accountId: String,
    val name: String,
    val brand: String,
    val status: String = "active",
    val closingRuleType: String = "fixedDay",
    val closingDay: Int,
    val dueDay: Int,
    val limit: Double,
    val logo: String? = null,
    val note: String? = null,
)

data class OpenMonetisLogoOption(
    val label: String,
    val path: String,
    val featured: Boolean = false,
)

object OpenMonetisLogoCatalog {
    private val featuredPaths: Set<String> = setOf(
        "/logos/nubank.png",
        "/logos/itau.png",
        "/logos/intermedium.png",
        "/logos/bradesco.png",
        "/logos/caixa.png",
        "/logos/santander.png",
        "/logos/c6bank.png",
        "/logos/picpay.png",
        "/logos/mercadopago.png",
        "/logos/xp.png",
    )

    val entries: List<OpenMonetisLogoOption> = listOf(
        "/logos/99Pay.png" to "99Pay",
        "/logos/abnamro.png" to "ABN AMRO",
        "/logos/agbank.png" to "AgBank",
        "/logos/agibank.png" to "Agibank",
        "/logos/agora.png" to "Ágora",
        "/logos/alelo.png" to "Alelo",
        "/logos/amex.png" to "American Express",
        "/logos/azul.png" to "Azul",
        "/logos/b3.png" to "B3",
        "/logos/bancopatagonia.png" to "Banco Patagonia",
        "/logos/banrisul.png" to "Banrisul",
        "/logos/bb.png" to "Banco do Brasil",
        "/logos/bemol.png" to "Bemol",
        "/logos/binance.png" to "Binance",
        "/logos/bmg.png" to "BMG",
        "/logos/bradesco-prime.png" to "Bradesco Prime",
        "/logos/bradesco.png" to "Bradesco",
        "/logos/brb.png" to "BRB",
        "/logos/bs2.png" to "BS2",
        "/logos/btg.empresas.png" to "BTG Empresas",
        "/logos/bv.png" to "BV",
        "/logos/c-a.png" to "C&A",
        "/logos/c6bank.png" to "C6 Bank",
        "/logos/caixa.png" to "Caixa",
        "/logos/caju.png" to "Caju",
        "/logos/carrefour.png" to "Carrefour",
        "/logos/cetelem.png" to "Cetelem",
        "/logos/citibank.png" to "Citibank",
        "/logos/coinbase.png" to "Coinbase",
        "/logos/contasimples.png" to "Conta Simples",
        "/logos/cooperativa-ailos.png" to "Cooperativa Ailos",
        "/logos/cooperativa-cresol.png" to "Cooperativa Cresol",
        "/logos/coopercard.png" to "Coopercard",
        "/logos/credicard-on.png" to "Credicard On",
        "/logos/credicard-zero.png" to "Credicard Zero",
        "/logos/credicard.png" to "Credicard",
        "/logos/creditas.png" to "Creditas",
        "/logos/credito.agricola.png" to "Crédito Agrícola",
        "/logos/creditoemiliano.png" to "Crédito Emiliano",
        "/logos/crefisa.png" to "Crefisa",
        "/logos/cruzeirodosul.png" to "Cruzeiro do Sul",
        "/logos/crypto-com.png" to "Crypto.com",
        "/logos/digio.png" to "Digio",
        "/logos/digiplus.png" to "Digi+",
        "/logos/diners.png" to "Diners Club",
        "/logos/dinheiro.png" to "Dinheiro",
        "/logos/dotz.png" to "Dotz",
        "/logos/easynvest.png" to "Easynvest",
        "/logos/elo.png" to "Elo",
        "/logos/eqi.png" to "EQI",
        "/logos/flash.png" to "Flash",
        "/logos/foxbit.png" to "Foxbit",
        "/logos/genial.png" to "Genial",
        "/logos/grao.png" to "Grão",
        "/logos/havan.png" to "Havan",
        "/logos/hipercard.png" to "Hipercard",
        "/logos/hotmart.png" to "Hotmart",
        "/logos/hsbc.png" to "HSBC",
        "/logos/ifood-conta-digital.png" to "iFood Conta Digital",
        "/logos/infinitepay.png" to "InfinitePay",
        "/logos/intermedium.png" to "Inter",
        "/logos/interpj.png" to "Inter PJ",
        "/logos/iob-beneficio.png" to "IOB Benefício",
        "/logos/ion.png" to "Íon",
        "/logos/itau-uniclass.png" to "Itaú Uniclass",
        "/logos/itau.png" to "Itaú",
        "/logos/itaupersonnalite.png" to "Itaú Personnalité",
        "/logos/iti.png" to "Iti",
        "/logos/latam.pass.png" to "LATAM Pass",
        "/logos/lojasamericanas.png" to "Lojas Americanas",
        "/logos/magalu-pay.png" to "MagaluPay",
        "/logos/marisa.png" to "Marisa",
        "/logos/master-black.png" to "Mastercard Black",
        "/logos/mastercard.png" to "Mastercard",
        "/logos/meliuz.png" to "Méliuz",
        "/logos/mercadobitcoin.png" to "Mercado Bitcoin",
        "/logos/mercadolivre.png" to "Mercado Livre",
        "/logos/mercadopago.png" to "Mercado Pago",
        "/logos/mercadopagocartao.png" to "Mercado Pago Cartão",
        "/logos/midway.png" to "Midway",
        "/logos/modalmais.png" to "Modalmais",
        "/logos/n26.png" to "N26",
        "/logos/neon.png" to "Neon",
        "/logos/next.png" to "Next",
        "/logos/nomad.png" to "Nomad",
        "/logos/nu-invest.png" to "NuInvest",
        "/logos/nubank-ultravioleta.png" to "Nubank Ultravioleta",
        "/logos/nubank.pj.png" to "Nubank PJ",
        "/logos/nubank.png" to "Nubank",
        "/logos/nubank_chroma.png" to "Nubank Chroma",
        "/logos/nuconta.png" to "NuConta",
        "/logos/original.png" to "Original",
        "/logos/pag.png" to "Pag!",
        "/logos/pagar-me.png" to "Pagar.me",
        "/logos/pagbank.png" to "PagBank",
        "/logos/pagseguro.png" to "PagSeguro",
        "/logos/pan.png" to "PAN",
        "/logos/pao-acucar.png" to "Pão de Açúcar",
        "/logos/paypal.png" to "PayPal",
        "/logos/petrobras.png" to "Petrobras",
        "/logos/picpay.png" to "PicPay",
        "/logos/pix.png" to "Pix",
        "/logos/pluxxe.png" to "Pluxee",
        "/logos/portoseguro.png" to "Porto Seguro",
        "/logos/rappi-bank.png" to "RappiBank",
        "/logos/recargapay.png" to "RecargaPay",
        "/logos/renner.png" to "Renner",
        "/logos/revolut.png" to "Revolut",
        "/logos/riachuelo.png" to "Riachuelo",
        "/logos/rico.png" to "Rico",
        "/logos/safra.png" to "Safra",
        "/logos/samsung.png" to "Samsung",
        "/logos/santander-private.png" to "Santander Private",
        "/logos/santander.png" to "Santander",
        "/logos/sem-parar.png" to "Sem Parar",
        "/logos/serasa-consumidor.png" to "Serasa Consumidor",
        "/logos/shopee.png" to "Shopee",
        "/logos/shoptime.png" to "Shoptime",
        "/logos/sicoob.png" to "Sicoob",
        "/logos/sicredi.png" to "Sicredi",
        "/logos/sodexo.png" to "Sodexo",
        "/logos/sofisadireto.png" to "Sofisa Direto",
        "/logos/stone.png" to "Stone",
        "/logos/tesourodireto.png" to "Tesouro Direto",
        "/logos/tesouronacional.png" to "Tesouro Nacional",
        "/logos/ton.png" to "Ton",
        "/logos/toroinvestimentos.png" to "Toro Investimentos",
        "/logos/trigg.png" to "Trigg",
        "/logos/tudoazul.png" to "TudoAzul",
        "/logos/uber.drive.png" to "Uber Drive",
        "/logos/unicred.png" to "Unicred",
        "/logos/unimed.seguros.png" to "Unimed Seguros",
        "/logos/up.brasil.png" to "Up Brasil",
        "/logos/viacredi.png" to "Viacredi",
        "/logos/visa.png" to "Visa",
        "/logos/votorantim.png" to "Votorantim",
        "/logos/vr.png" to "VR",
        "/logos/vuon.png" to "Vuon",
        "/logos/wise.png" to "Wise",
        "/logos/xp.png" to "XP",
    ).map { (path, label) ->
        OpenMonetisLogoOption(
            label = label,
            path = path,
            featured = path in featuredPaths,
        )
    }

    private val labelByPath: Map<String, String> = entries.associate { it.path to it.label }

    val featuredEntries: List<OpenMonetisLogoOption> = entries.filter { it.featured }
    val remainingEntries: List<OpenMonetisLogoOption> = entries.filterNot { it.featured }

    fun labelFor(path: String?): String? {
        if (path.isNullOrBlank()) return null
        labelByPath[path]?.let { return it }
        val fileName = path.substringAfterLast('/').substringBeforeLast('.')
        if (fileName.isBlank()) return null
        return fileName
            .split('.', '_', '-')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercase() }
            }
    }
}

@Serializable
data class InboxItem(
    val id: String,
    val sourceAppName: String? = null,
    val originalText: String,
    val notificationTimestamp: String,
    val parsedName: String? = null,
    val parsedAmount: Double? = null,
    val status: String,
    val transactionId: String? = null,
    val resolution: String? = null,
)

@Serializable
data class InboxCounts(
    val pending: Int = 0,
    val processed: Int = 0,
    val discarded: Int = 0,
)

@Serializable
data class InboxPage(
    val items: List<InboxItem>,
    val counts: InboxCounts,
    val pendingTotalAmount: Double = 0.0,
    val total: Int = 0,
)

@Serializable
data class InboxMatchCandidate(
    val transactionId: String,
    val name: String,
    val type: String,
    val paymentMethod: String? = null,
    val amount: Double,
    val purchaseDate: String,
    val isSettled: Boolean,
    val accountName: String? = null,
    val cardName: String? = null,
    val dayDistance: Int,
)

@Serializable
data class InboxMatchesResult(
    val status: String,
    val candidates: List<InboxMatchCandidate>,
)

@Serializable
data class InboxRuleTarget(
    val id: String,
    val name: String,
)

@Serializable
data class InboxRuleItem(
    val id: String,
    val name: String,
    val isActive: Boolean = true,
    val category: InboxRuleTarget? = null,
    val person: InboxRuleTarget? = null,
)

@Serializable
data class InboxAppliedRule(
    val id: String,
    val name: String,
    val fields: List<String> = emptyList(),
)

@Serializable
data class InboxRuleSuggestion(
    val categoryId: String? = null,
    val personId: String? = null,
    val appliedRules: List<InboxAppliedRule> = emptyList(),
)

data class InboxSourceMatch(
    val id: String,
    val name: String,
    val logo: String?,
    val isCard: Boolean,
)

object InboxSourceMatcher {
    private val brazilZone: ZoneId = ZoneId.of("America/Sao_Paulo")

    private fun normalizeLookup(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(Locale.ROOT).trim(), Normalizer.Form.NFD)
        val withoutDiacritics = decomposed.replace(Regex("\\p{Mn}+"), "")
        return withoutDiacritics
            .replace(Regex("[^a-z0-9\\s]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokens(normalized: String): List<String> =
        normalized.split(' ').filter { it.length >= 2 }

    private fun score(sourceNorm: String, candidateNorm: String): Int {
        if (sourceNorm.isEmpty() || candidateNorm.isEmpty()) return 0
        if (sourceNorm == candidateNorm) return 4
        if (candidateNorm.startsWith(sourceNorm) || sourceNorm.startsWith(candidateNorm)) return 3
        if (candidateNorm.contains(sourceNorm) || sourceNorm.contains(candidateNorm)) return 2
        val srcTokens = tokens(sourceNorm)
        val candTokens = tokens(candidateNorm)
        if (srcTokens.isNotEmpty() && candTokens.isNotEmpty()) {
            val overlap = srcTokens.any { st ->
                candTokens.any { ct ->
                    ct == st || (st.length >= 4 && ct.startsWith(st)) || (ct.length >= 4 && st.startsWith(ct))
                }
            }
            if (overlap) return 1
        }
        return 0
    }

    fun resolve(
        sourceAppName: String?,
        accounts: List<AccountItem>,
        cards: List<CardItem>,
    ): InboxSourceMatch? {
        val sourceNorm = normalizeLookup(sourceAppName.orEmpty())
        if (sourceNorm.isEmpty()) return null

        var bestCardScore = 0
        var bestCard: CardItem? = null
        cards.filter { it.status == "active" }.forEach { card ->
            val s = score(sourceNorm, normalizeLookup(card.name))
            if (s > bestCardScore) {
                bestCardScore = s
                bestCard = card
            }
        }

        var bestAccountScore = 0
        var bestAccount: AccountItem? = null
        accounts.filterNot { it.isArchived }.forEach { account ->
            val s = score(sourceNorm, normalizeLookup(account.name))
            if (s > bestAccountScore) {
                bestAccountScore = s
                bestAccount = account
            }
        }

        if (bestCardScore == 0 && bestAccountScore == 0) return null
        if (bestCardScore >= bestAccountScore && bestCard != null) {
            val card = bestCard!!
            return InboxSourceMatch(id = card.id, name = card.name, logo = card.logo, isCard = true)
        }
        val account = bestAccount ?: return null
        return InboxSourceMatch(id = account.id, name = account.name, logo = account.logo, isCard = false)
    }

    fun parseBrazilPurchaseDate(notificationTimestamp: String?): String {
        val raw = notificationTimestamp?.trim().orEmpty()
        if (raw.isEmpty()) return LocalDate.now(brazilZone).toString()
        val parsed = runCatching {
            Instant.parse(raw).atZone(brazilZone).toLocalDate().toString()
        }.getOrNull()
        if (parsed != null) return parsed
        val datePrefix = raw.take(10)
        return if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(datePrefix)) {
            datePrefix
        } else {
            LocalDate.now(brazilZone).toString()
        }
    }
}

@Serializable
data class AddAccountYieldPayload(
    val mode: String, // "amount" | "currentBalance"
    val amount: Double? = null,
    val balance: Double? = null,
    val date: String,
)

@Serializable
data class AdjustAccountBalancePayload(
    val balance: Double,
    val date: String,
)

@Serializable
data class AccountBalanceAdjustmentPreview(
    val currentBalance: Double,
    val desiredBalance: Double,
    val adjustmentAmount: Double,
    val date: String,
)

@Serializable
data class AccountBalanceAdjustmentResult(
    val adjustmentCreated: Boolean,
)

@Serializable
data class AdjustInvoicePayload(
    val amount: Double,
    val date: String,
    val personId: String,
)

@Serializable
data class InvoiceAdjustmentResult(
    val id: String? = null,
    val previousAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val adjustmentAmount: Double = 0.0,
)

@Serializable
data class UpdateInvoiceDatesPayload(
    val closingDate: String,
    val dueDate: String,
)
