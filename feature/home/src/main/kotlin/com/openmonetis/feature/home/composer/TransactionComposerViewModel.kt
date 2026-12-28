package com.openmonetis.feature.home.composer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.media.AttachmentMediaPreparer
import com.openmonetis.core.data.repository.FinancialRepository
import com.openmonetis.core.data.repository.SubmitTransactionOutcome
import com.openmonetis.core.data.repository.TransactionComposerRepository
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.maskBrlCurrencyInput
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.CreateTransactionPayload
import com.openmonetis.core.model.EstablishmentLogoResult
import com.openmonetis.core.model.FormCatalogs
import com.openmonetis.core.model.InboxItem
import com.openmonetis.core.model.InboxRuleSuggestion
import com.openmonetis.core.model.InboxSourceMatcher
import com.openmonetis.core.model.InstallmentOption
import com.openmonetis.core.model.InvoicePeriodChoice
import com.openmonetis.core.model.PendingLocalAttachment
import com.openmonetis.core.model.TransactionActionScope
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.TransactionSplitInput
import com.openmonetis.core.model.UpdateTransactionPayload
import com.openmonetis.core.model.YearMonthPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

enum class ComposerType(val apiValue: String, val label: String) {
    EXPENSE("expense", "Despesa"),
    INCOME("income", "Receita"),
    TRANSFER("transfer", "Transferência"),
}

enum class ComposerCondition(val apiValue: String, val label: String) {
    SINGLE("single", "À vista"),
    INSTALLMENT("installment", "Parcelado"),
    RECURRING("recurring", "Recorrente"),
}

enum class ComposerPaymentMethod(val apiValue: String, val label: String) {
    PIX("pix", "Pix"),
    CREDIT_CARD("credit_card", "Crédito"),
    DEBIT_CARD("debit_card", "Débito"),
    BANK_TRANSFER("bank_transfer", "Transf."),
    BOLETO("boleto", "Boleto"),
    CASH("cash", "Dinheiro"),
    BENEFITS("benefits", "Benefício"),
}

/** Fields that can carry an inline validation error (shown next to the field, not only at the end). */
enum class ComposerField { AMOUNT, NAME, CATEGORY, ACCOUNT, CARD, INVOICE, TRANSFER_ACCOUNTS, SPLIT }

enum class ComposerRecurrenceFrequency(val apiValue: String, val label: String) {
    MONTHLY("monthly", "Mensal"),
    WEEKLY("weekly", "Semanal"),
    BIWEEKLY("biweekly", "Quinzenal"),
    YEARLY("yearly", "Anual"),
}

data class SplitShareDraft(
    val personId: String,
    val amountInput: String,
)

data class TransactionComposerUiState(
    val editingRecordId: String? = null,
    val supportsSeriesScope: Boolean = false,
    val editScope: TransactionActionScope = TransactionActionScope.SINGLE,
    val inboxItemId: String? = null,
    val inboxSourceLabel: String? = null,
    val type: ComposerType = ComposerType.EXPENSE,
    val condition: ComposerCondition = ComposerCondition.SINGLE,
    val paymentMethod: ComposerPaymentMethod = ComposerPaymentMethod.PIX,
    val name: String = "",
    val amountInput: String = "",
    val purchaseDate: String = LocalDate.now().toString(),
    val selectedAccountId: String? = null,
    val selectedCardId: String? = null,
    val sourceAccountId: String? = null,
    val destinationAccountId: String? = null,
    val selectedCategoryId: String? = null,
    val selectedPersonId: String? = null,
    val selectedTagIds: Set<String> = emptySet(),
    val isSettled: Boolean = true,
    val note: String = "",

    // Invoice of a credit card purchase
    val invoice: InvoicePeriodChoice = InvoicePeriodChoice(),
    val isLoadingInvoiceQuote: Boolean = false,

    // Installment & Recurrence
    val installmentOptions: List<InstallmentOption> = emptyList(),
    val isLoadingInstallments: Boolean = false,
    val selectedInstallmentCount: Int = 2,
    val recurrenceFrequency: ComposerRecurrenceFrequency = ComposerRecurrenceFrequency.MONTHLY,

    // Splits
    val isSplitEnabled: Boolean = false,
    val splitDrafts: List<SplitShareDraft> = emptyList(),

    // Establishments & Logos
    val resolvedEstablishmentLogo: String? = null,
    val establishmentSearchResults: List<EstablishmentLogoResult> = emptyList(),
    val pendingEstablishmentDomain: String? = null,

    // Attachments
    val attachments: List<PendingLocalAttachment> = emptyList(),
    val isPreparingAttachment: Boolean = false,

    // Catalogs & Status
    val catalogs: FormCatalogs = FormCatalogs(),
    val isLoadingCatalogs: Boolean = true,
    val isSubmitting: Boolean = false,
    val isCreatingTag: Boolean = false,
    val errorMessage: String? = null,
    /** Inline errors per field from the last submit attempt; each clears when its field changes. */
    val fieldErrors: Map<ComposerField, String> = emptyMap(),
    /** Bumped on every failed submit so the screen scrolls to (and announces) the first error. */
    val validationAttempt: Int = 0,
    /** The user picked the category: history suggestions must not override it anymore. */
    val isCategoryTouched: Boolean = false,
    /** Set when the category came from the user's own last transaction with the same name. */
    val categorySuggestionSource: String? = null,
    /** Categories this user picked most in the last two months (cache only), most used first. */
    val recentCategoryIds: List<String> = emptyList(),
) {
    /** As on the web: recurring rules have no invoice of their own, each occurrence gets one. */
    val canChooseInvoice: Boolean
        get() = type != ComposerType.TRANSFER &&
            paymentMethod == ComposerPaymentMethod.CREDIT_CARD &&
            condition != ComposerCondition.RECURRING

    val parsedAmount: Double?
        get() = amountInput
            .replace("R$", "")
            .replace(" ", "")
            .replace(".", "")
            .replace(',', '.')
            .trim()
            .toDoubleOrNull()
            ?.takeIf { it > 0.0 }
}

