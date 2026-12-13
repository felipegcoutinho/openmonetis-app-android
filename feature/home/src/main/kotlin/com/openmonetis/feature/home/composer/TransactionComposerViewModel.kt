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
) {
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
            selectedInstallmentCount = (transaction.installmentCount ?: 2).coerceIn(2, 48),
            recurrenceFrequency = frequency,
            isSplitEnabled = splitDrafts.size >= 2,
            splitDrafts = splitDrafts,
            isLoadingCatalogs = true,
        )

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
            val resolvedCategoryId = state.selectedCategoryId
                ?: catalogs.categories.firstOrNull { it.type == state.type.apiValue }?.id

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
    }

    fun onTypeSelected(type: ComposerType) {
        _uiState.update { state ->
            val nextCategory = state.catalogs.categories.firstOrNull { it.type == type.apiValue }?.id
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
                isSplitEnabled = if (type == ComposerType.TRANSFER) false else state.isSplitEnabled,
                errorMessage = null,
            )
        }
    }

    fun onConditionSelected(condition: ComposerCondition) {
        _uiState.update { it.copy(condition = condition, errorMessage = null) }
        if (condition == ComposerCondition.INSTALLMENT) {
            triggerInstallmentPreview()
        }
    }

    fun onPaymentMethodSelected(method: ComposerPaymentMethod) {
        _uiState.update { it.copy(paymentMethod = method, errorMessage = null) }
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                pendingEstablishmentDomain = null,
                errorMessage = null,
            )
        }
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
        _uiState.update { it.copy(name = name, establishmentSearchResults = emptyList()) }
        viewModelScope.launch {
            val logo = composerRepository.lookupEstablishmentLogo(name)
            _uiState.update { it.copy(resolvedEstablishmentLogo = logo) }
        }
    }

    fun onSelectEstablishmentLogoResult(result: EstablishmentLogoResult) {
        _uiState.update {
            it.copy(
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
    }

    fun onAccountSelected(accountId: String) {
        _uiState.update { it.copy(selectedAccountId = accountId, errorMessage = null) }
    }

    fun onCardSelected(cardId: String) {
        _uiState.update { it.copy(selectedCardId = cardId, errorMessage = null) }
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
        _uiState.update { it.copy(sourceAccountId = accountId, errorMessage = null) }
    }

    fun onDestinationAccountSelected(accountId: String) {
        _uiState.update { it.copy(destinationAccountId = accountId, errorMessage = null) }
    }

    fun onCategorySelected(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, errorMessage = null) }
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

        if (name.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Informe o nome ou estabelecimento.") }
            return
        }
        if (amount == null || amount <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Informe um valor maior que zero.") }
            return
        }
        if (personId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Nenhuma pessoa disponível na conta.") }
            return
        }

        val isTransfer = state.type == ComposerType.TRANSFER
        val isCreditCard = !isTransfer && state.paymentMethod == ComposerPaymentMethod.CREDIT_CARD

        if (isTransfer) {
            if (state.sourceAccountId == null || state.destinationAccountId == null) {
                _uiState.update { it.copy(errorMessage = "Selecione as contas de origem e destino.") }
                return
            }
            if (state.sourceAccountId == state.destinationAccountId) {
                _uiState.update { it.copy(errorMessage = "Escolha contas diferentes para a transferência.") }
                return
            }
        } else if (isCreditCard && state.selectedCardId == null) {
            _uiState.update { it.copy(errorMessage = "Selecione um cartão de crédito.") }
            return
        } else if (!isCreditCard && state.selectedAccountId == null) {
            _uiState.update { it.copy(errorMessage = "Selecione uma conta.") }
            return
        }

        val splitShares: List<TransactionSplitInput>? = if (state.isSplitEnabled && !isTransfer) {
            if (state.splitDrafts.size < 2) {
                _uiState.update { it.copy(errorMessage = "Selecione pelo menos 2 pessoas para dividir.") }
                return
            }
            val parsed = state.splitDrafts.mapNotNull { draft ->
                val value = parseAmountString(draft.amountInput) ?: return@mapNotNull null
                if (value <= 0.0) return@mapNotNull null
                TransactionSplitInput(personId = draft.personId, amount = roundCents(value))
            }
            if (parsed.size != state.splitDrafts.size) {
                _uiState.update { it.copy(errorMessage = "Preencha um valor válido para cada pessoa.") }
                return
            }
            val sumCents = parsed.sumOf { (it.amount * 100).roundToInt() }
            val totalCents = (amount * 100).roundToInt()
            if (sumCents != totalCents) {
                _uiState.update { it.copy(errorMessage = "A soma da divisão precisa ser igual ao valor total.") }
                return
            }
            parsed
        } else {
            null
        }

        val roundedAmount = roundCents(amount)
        val editingId = state.editingRecordId
        if (editingId != null) {
            val updatePayload = UpdateTransactionPayload(
                type = state.type.apiValue,
                paymentMethod = if (isTransfer) "bank_transfer" else state.paymentMethod.apiValue,
                name = name,
                amount = roundedAmount,
                purchaseDate = state.purchaseDate,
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