sealed interface ComposerEvent {
    data class Submitted(val message: String, val queuedOffline: Boolean) : ComposerEvent
}

class TransactionComposerViewModel(
    private val composerRepository: TransactionComposerRepository,
    private val financialRepository: FinancialRepository,
    private val mediaPreparer: AttachmentMediaPreparer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionComposerUiState())
    val uiState: StateFlow<TransactionComposerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ComposerEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<ComposerEvent> = _events.asSharedFlow()

    private var installmentJob: Job? = null
    private var establishmentSearchJob: Job? = null
    private var invoiceQuoteJob: Job? = null

    /** Card and purchase date of the last invoice quote asked to the API. */
    private var invoiceQuoteKey: Pair<String, String>? = null

    /** Cached transactions of this and last month: used only to suggest, never to compute. */
    private var recentHistory: List<TransactionItem> = emptyList()

    /** What the user typed is compared to this, so closing asks before throwing work away. */
    private var baseline: TransactionComposerUiState? = null

    fun hasUnsavedChanges(): Boolean {
        val start = baseline ?: return false
        val now = _uiState.value
        if (now.isSubmitting) return false
        return now.amountInput != start.amountInput ||
            now.name.trim() != start.name.trim() ||
            now.note.trim() != start.note.trim() ||
            now.selectedTagIds != start.selectedTagIds ||
            now.invoice.selected != start.invoice.selected ||
            now.attachments.size != start.attachments.size ||
            now.splitDrafts != start.splitDrafts ||
            (now.isCategoryTouched && now.selectedCategoryId != start.selectedCategoryId)
    }

    private fun loadRecentHistory(period: String) {
        viewModelScope.launch {
            val currentPeriod = period.split("-").let { parts ->
                val year = parts.getOrNull(0)?.toIntOrNull()
                val month = parts.getOrNull(1)?.toIntOrNull()
                if (year != null && month != null) YearMonthPeriod(year, month) else YearMonthPeriod.current()
            }
            val history = buildList {
                listOf(currentPeriod, currentPeriod.previous()).forEach { p ->
                    financialRepository.readCachedTransactions(p.apiValue)?.items?.let { addAll(it) }
                }
            }
            recentHistory = history
            _uiState.update { it.copy(recentCategoryIds = rankRecentCategories(it.type)) }
            val name = _uiState.value.name
            if (name.isNotBlank()) suggestCategoryFromHistory(name)
        }
    }

    private fun rankRecentCategories(type: ComposerType): List<String> =
        recentHistory
            .filter { it.type == type.apiValue && !it.categoryId.isNullOrBlank() }
            .groupingBy { it.categoryId!! }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(8)

    /**
     * Same name as one of the user's recent transactions of this type: reuse that category until the
     * user picks one (a convenience from local cache, the API stays the source of truth).
     */
    private fun suggestCategoryFromHistory(rawName: String) {
        val state = _uiState.value
        if (state.isCategoryTouched || state.type == ComposerType.TRANSFER) return
        val name = rawName.trim()
        if (name.length < 2) return
        val match = recentHistory
            .filter { it.type == state.type.apiValue && it.name.trim().equals(name, ignoreCase = true) }
            .maxByOrNull { it.purchaseDate }
            ?: return
        val categoryId = match.categoryId?.takeIf { id -> state.catalogs.categories.any { it.id == id } } ?: return
        _uiState.update {
            if (it.isCategoryTouched) {
                it
            } else {
                it.copy(
                    selectedCategoryId = categoryId,
                    categorySuggestionSource = match.name.trim(),
                    fieldErrors = it.fieldErrors - ComposerField.CATEGORY,
                )
            }
        }
    }

    fun initialize(
        period: YearMonthPeriod = YearMonthPeriod.current(),
        inboxItem: InboxItem? = null,
        inboxRuleSuggestion: InboxRuleSuggestion? = null,
        accounts: List<AccountItem> = emptyList(),
        cards: List<CardItem> = emptyList(),
        sharedUris: List<Uri> = emptyList(),
        initialType: ComposerType = ComposerType.EXPENSE,
        initialCardId: String? = null,
        initialAccountId: String? = null,
    ) {
        val initialDate = if (inboxItem != null) {
            InboxSourceMatcher.parseBrazilPurchaseDate(inboxItem.notificationTimestamp)
        } else {
            LocalDate.now().toString()
        }

        val initialAmount = inboxItem?.parsedAmount
            ?.let { formatDoubleToBrlMask(kotlin.math.abs(it)) }
            .orEmpty()

        val initialName = inboxItem?.parsedName?.takeIf { it.isNotBlank() }.orEmpty()

        val inboxSourceMatch = if (inboxItem != null) {
            InboxSourceMatcher.resolve(inboxItem.sourceAppName, accounts, cards)
        } else {
            null
        }
        val matchedCardId = initialCardId ?: inboxSourceMatch?.takeIf { it.isCard }?.id
        val matchedAccountId = initialAccountId ?: inboxSourceMatch?.takeIf { !it.isCard }?.id

        val initialMethod = when {
            initialType == ComposerType.TRANSFER -> ComposerPaymentMethod.BANK_TRANSFER
            matchedCardId != null -> ComposerPaymentMethod.CREDIT_CARD
            inboxItem != null -> ComposerPaymentMethod.PIX
            else -> ComposerPaymentMethod.PIX
        }

        resetInvoiceQuote()
        _uiState.value = TransactionComposerUiState(
            inboxItemId = inboxItem?.id,
            inboxSourceLabel = inboxItem?.sourceAppName,
            type = initialType,
            paymentMethod = initialMethod,
            selectedCardId = matchedCardId,
            selectedAccountId = matchedAccountId,
            selectedCategoryId = inboxRuleSuggestion?.categoryId,
            selectedPersonId = inboxRuleSuggestion?.personId,
            name = initialName,
            amountInput = initialAmount,
            purchaseDate = initialDate,
            isLoadingCatalogs = true,
        )
        baseline = _uiState.value
        recentHistory = emptyList()

        loadCatalogsAndDefaults(
            period = period.apiValue,
            initialName = initialName,
            inboxItem = inboxItem,
            hasInitialRuleSuggestion = inboxRuleSuggestion != null,
        )

        if (sharedUris.isNotEmpty()) {
            sharedUris.forEach { addAttachmentFromUri(it) }
        }
    }

    fun initializeForEdit(
        transaction: TransactionItem,
        period: YearMonthPeriod = YearMonthPeriod.current(),
    ) {
        val recordId = transaction.recordId ?: return
        val type = ComposerType.entries.firstOrNull { it.apiValue == transaction.type } ?: ComposerType.EXPENSE
        val condition = ComposerCondition.entries.firstOrNull { it.apiValue == transaction.condition }
            ?: ComposerCondition.SINGLE
        val paymentMethod = ComposerPaymentMethod.entries.firstOrNull { it.apiValue == transaction.paymentMethod }
            ?: if (type == ComposerType.TRANSFER) ComposerPaymentMethod.BANK_TRANSFER else ComposerPaymentMethod.PIX
        val frequency = ComposerRecurrenceFrequency.entries.firstOrNull {
            it.apiValue == transaction.recurrenceFrequency
        } ?: ComposerRecurrenceFrequency.MONTHLY

        val formattedAmount = formatDoubleToBrlMask(kotlin.math.abs(transaction.displayAmount))
        val splitDrafts = if (transaction.splitShares.size >= 2) {
            transaction.splitShares.map { share ->
                SplitShareDraft(
                    personId = share.personId,
                    amountInput = formatDoubleToBrlMask(kotlin.math.abs(share.amount)),
                )
            }
        } else {
            emptyList()
        }

        // A card purchase starts on the invoice it is already in, which may have been picked by hand.
        val currentInvoice = transaction.period.takeIf {
            paymentMethod == ComposerPaymentMethod.CREDIT_CARD && condition != ComposerCondition.RECURRING
        }

        resetInvoiceQuote()
        _uiState.value = TransactionComposerUiState(
            editingRecordId = recordId,
            supportsSeriesScope = transaction.supportsSeriesScope,
            editScope = TransactionActionScope.SINGLE,
            type = type,
            condition = condition,
            paymentMethod = paymentMethod,
            name = transaction.name,
            amountInput = formattedAmount,
            purchaseDate = transaction.purchaseDate.take(10),
            selectedAccountId = transaction.accountId,
            selectedCardId = transaction.cardId,
            sourceAccountId = transaction.sourceAccountId,
            destinationAccountId = transaction.destinationAccountId,
            selectedCategoryId = transaction.categoryId,
            selectedPersonId = transaction.personId,
            selectedTagIds = transaction.tagIds.toSet(),
            isSettled = transaction.isSettled ?: true,
            note = transaction.note.orEmpty(),
            invoice = InvoicePeriodChoice(selected = currentInvoice, original = currentInvoice),
            selectedInstallmentCount = (transaction.installmentCount ?: 2).coerceIn(2, 48),
            recurrenceFrequency = frequency,
            isSplitEnabled = splitDrafts.size >= 2,
            splitDrafts = splitDrafts,
            isLoadingCatalogs = true,
            // Editing keeps the saved category: it was chosen before, never replace it by a suggestion.
            isCategoryTouched = true,
        )
        baseline = _uiState.value
        recentHistory = emptyList()

        loadCatalogsAndDefaults(period.apiValue, transaction.name)
    }

    fun onEditScopeSelected(scope: TransactionActionScope) {
        _uiState.update { it.copy(editScope = scope, errorMessage = null) }
    }

    private fun loadCatalogsAndDefaults(
        period: String,
        initialName: String,
        inboxItem: InboxItem? = null,
        hasInitialRuleSuggestion: Boolean = false,
    ) {
        viewModelScope.launch {
            val cached = composerRepository.readCachedCatalogs()
            if (cached != null) {
                applyCatalogs(
                    catalogs = cached,
                    defaultPaymentMethod = null,
                    defaultAccountId = null,
                    defaultCardId = null,
                    inboxItem = inboxItem,
                )
            }

            if (inboxItem != null && !hasInitialRuleSuggestion) {
                val suggestion = (financialRepository.fetchInboxRuleSuggestion(inboxItem.id) as? AppResult.Success)?.data
                if (suggestion != null) {
                    _uiState.update { state ->
                        if (state.inboxItemId != inboxItem.id) return@update state
                        state.copy(
                            selectedCategoryId = suggestion.categoryId ?: state.selectedCategoryId,
                            selectedPersonId = suggestion.personId ?: state.selectedPersonId,
                        )
                    }
                }
            }

            val prefs = (financialRepository.fetchUserPreferences() as? AppResult.Success)?.data
            val fresh = composerRepository.refreshCatalogs(period) ?: cached ?: FormCatalogs()
            applyCatalogs(
                catalogs = fresh,
                defaultPaymentMethod = prefs?.defaultPaymentMethod,
                defaultAccountId = prefs?.defaultAccountId,
                defaultCardId = prefs?.defaultCardId,
                inboxItem = inboxItem,
            )

            loadRecentHistory(period)

            if (initialName.isNotBlank()) {
                val logo = composerRepository.lookupEstablishmentLogo(initialName)
                if (!logo.isNullOrBlank()) {
                    _uiState.update { it.copy(resolvedEstablishmentLogo = logo) }
                }
            }
        }
    }

    private fun applyCatalogs(
        catalogs: FormCatalogs,
        defaultPaymentMethod: String?,
        defaultAccountId: String?,
        defaultCardId: String?,
        inboxItem: InboxItem? = null,
    ) {
        _uiState.update { state ->
            val adminPersonId = catalogs.people.firstOrNull { it.isAdmin }?.id
                ?: catalogs.people.firstOrNull()?.id

            val inboxMatch = if (inboxItem != null && state.inboxItemId == inboxItem.id) {
                InboxSourceMatcher.resolve(inboxItem.sourceAppName, catalogs.accounts, catalogs.cards)
            } else {
                null
            }
            val inboxCardId = inboxMatch?.takeIf { it.isCard }?.id
            val inboxAccountId = inboxMatch?.takeIf { !it.isCard }?.id

            val resolvedPaymentMethod = when {
                state.editingRecordId != null -> state.paymentMethod
                inboxCardId != null || state.selectedCardId != null -> ComposerPaymentMethod.CREDIT_CARD
                state.inboxItemId != null -> ComposerPaymentMethod.PIX
                else -> {
                    val candidate = defaultPaymentMethod
                        ?.let { raw -> ComposerPaymentMethod.entries.firstOrNull { it.apiValue == raw } }
                        ?: state.paymentMethod
                    if (state.type == ComposerType.INCOME && candidate == ComposerPaymentMethod.CREDIT_CARD) {
                        ComposerPaymentMethod.PIX
                    } else {
                        candidate
                    }
                }
            }
            val resolvedAccountId = state.selectedAccountId
                ?: inboxAccountId
                ?: defaultAccountId?.takeIf { id -> catalogs.accounts.any { it.id == id } }
                ?: catalogs.accounts.firstOrNull { !it.isArchived }?.id
                ?: catalogs.accounts.firstOrNull()?.id
            val resolvedCardId = state.selectedCardId
                ?: inboxCardId
                ?: defaultCardId?.takeIf { id -> catalogs.cards.any { it.id == id } }
                ?: catalogs.cards.firstOrNull()?.id
            val resolvedDestinationId = state.destinationAccountId
                ?: catalogs.accounts.firstOrNull { it.id != resolvedAccountId }?.id
            // No silent default: as on the web, the user picks the category (recent ones come first),
            // so nothing is saved under "the first category of the list" by accident.
            val resolvedCategoryId = state.selectedCategoryId
                ?.takeIf { id -> catalogs.categories.any { it.id == id } }

            state.copy(
                catalogs = catalogs,
                isLoadingCatalogs = false,
                paymentMethod = if (state.type == ComposerType.TRANSFER) {
                    ComposerPaymentMethod.BANK_TRANSFER
                } else {
                    resolvedPaymentMethod
                },
                selectedPersonId = state.selectedPersonId ?: adminPersonId,
                selectedAccountId = resolvedAccountId,
                selectedCardId = resolvedCardId,
                sourceAccountId = state.sourceAccountId ?: resolvedAccountId,
                destinationAccountId = resolvedDestinationId,
                selectedCategoryId = resolvedCategoryId,
            )
        }
        refreshInvoiceQuote()
    }

    private fun resetInvoiceQuote() {
        invoiceQuoteJob?.cancel()
        invoiceQuoteKey = null
    }

    /**
     * Asks the API which invoice the purchase falls in. Closing day and closing rules live in the
     * API, so the app only shows the answer.
     */
    private fun refreshInvoiceQuote() {
        val state = _uiState.value
        val cardId = state.selectedCardId
        if (!state.canChooseInvoice || cardId == null) return
        val key = cardId to state.purchaseDate
        val isCurrent = state.invoice.quoted != null || state.isLoadingInvoiceQuote
        if (key == invoiceQuoteKey && isCurrent) return

        invoiceQuoteJob?.cancel()
        invoiceQuoteKey = key
        _uiState.update {
            it.copy(invoice = it.invoice.copy(quoted = null), isLoadingInvoiceQuote = true)
        }
        invoiceQuoteJob = viewModelScope.launch {
            val period = composerRepository.quoteInvoicePeriod(cardId, key.second)
            if (invoiceQuoteKey != key) return@launch
            _uiState.update {
                it.copy(
                    invoice = it.invoice.copy(quoted = period),
                    isLoadingInvoiceQuote = false,
                    fieldErrors = if (period != null) it.fieldErrors - ComposerField.INVOICE else it.fieldErrors,
                )
            }
        }
    }

    /** Null goes back to the automatic invoice. */
    fun onInvoicePeriodSelected(period: String?) {
        _uiState.update {
            it.copy(
                invoice = it.invoice.copy(selected = period),
                errorMessage = null,
                fieldErrors = it.fieldErrors - ComposerField.INVOICE,
            )
        }
        refreshInvoiceQuote()
    }

    fun onTypeSelected(type: ComposerType) {
        _uiState.update { state ->
            // Keep the category only if it belongs to the new type; otherwise the user picks again.
            val nextCategory = state.selectedCategoryId
                ?.takeIf { id -> state.catalogs.categories.any { it.id == id && it.type == type.apiValue } }
            val nextMethod = when (type) {
                ComposerType.TRANSFER -> ComposerPaymentMethod.BANK_TRANSFER
                ComposerType.INCOME -> if (state.paymentMethod == ComposerPaymentMethod.CREDIT_CARD) {
                    ComposerPaymentMethod.PIX
                } else {
                    state.paymentMethod
                }
                ComposerType.EXPENSE -> state.paymentMethod
            }
            val nextCondition = if (type == ComposerType.TRANSFER && state.condition == ComposerCondition.INSTALLMENT) {
                ComposerCondition.SINGLE
            } else {
                state.condition
            }
            state.copy(
                type = type,
                paymentMethod = nextMethod,
                condition = nextCondition,
                selectedCategoryId = if (type == ComposerType.TRANSFER) null else nextCategory,
                categorySuggestionSource = if (nextCategory == null) null else state.categorySuggestionSource,
                recentCategoryIds = rankRecentCategories(type),
                isSplitEnabled = if (type == ComposerType.TRANSFER) false else state.isSplitEnabled,
                errorMessage = null,
                fieldErrors = emptyMap(),
            )
        }
    }

    fun onConditionSelected(condition: ComposerCondition) {
        _uiState.update { it.copy(condition = condition, errorMessage = null) }
        if (condition == ComposerCondition.INSTALLMENT) {
            triggerInstallmentPreview()
        }
        refreshInvoiceQuote()
    }

    fun onPaymentMethodSelected(method: ComposerPaymentMethod) {
        _uiState.update {
            it.copy(
                paymentMethod = method,
                errorMessage = null,
                fieldErrors = it.fieldErrors - ComposerField.ACCOUNT - ComposerField.CARD - ComposerField.INVOICE,
            )
        }
        refreshInvoiceQuote()
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                pendingEstablishmentDomain = null,
                errorMessage = null,
                fieldErrors = it.fieldErrors - ComposerField.NAME,
            )
        }
        suggestCategoryFromHistory(value)
        establishmentSearchJob?.cancel()
        val trimmed = value.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(establishmentSearchResults = emptyList(), resolvedEstablishmentLogo = null) }
            return
        }
        establishmentSearchJob = viewModelScope.launch {
            delay(320L)
            val existingLogo = composerRepository.lookupEstablishmentLogo(trimmed)
            val results = composerRepository.searchEstablishmentLogos(trimmed)
            _uiState.update {
                it.copy(
                    resolvedEstablishmentLogo = existingLogo ?: results.firstOrNull { r ->
                        r.name.equals(trimmed, ignoreCase = true)
                    }?.logoUrl,
                    establishmentSearchResults = results.take(5),
                )
            }
        }
    }

    fun onSelectRecentEstablishment(name: String) {
        _uiState.update {
            it.copy(name = name, establishmentSearchResults = emptyList(), fieldErrors = it.fieldErrors - ComposerField.NAME)
        }
        suggestCategoryFromHistory(name)
        viewModelScope.launch {
            val logo = composerRepository.lookupEstablishmentLogo(name)
            _uiState.update { it.copy(resolvedEstablishmentLogo = logo) }
        }
    }

    fun onSelectEstablishmentLogoResult(result: EstablishmentLogoResult) {
        suggestCategoryFromHistory(result.name)
        _uiState.update {
            it.copy(
                fieldErrors = it.fieldErrors - ComposerField.NAME,
                name = result.name,
                resolvedEstablishmentLogo = result.logoUrl,
                pendingEstablishmentDomain = result.domain,
                establishmentSearchResults = emptyList(),
            )
        }
    }

    fun onAmountChanged(raw: String) {
        val masked = maskBrlCurrencyInput(raw)
        _uiState.update { state ->
            val updatedSplits = if (state.isSplitEnabled && state.splitDrafts.size >= 2) {
                redistributeSplitsEqually(masked, state.splitDrafts.map { it.personId })
            } else {
                state.splitDrafts
            }
            state.copy(
                amountInput = masked,
                splitDrafts = updatedSplits,
                errorMessage = null,
                fieldErrors = state.fieldErrors - ComposerField.AMOUNT - ComposerField.SPLIT,
            )
        }
        if (_uiState.value.condition == ComposerCondition.INSTALLMENT) {
            triggerInstallmentPreview()
        }
    }

    private fun triggerInstallmentPreview() {
        installmentJob?.cancel()
        val amount = _uiState.value.parsedAmount ?: return
        installmentJob = viewModelScope.launch {
            delay(240L)
            _uiState.update { it.copy(isLoadingInstallments = true) }
            val options = composerRepository.previewInstallments(amount)
            _uiState.update {
                it.copy(
                    installmentOptions = options,
                    isLoadingInstallments = false,
                )
            }
        }
    }

    fun onInstallmentCountSelected(count: Int) {
        _uiState.update { it.copy(selectedInstallmentCount = count) }
    }

    fun onRecurrenceFrequencySelected(frequency: ComposerRecurrenceFrequency) {
        _uiState.update { it.copy(recurrenceFrequency = frequency) }
    }

    fun onDateSelected(isoDate: String) {
        _uiState.update { it.copy(purchaseDate = isoDate, errorMessage = null) }
        refreshInvoiceQuote()
    }

    fun onAccountSelected(accountId: String) {
        _uiState.update { it.copy(selectedAccountId = accountId, errorMessage = null, fieldErrors = it.fieldErrors - ComposerField.ACCOUNT) }
    }

    fun onCardSelected(cardId: String) {
        if (cardId == _uiState.value.selectedCardId) return
        // Each card closes on its own day, so a month picked for another card no longer applies.
        _uiState.update {
            it.copy(
                selectedCardId = cardId,
                invoice = it.invoice.copy(selected = null),
                errorMessage = null,
                fieldErrors = it.fieldErrors - ComposerField.CARD - ComposerField.INVOICE,
            )
        }
        refreshInvoiceQuote()
    }

    fun swapTransferAccounts() {
        _uiState.update { state ->
            state.copy(
                sourceAccountId = state.destinationAccountId,
                destinationAccountId = state.sourceAccountId,
                errorMessage = null,
            )
        }
    }

    fun onSourceAccountSelected(accountId: String) {
        _uiState.update { it.copy(sourceAccountId = accountId, errorMessage = null, fieldErrors = it.fieldErrors - ComposerField.TRANSFER_ACCOUNTS) }
    }

    fun onDestinationAccountSelected(accountId: String) {
        _uiState.update { it.copy(destinationAccountId = accountId, errorMessage = null, fieldErrors = it.fieldErrors - ComposerField.TRANSFER_ACCOUNTS) }
    }

    fun onCategorySelected(categoryId: String) {
        _uiState.update {
            it.copy(
                selectedCategoryId = categoryId,
                isCategoryTouched = true,
                categorySuggestionSource = null,
                errorMessage = null,
                fieldErrors = it.fieldErrors - ComposerField.CATEGORY,
            )
        }
    }

    fun onPersonSelected(personId: String) {
        _uiState.update { it.copy(selectedPersonId = personId, errorMessage = null) }
    }

    fun onToggleTag(tagId: String) {
        _uiState.update { state ->
            val next = if (tagId in state.selectedTagIds) {
                state.selectedTagIds - tagId
            } else {
                state.selectedTagIds + tagId
            }
            state.copy(selectedTagIds = next)
        }
    }

    fun onCreateTagInline(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingTag = true) }
            when (val result = composerRepository.createTagInline(clean)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isCreatingTag = false,
                            catalogs = state.catalogs.copy(
                                tags = (state.catalogs.tags + result.data).distinctBy { it.id },
                            ),
                            selectedTagIds = state.selectedTagIds + result.data.id,
                        )
                    }
                }

                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isCreatingTag = false,
                            errorMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun onToggleSplitEnabled(enabled: Boolean) {
        _uiState.update { state ->
            if (!enabled) {
                return@update state.copy(isSplitEnabled = false, splitDrafts = emptyList())
            }
            val initialPeople = state.catalogs.people.take(2).map { it.id }
            val drafts = redistributeSplitsEqually(state.amountInput, initialPeople)
            state.copy(isSplitEnabled = true, splitDrafts = drafts, errorMessage = null)
        }
    }

    fun onTogglePersonInSplit(personId: String) {
        _uiState.update { state ->
            val currentIds = state.splitDrafts.map { it.personId }
            val nextIds = if (personId in currentIds) {
                currentIds - personId
            } else {
                currentIds + personId
            }
            state.copy(
                splitDrafts = redistributeSplitsEqually(state.amountInput, nextIds),
                errorMessage = null,
            )
        }
    }

    fun onSplitAmountChanged(personId: String, value: String) {
        val masked = maskBrlCurrencyInput(value)
        _uiState.update { state ->
            state.copy(
                splitDrafts = state.splitDrafts.map { draft ->
                    if (draft.personId == personId) draft.copy(amountInput = masked) else draft
                },
                errorMessage = null,
            )
        }
    }

    fun onSettledToggled(settled: Boolean) {
        _uiState.update { it.copy(isSettled = settled) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(note = note.take(1000)) }
    }

    fun addAttachmentFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingAttachment = true, errorMessage = null) }
            val prepared = mediaPreparer.prepareFromUri(uri)
            prepared.onSuccess { attachment ->
                _uiState.update { state ->
                    state.copy(
                        attachments = state.attachments + attachment,
                        isPreparingAttachment = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isPreparingAttachment = false,
                        errorMessage = error.message ?: "Não foi possível preparar o anexo.",
                    )
                }
            }
        }
    }

    fun createCameraFile(): File = mediaPreparer.createCameraCaptureFile()

    fun removeAttachment(attachment: PendingLocalAttachment) {
        mediaPreparer.deleteFile(attachment.localPath)
        _uiState.update { state ->
            state.copy(attachments = state.attachments.filterNot { it.localPath == attachment.localPath })
        }
    }

    fun onSubmit() {
        val state = _uiState.value
        val name = state.name.trim()
        val amount = state.parsedAmount
        val personId = state.selectedPersonId

        val isTransfer = state.type == ComposerType.TRANSFER
        val isCreditCard = !isTransfer && state.paymentMethod == ComposerPaymentMethod.CREDIT_CARD

        // Every problem is reported at once, next to its own field (same wording as the web form).
        val errors = linkedMapOf<ComposerField, String>()
        if (amount == null || amount <= 0.0) errors[ComposerField.AMOUNT] = "Informe um valor maior que zero."
        if (name.isEmpty()) errors[ComposerField.NAME] = "Informe uma descrição."
        val hasCategoriesForType = state.catalogs.categories.any { it.type == state.type.apiValue }
        if (!isTransfer && hasCategoriesForType && state.selectedCategoryId == null) {
            errors[ComposerField.CATEGORY] = "Selecione uma categoria."
        }
        if (isTransfer) {
            if (state.sourceAccountId == null || state.destinationAccountId == null) {
                errors[ComposerField.TRANSFER_ACCOUNTS] = "Selecione as contas de origem e destino."
            } else if (state.sourceAccountId == state.destinationAccountId) {
                errors[ComposerField.TRANSFER_ACCOUNTS] = "Escolha contas diferentes para a transferência."
            }
        } else if (isCreditCard && state.selectedCardId == null) {
            errors[ComposerField.CARD] = "Selecione um cartão."
        } else if (state.editingRecordId != null && state.canChooseInvoice && state.invoice.effective == null) {
            // Without it the API would silently keep the invoice of the previous card.
            errors[ComposerField.INVOICE] = "Selecione a fatura."
        } else if (!isCreditCard && state.selectedAccountId == null) {
            errors[ComposerField.ACCOUNT] = "Selecione uma conta."
        }

        var splitShares: List<TransactionSplitInput>? = null
        if (state.isSplitEnabled && !isTransfer) {
            val parsed = state.splitDrafts.mapNotNull { draft ->
                val value = parseAmountString(draft.amountInput) ?: return@mapNotNull null
                if (value <= 0.0) return@mapNotNull null
                TransactionSplitInput(personId = draft.personId, amount = roundCents(value))
            }
            val sumCents = parsed.sumOf { (it.amount * 100).roundToInt() }
            val totalCents = ((amount ?: 0.0) * 100).roundToInt()
            when {
                state.splitDrafts.size < 2 -> errors[ComposerField.SPLIT] = "Selecione pelo menos 2 pessoas para dividir."
                parsed.size != state.splitDrafts.size -> errors[ComposerField.SPLIT] = "Preencha um valor válido para cada pessoa."
                amount != null && sumCents != totalCents -> errors[ComposerField.SPLIT] = "A soma da divisão precisa ser igual ao valor total."
                else -> splitShares = parsed
            }
        }

        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    fieldErrors = errors,
                    errorMessage = null,
                    validationAttempt = it.validationAttempt + 1,
                )
            }
            return
        }
        if (personId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Nenhuma pessoa disponível na conta.") }
            return
        }
        amount ?: return

        val roundedAmount = roundCents(amount)
        val editingId = state.editingRecordId
        if (editingId != null) {
            val updatePayload = UpdateTransactionPayload(
                type = state.type.apiValue,
                paymentMethod = if (isTransfer) "bank_transfer" else state.paymentMethod.apiValue,
                name = name,
                amount = roundedAmount,
                purchaseDate = state.purchaseDate,
                invoicePeriod = if (state.canChooseInvoice) state.invoice.periodForUpdate() else null,
                personId = personId,
                accountId = if (!isTransfer && !isCreditCard) state.selectedAccountId else null,
                cardId = if (isCreditCard) state.selectedCardId else null,
                categoryId = if (isTransfer) null else state.selectedCategoryId,
                sourceAccountId = if (isTransfer) state.sourceAccountId else null,
                destinationAccountId = if (isTransfer) state.destinationAccountId else null,
                isSettled = if (isCreditCard) null else state.isSettled,
                note = state.note.trim().takeIf { it.isNotEmpty() },
                tagIds = state.selectedTagIds.toList(),
                splitShares = splitShares,
            )

            viewModelScope.launch {
                _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
                val domainToSave = state.pendingEstablishmentDomain
                if (!domainToSave.isNullOrBlank()) {
                    runCatching { composerRepository.saveEstablishmentLogo(name, domainToSave) }
                }

                when (
                    val result = financialRepository.updateTransaction(
                        recordId = editingId,
                        payload = updatePayload,
                        scope = if (state.supportsSeriesScope) state.editScope else TransactionActionScope.SINGLE,
                    )
                ) {
                    is AppResult.Success -> {
                        val failedAttachments = composerRepository.uploadAttachmentsForTransaction(
                            transactionId = editingId,
                            attachments = state.attachments,
                        )
                        _uiState.update { it.copy(isSubmitting = false) }
                        val msg = if (failedAttachments > 0) {
                            "Lançamento atualizado ($failedAttachments anexo(s) não enviado(s))."
                        } else {
                            "Lançamento atualizado."
                        }
                        _events.emit(ComposerEvent.Submitted(message = msg, queuedOffline = false))
                    }

                    is AppResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = UserMessageMapper.mapAppError(result.error),
                            )
                        }
                    }
                }
            }
            return
        }

        val payload = CreateTransactionPayload(
            type = state.type.apiValue,
            condition = state.condition.apiValue,
            paymentMethod = if (isTransfer) "bank_transfer" else state.paymentMethod.apiValue,
            name = name,
            amount = roundedAmount,
            purchaseDate = state.purchaseDate,
            invoicePeriod = if (state.canChooseInvoice) state.invoice.periodForCreate() else null,
            personId = personId,
            accountId = if (!isTransfer && !isCreditCard) state.selectedAccountId else null,
            cardId = if (isCreditCard) state.selectedCardId else null,
            categoryId = if (isTransfer) null else state.selectedCategoryId,
            sourceAccountId = if (isTransfer) state.sourceAccountId else null,
            destinationAccountId = if (isTransfer) state.destinationAccountId else null,
            installmentCount = if (state.condition == ComposerCondition.INSTALLMENT) {
                state.selectedInstallmentCount
            } else {
                null
            },
            recurrenceFrequency = if (state.condition == ComposerCondition.RECURRING) {
                state.recurrenceFrequency.apiValue
            } else {
                null
            },
            isSettled = if (isCreditCard) null else state.isSettled,
            note = state.note.trim().takeIf { it.isNotEmpty() },
            tagIds = state.selectedTagIds.takeIf { it.isNotEmpty() }?.toList(),
            splitShares = splitShares,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            // Persist selected brand logo mapping best-effort when user picked a Logo.dev result
            val domainToSave = state.pendingEstablishmentDomain
            if (!domainToSave.isNullOrBlank()) {
                runCatching { composerRepository.saveEstablishmentLogo(name, domainToSave) }
            }

            when (
                val outcome = composerRepository.submitTransaction(
                    payload = payload,
                    inboxItemId = state.inboxItemId,
                    attachments = state.attachments,
                )
            ) {
                is SubmitTransactionOutcome.CreatedOnline -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    val msg = when {
                        outcome.failedAttachmentCount > 0 ->
                            "Lançamento salvo (${outcome.failedAttachmentCount} anexo(s) não enviado(s))."
                        state.inboxItemId != null -> "Captura confirmada e lançada."
                        else -> "Lançamento salvo."
                    }
                    _events.emit(ComposerEvent.Submitted(message = msg, queuedOffline = false))
                }

                is SubmitTransactionOutcome.QueuedOffline -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.emit(
                        ComposerEvent.Submitted(
                            message = "Sem conexão: salvo na fila para envio automático.",
                            queuedOffline = true,
                        ),
                    )
                }

                is SubmitTransactionOutcome.Failed -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = UserMessageMapper.mapAppError(outcome.error),
                        )
                    }
                }
            }
        }
    }

    private fun parseAmountString(raw: String): Double? =
        raw.replace(".", "").replace(',', '.').trim().toDoubleOrNull()

    private fun roundCents(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    private fun redistributeSplitsEqually(amountInput: String, personIds: List<String>): List<SplitShareDraft> {
        if (personIds.isEmpty()) return emptyList()
        val total = parseAmountString(amountInput)?.takeIf { it > 0.0 }
            ?: return personIds.map { SplitShareDraft(it, "") }
        val totalCents = (total * 100.0).roundToInt()
        val baseCents = totalCents / personIds.size
        val remainder = totalCents % personIds.size
        return personIds.mapIndexed { index, personId ->
            val cents = baseCents + if (index < remainder) 1 else 0
            val formatted = formatDoubleToBrlMask(cents / 100.0)
            SplitShareDraft(personId = personId, amountInput = formatted)
        }
    }
}
