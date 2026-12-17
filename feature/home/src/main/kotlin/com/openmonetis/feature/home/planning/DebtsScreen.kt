package com.openmonetis.feature.home.planning

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import com.openmonetis.core.designsystem.components.OpenMonetisCelebrationDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.PlanningRepository
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.formatPrettyDatePtBr
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CreateDebtPayload
import com.openmonetis.core.model.DebtAgreementPayload
import com.openmonetis.core.model.DebtBalanceUpdatePayload
import com.openmonetis.core.model.DebtInstallmentItem
import com.openmonetis.core.model.DebtInstallmentPaymentPayload
import com.openmonetis.core.model.DebtItem
import com.openmonetis.core.model.DebtPaymentPayload
import com.openmonetis.core.model.DebtsSnapshot
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.UpdateDebtPayload
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

private val DEBT_PAYMENT_METHOD_OPTIONS = listOf(
    "pix" to "Pix",
    "bank_transfer" to "Transf.",
    "boleto" to "Boleto",
    "debit_card" to "Débito",
    "cash" to "Dinheiro",
)

enum class DebtsFilterTab(val label: String) {
    OPEN("Em aberto"),
    PAID("Quitadas"),
}

data class DebtsUiState(
    val filterTab: DebtsFilterTab = DebtsFilterTab.OPEN,
    val snapshot: DebtsSnapshot? = null,
    val accounts: List<AccountItem> = emptyList(),
    val expenseCategories: List<CategoryItem> = emptyList(),
    val selectedDebt: DebtItem? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    /** Name of a debt the last payment paid off: shown as a celebration, not a snackbar. */
    val paidOffDebtName: String? = null,
)

class DebtsViewModel(
    private val planningRepository: PlanningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DebtsUiState())
    val uiState: StateFlow<DebtsUiState> = _uiState.asStateFlow()

    init {
        loadDebts()
    }

    fun selectFilter(tab: DebtsFilterTab) = _uiState.update { it.copy(filterTab = tab) }
    fun clearPaidOff() = _uiState.update { it.copy(paidOffDebtName = null) }
    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun loadDebts() {
        viewModelScope.launch {
            val cached = planningRepository.readCachedDebts()
            if (cached != null) _uiState.update { it.copy(snapshot = cached) }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val (debtsRes, accounts, categories) = coroutineScope {
                val dDef = async { planningRepository.refreshDebts() }
                val aDef = async { planningRepository.fetchActiveAccounts() }
                val cDef = async { planningRepository.fetchExpenseCategories() }
                Triple(dDef.await(), aDef.await(), cDef.await())
            }

            val error = debtsRes.error
            _uiState.update { state ->
                val updatedSnapshot = debtsRes.data ?: state.snapshot
                val updatedSelected = state.selectedDebt?.let { cur ->
                    updatedSnapshot?.items?.firstOrNull { it.id == cur.id } ?: cur
                }
                state.copy(
                    snapshot = updatedSnapshot,
                    accounts = accounts.ifEmpty { state.accounts },
                    expenseCategories = categories.ifEmpty { state.expenseCategories },
                    selectedDebt = updatedSelected,
                    isLoading = false,
                    isOffline = debtsRes.fromCache && error != null,
                    errorMessage = if (debtsRes.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun openDebtDetail(debt: DebtItem) {
        _uiState.update { it.copy(selectedDebt = debt) }
        viewModelScope.launch {
            val fresh = planningRepository.fetchDebtById(debt.id)
            if (fresh is AppResult.Success) {
                _uiState.update { state ->
                    if (state.selectedDebt?.id == debt.id) state.copy(selectedDebt = fresh.data) else state
                }
            }
        }
    }

    fun dismissDebtDetail() {
        _uiState.update { it.copy(selectedDebt = null) }
    }

    fun createDebt(payload: CreateDebtPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.createDebt(payload)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Dívida cadastrada.") }
                    onDone()
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun updateDebt(debtId: String, payload: UpdateDebtPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.updateDebt(debtId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = if (it.selectedDebt?.id == debtId) result.data else it.selectedDebt,
                            feedbackMessage = "Dívida atualizada.",
                        )
                    }
                    onDone()
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun deleteDebt(debtId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.deleteDebt(debtId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, selectedDebt = null, feedbackMessage = "Dívida excluída.")
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun updateBalance(debtId: String, payload: DebtBalanceUpdatePayload) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.updateDebtBalance(debtId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = result.data,
                            feedbackMessage = "Saldo atualizado.",
                        )
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun recordPayment(debtId: String, payload: DebtPaymentPayload) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.createDebtPayment(debtId, payload)) {
                is AppResult.Success -> {
                    // The API marks the debt "paid" once settled: that is the moment to celebrate.
                    val wasPaid = _uiState.value.selectedDebt?.takeIf { it.id == debtId }?.status == "paid"
                    val paidOff = result.data.status == "paid" && !wasPaid
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = result.data,
                            feedbackMessage = if (paidOff) null else "Pagamento registrado.",
                            paidOffDebtName = if (paidOff) result.data.name else it.paidOffDebtName,
                        )
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun createAgreement(debtId: String, payload: DebtAgreementPayload) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.createDebtAgreement(debtId, payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = result.data,
                            feedbackMessage = "Acordo registrado.",
                        )
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun payInstallment(debtId: String, number: Int, payload: DebtInstallmentPaymentPayload) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.payDebtInstallment(debtId, number, payload)) {
                is AppResult.Success -> {
                    // The API marks the debt "paid" once settled: that is the moment to celebrate.
                    val wasPaid = _uiState.value.selectedDebt?.takeIf { it.id == debtId }?.status == "paid"
                    val paidOff = result.data.status == "paid" && !wasPaid
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = result.data,
                            feedbackMessage = if (paidOff) null else "Parcela paga.",
                            paidOffDebtName = if (paidOff) result.data.name else it.paidOffDebtName,
                        )
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun undoLastChange(debtId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.undoDebtLastChange(debtId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedDebt = result.data,
                            feedbackMessage = "Último movimento desfeito.",
                        )
                    }
                    loadDebts()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    viewModel: DebtsViewModel,
    hideValues: Boolean = false,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtItem?>(null) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    uiState.paidOffDebtName?.let { debtName ->
        OpenMonetisCelebrationDialog(
            title = "Dívida quitada!",
            message = "\"$debtName\" está paga. Um compromisso a menos no seu mês.",
            onDismiss = viewModel::clearPaidOff,
        )
    }

    val allDebts = uiState.snapshot?.items.orEmpty()
    val openDebts = remember(allDebts) { allDebts.filter { it.status != "paid" } }
    val paidDebts = remember(allDebts) { allDebts.filter { it.status == "paid" } }
    val visibleDebts = if (uiState.filterTab == DebtsFilterTab.OPEN) openDebts else paidDebts

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
            isRefreshing = uiState.isLoading && uiState.snapshot != null,
            onRefresh = viewModel::loadDebts,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .swipeBetweenTabs(
                        currentIndex = DebtsFilterTab.entries.indexOf(uiState.filterTab),
                        tabCount = DebtsFilterTab.entries.size,
                    ) { viewModel.selectFilter(DebtsFilterTab.entries[it]) },
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 96.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "debts_filter") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(colors.secondary)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
                        listOf(
                            DebtsFilterTab.OPEN to "Em aberto (${openDebts.size})",
                            DebtsFilterTab.PAID to "Quitadas (${paidDebts.size})",
                        ).forEach { (tab, label) ->
                            val selected = tab == uiState.filterTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(if (selected) colors.card else colors.secondary)
                                    .then(
                                        if (selected) Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius)) else Modifier,
                                    )
                                    .clickable { viewModel.selectFilter(tab) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.foreground else colors.mutedForeground,
                                )
                            }
                        }
                    }
                }

                val totals = uiState.snapshot?.totals
                if (totals != null && allDebts.isNotEmpty()) {
                    item(key = "debts_totals_card") {
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Saldo devedor atual", style = MaterialTheme.typography.labelMedium, color = colors.mutedForeground)
                                        OpenMonetisMoneyText(
                                            amount = totals.balance,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                                            color = if (totals.balance > 0.004) colors.destructive else colors.success,
                                            hideValues = hideValues,
                                            animateChanges = false,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(colors.secondary)
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "${totals.activeCount} ativa(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = colors.mutedForeground,
                                        )
                                    }
                                }

                                HorizontalDivider(color = colors.border)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text("Original", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                        OpenMonetisMoneyText(
                                            amount = totals.originalAmount,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.foreground,
                                            hideValues = hideValues,
                                            animateChanges = false,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Juros / ajustes", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                        OpenMonetisMoneyText(
                                            amount = totals.accruedAmount,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (totals.accruedAmount > 0.004) colors.warning else colors.foreground,
                                            showPlusSign = totals.accruedAmount > 0.004,
                                            hideValues = hideValues,
                                            animateChanges = false,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Total pago", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                        OpenMonetisMoneyText(
                                            amount = totals.paidAmount,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.success,
                                            hideValues = hideValues,
                                            animateChanges = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.snapshot == null && uiState.isLoading) {
                    item(key = "debts_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (uiState.snapshot == null && uiState.errorMessage != null) {
                    item(key = "debts_error") {
                        OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                    }
                } else if (visibleDebts.isEmpty()) {
                    item(key = "debts_empty") {
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.MoneyOff, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (uiState.filterTab == DebtsFilterTab.OPEN) "Nenhuma dívida em aberto" else "Nenhuma dívida quitada",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = "Registre dívidas atrasadas, negocie acordos e acompanhe pagamentos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                    }
                } else {
                    items(items = visibleDebts, key = { it.id }) { debt ->
                        DebtListCard(
                            debt = debt,
                            hideValues = hideValues,
                            onClick = { viewModel.openDebtDetail(debt) },
                        )
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Dívidas",
            hazeState = hazeState,
            navigationIcon = if (showBackButton) {
                {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar", tint = colors.foreground)
                    }
                }
            } else {
                null
            },
            actions = { if (uiState.isOffline) OpenMonetisOfflinePill() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        FloatingActionButton(
            onClick = {
                editingDebt = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Nova dívida", modifier = Modifier.size(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    val selected = uiState.selectedDebt
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissDebtDetail,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            DebtDetailSheetContent(
                debt = selected,
                accounts = uiState.accounts,
                isSubmitting = uiState.isSubmitting,
                hideValues = hideValues,
                onEdit = {
                    viewModel.dismissDebtDetail()
                    editingDebt = selected
                    showEditor = true
                },
                onDelete = { viewModel.deleteDebt(selected.id) },
                onRecordPayment = { payload -> viewModel.recordPayment(selected.id, payload) },
                onUpdateBalance = { payload -> viewModel.updateBalance(selected.id, payload) },
                onCreateAgreement = { payload -> viewModel.createAgreement(selected.id, payload) },
                onPayInstallment = { number, payload -> viewModel.payInstallment(selected.id, number, payload) },
                onUndo = { viewModel.undoLastChange(selected.id) },
            )
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSubmitting) showEditor = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            DebtEditorSheetContent(
                editing = editingDebt,
                categories = uiState.expenseCategories,
                isSubmitting = uiState.isSubmitting,
                onCreate = { payload -> viewModel.createDebt(payload) { showEditor = false } },
                onUpdate = { id, payload -> viewModel.updateDebt(id, payload) { showEditor = false } },
            )
        }
    }
}

@Composable
private fun DebtListCard(
    debt: DebtItem,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val statusColor = when (debt.status) {
        "paid" -> colors.success
        "renegotiated" -> colors.info
        else -> colors.destructive
    }
    val statusLabel = when (debt.status) {
        "paid" -> "Quitada"
        "renegotiated" -> "Renegociada"
        else -> "Em aberto"
    }
    val denominator = (debt.paidAmount + debt.balance).coerceAtLeast(1.0)
    val paidFraction = (debt.paidAmount / denominator).toFloat().coerceIn(0f, 1f)

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = debt.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = when {
                        debt.status == "paid" -> "Quitada · Original ${MoneyFormatter.formatBrl(debt.originalAmount)}"
                        debt.nextInstallment != null -> {
                            val next = debt.nextInstallment!!
                            val label = if (next.isDownPayment) "Entrada" else "Parcela ${next.number}"
                            "$label em ${formatPrettyDatePtBr(next.dueDate)}"
                        }
                        debt.daysOverdue > 0 -> "${debt.daysOverdue} dias em atraso"
                        else -> "Vencimento: ${formatPrettyDatePtBr(debt.originalDueDate)}"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (debt.overdueInstallmentCount > 0 || debt.daysOverdue > 0) colors.destructive else colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                    )
                }
            }

            if (debt.paidAmount > 0.004 || debt.status == "paid") {
                OpenMonetisTickProgressBar(
                    progress = paidFraction,
                    fillColor = if (debt.status == "paid") colors.success else colors.brand,
                    height = 7.dp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Saldo atual", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = debt.balance,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (debt.balance > 0.004) colors.foreground else colors.success,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Pago", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = debt.paidAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.success,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtDetailSheetContent(
    debt: DebtItem,
    accounts: List<AccountItem>,
    isSubmitting: Boolean,
    hideValues: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRecordPayment: (DebtPaymentPayload) -> Unit,
    onUpdateBalance: (DebtBalanceUpdatePayload) -> Unit,
    onCreateAgreement: (DebtAgreementPayload) -> Unit,
    onPayInstallment: (Int, DebtInstallmentPaymentPayload) -> Unit,
    onUndo: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    var showPayDialog by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var showAgreementDialog by remember { mutableStateOf(false) }
    var payingInstallment by remember { mutableStateOf<DebtInstallmentItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(debt.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.foreground)
                Text(
                    text = "Vencimento original: ${formatPrettyDatePtBr(debt.originalDueDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            IconButton(onClick = onEdit, enabled = !isSubmitting) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = colors.foreground)
            }
            IconButton(onClick = { confirmDelete = true }, enabled = !isSubmitting) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir", tint = colors.destructive)
            }
        }

        OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Saldo atual", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                OpenMonetisMoneyText(
                    amount = debt.balance,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    color = if (debt.balance > 0.004) colors.destructive else colors.success,
                    hideValues = hideValues,
                    animateChanges = false,
                )
                HorizontalDivider(color = colors.border)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Original", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = debt.originalAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Juros", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = debt.accruedAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (debt.accruedAmount > 0.004) colors.warning else colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Pago", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = debt.paidAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.success,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                }
                debt.note?.takeIf { it.isNotBlank() }?.let { noteText ->
                    HorizontalDivider(color = colors.border)
                    Text(noteText, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                }
            }
        }

        // Actions for open debts
        if (debt.status != "paid") {
            if (debt.agreement == null) {
                OpenMonetisPrimaryButton(
                    text = "Registrar pagamento",
                    onClick = { showPayDialog = true },
                    loading = isSubmitting,
                    leadingIcon = Icons.Outlined.Payments,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OpenMonetisSecondaryButton(
                        text = "Atualizar saldo",
                        onClick = { showBalanceDialog = true },
                        enabled = !isSubmitting,
                        leadingIcon = Icons.AutoMirrored.Outlined.TrendingUp,
                        modifier = Modifier.weight(1f),
                    )
                    OpenMonetisSecondaryButton(
                        text = "Fazer acordo",
                        onClick = { showAgreementDialog = true },
                        enabled = !isSubmitting,
                        leadingIcon = Icons.Outlined.Handshake,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Agreement installments list
        debt.agreement?.let { agreement ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Parcelas do acordo (${agreement.installments.count { it.isPaid }}/${agreement.installments.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                )
                OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(0.dp)) {
                    agreement.installments.forEachIndexed { idx, inst ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (inst.isDownPayment) "Entrada" else "Parcela ${inst.number}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = formatPrettyDatePtBr(inst.dueDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (inst.isOverdue && !inst.isPaid) colors.destructive else colors.mutedForeground,
                                )
                            }
                            OpenMonetisMoneyText(
                                amount = inst.amount,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (inst.isPaid) colors.success else colors.foreground,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                            if (inst.isPaid) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Paga", tint = colors.success, modifier = Modifier.size(20.dp))
                            } else {
                                TextButton(
                                    onClick = { payingInstallment = inst },
                                    enabled = !isSubmitting,
                                ) {
                                    Text("Pagar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (idx < agreement.installments.lastIndex) {
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }

        // Undo last action
        if (debt.entries.size > 1) {
            OpenMonetisSecondaryButton(
                text = "Desfazer último movimento",
                onClick = onUndo,
                enabled = !isSubmitting,
                leadingIcon = Icons.AutoMirrored.Outlined.Undo,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // History entries
        if (debt.entries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Histórico", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.foreground)
                OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(0.dp)) {
                    debt.entries.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = when (entry.kind) {
                                        "initial" -> "Registro inicial"
                                        "balance_update" -> "Atualização de saldo"
                                        "payment" -> "Pagamento"
                                        "agreement" -> "Acordo firmado"
                                        "installment_payment" -> "Parcela ${entry.installmentNumber ?: ""} paga".trim()
                                        else -> entry.kind
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = listOfNotNull(
                                        formatPrettyDatePtBr(entry.date),
                                        entry.accountName,
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                            }
                            OpenMonetisMoneyText(
                                amount = entry.amount,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (entry.amount < 0.0) colors.success else colors.foreground,
                                showPlusSign = entry.amount > 0.004,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                        }
                        if (idx < debt.entries.lastIndex) {
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.card,
            title = { Text("Excluir dívida?") },
            text = { Text("\"${debt.name}\", seu histórico e os lançamentos de pagamento vinculados serão removidos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) {
                    Text("Excluir", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }

    if (showPayDialog) {
        DebtPaymentDialog(
            title = "Pagar dívida",
            defaultAmount = debt.balance,
            fixedAmount = false,
            accounts = accounts,
            onDismiss = { showPayDialog = false },
            onConfirm = { amount, date, accountId, method ->
                showPayDialog = false
                onRecordPayment(
                    DebtPaymentPayload(
                        amount = amount,
                        date = date,
                        accountId = accountId,
                        paymentMethod = method,
                        categoryId = debt.paymentCategoryId,
                    ),
                )
            },
        )
    }

    val instToPay = payingInstallment
    if (instToPay != null) {
        DebtPaymentDialog(
            title = if (instToPay.isDownPayment) "Pagar entrada" else "Pagar parcela ${instToPay.number}",
            defaultAmount = instToPay.amount,
            fixedAmount = true,
            accounts = accounts,
            onDismiss = { payingInstallment = null },
            onConfirm = { _, date, accountId, method ->
                payingInstallment = null
                onPayInstallment(
                    instToPay.number,
                    DebtInstallmentPaymentPayload(
                        date = date,
                        accountId = accountId,
                        paymentMethod = method,
                        categoryId = debt.paymentCategoryId,
                    ),
                )
            },
        )
    }

    if (showBalanceDialog) {
        DebtUpdateBalanceDialog(
            currentBalance = debt.balance,
            onDismiss = { showBalanceDialog = false },
            onConfirm = { balance, date ->
                showBalanceDialog = false
                onUpdateBalance(DebtBalanceUpdatePayload(balance = balance, date = date))
            },
        )
    }

    if (showAgreementDialog) {
        DebtAgreementDialog(
            currentBalance = debt.balance,
            onDismiss = { showAgreementDialog = false },
            onConfirm = { payload ->
                showAgreementDialog = false
                onCreateAgreement(payload)
            },
        )
    }
}

@Composable
private fun DebtEditorSheetContent(
    editing: DebtItem?,
    categories: List<CategoryItem>,
    isSubmitting: Boolean,
    onCreate: (CreateDebtPayload) -> Unit,
    onUpdate: (String, UpdateDebtPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val isEditing = editing != null

    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var originalMasked by remember(editing?.id) {
        mutableStateOf(editing?.originalAmount?.let { formatDoubleToBrlMask(it) }.orEmpty())
    }
    var currentMasked by remember(editing?.id) { mutableStateOf("") }
    var originalDueDate by remember(editing?.id) {
        mutableStateOf(editing?.originalDueDate ?: LocalDate.now().toString())
    }
    var recordedAsExpense by remember(editing?.id) { mutableStateOf(editing?.recordedAsExpense ?: false) }
    var paymentCategoryId by remember(editing?.id) { mutableStateOf(editing?.paymentCategoryId) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (isEditing) "Editar dívida" else "Nova dívida",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.foreground,
        )

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = "Credor ou descrição",
            placeholder = "Ex.: Cartão antigo, Financiamento",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        if (!isEditing) {
            OpenMonetisCurrencyField(
                value = originalMasked,
                onValueChange = {
                    originalMasked = it
                    localError = null
                },
                label = "Valor original",
            )
            OpenMonetisCurrencyField(
                value = currentMasked,
                onValueChange = { currentMasked = it },
                label = "Saldo cobrado hoje (opcional)",
                placeholder = "Igual ao original se vazio",
            )
            OpenMonetisDatePickerField(
                label = "Data de vencimento original",
                isoDate = originalDueDate,
                onDateSelected = { originalDueDate = it },
            )
            OpenMonetisSurfaceCard(
                containerColor = colors.background,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { recordedAsExpense = !recordedAsExpense },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Já registrada como despesa", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                        Text(
                            "Se ativo, pagamentos movimentam a conta sem duplicar despesa",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    Switch(
                        checked = recordedAsExpense,
                        onCheckedChange = { recordedAsExpense = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.primaryForeground,
                            checkedTrackColor = colors.primary,
                        ),
                    )
                }
            }
        }

        if (categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categoria para pagamentos (opcional)", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val noneSelected = paymentCategoryId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                            .background(if (noneSelected) colors.primary else colors.background)
                            .border(1.dp, if (noneSelected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                            .clickable { paymentCategoryId = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Padrão", style = MaterialTheme.typography.labelMedium, color = if (noneSelected) colors.primaryForeground else colors.foreground)
                    }
                    categories.forEach { cat ->
                        val selected = paymentCategoryId == cat.id
                        val label = if (!cat.parentName.isNullOrBlank()) "${cat.parentName} › ${cat.name}" else cat.name
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(if (selected) colors.primary else colors.background)
                                .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                .clickable { paymentCategoryId = cat.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.primaryForeground else colors.foreground)
                        }
                    }
                }
            }
        }

        OpenMonetisTextField(
            value = note,
            onValueChange = { note = it },
            label = "Observação (opcional)",
            placeholder = "Detalhes do contrato ou negociação",
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = if (isEditing) "Salvar alterações" else "Cadastrar dívida",
            loading = isSubmitting,
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    localError = "Informe o nome da dívida."
                    return@OpenMonetisPrimaryButton
                }
                if (editing == null) {
                    val original = parseBrlCurrencyMask(originalMasked)
                    if (original == null || original <= 0.0) {
                        localError = "Informe o valor original."
                        return@OpenMonetisPrimaryButton
                    }
                    val current = parseBrlCurrencyMask(currentMasked)
                    onCreate(
                        CreateDebtPayload(
                            name = trimmed,
                            originalAmount = original,
                            originalDueDate = originalDueDate,
                            currentBalance = current,
                            recordedAsExpense = recordedAsExpense,
                            paymentCategoryId = paymentCategoryId,
                            note = note.trim().takeIf { it.isNotEmpty() },
                        ),
                    )
                } else {
                    onUpdate(
                        editing.id,
                        UpdateDebtPayload(
                            name = trimmed,
                            paymentCategoryId = paymentCategoryId,
                            note = note.trim().takeIf { it.isNotEmpty() },
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun DebtPaymentDialog(
    title: String,
    defaultAmount: Double,
    fixedAmount: Boolean,
    accounts: List<AccountItem>,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, date: String, accountId: String, paymentMethod: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var amountMasked by remember { mutableStateOf(formatDoubleToBrlMask(defaultAmount)) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var paymentMethod by remember { mutableStateOf("pix") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (fixedAmount) {
                    Text(
                        text = "Valor da parcela: ${MoneyFormatter.formatBrl(defaultAmount)}",
                        style = MaterialTheme.typography.titleSmall.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                } else {
                    OpenMonetisCurrencyField(
                        value = amountMasked,
                        onValueChange = {
                            amountMasked = it
                            localError = null
                        },
                        label = "Valor do pagamento",
                    )
                }

                OpenMonetisDatePickerField(
                    label = "Data do pagamento",
                    isoDate = date,
                    onDateSelected = { date = it },
                )

                if (accounts.isEmpty()) {
                    Text("Cadastre uma conta primeiro.", style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Conta pagadora", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accounts.forEach { acc ->
                                val selected = acc.id == selectedAccountId
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.background)
                                        .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .clickable { selectedAccountId = acc.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OpenMonetisBrandLogo(logo = acc.logo, fallbackIcon = Icons.Outlined.AccountBalance, size = 18.dp)
                                    Text(acc.name, style = MaterialTheme.typography.labelMedium, color = colors.foreground)
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Meio de pagamento", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DEBT_PAYMENT_METHOD_OPTIONS.forEach { (value, label) ->
                            val selected = paymentMethod == value
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(if (selected) colors.primary else colors.background)
                                    .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .clickable { paymentMethod = value }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.primaryForeground else colors.foreground)
                            }
                        }
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = if (fixedAmount) defaultAmount else parseBrlCurrencyMask(amountMasked)
                    when {
                        amount == null || amount <= 0.0 -> localError = "Informe um valor maior que zero."
                        selectedAccountId.isBlank() -> localError = "Selecione uma conta."
                        else -> onConfirm(amount, date, selectedAccountId, paymentMethod)
                    }
                },
            ) {
                Text("Confirmar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun DebtUpdateBalanceDialog(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (balance: Double, date: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var balanceMasked by remember { mutableStateOf(formatDoubleToBrlMask(currentBalance)) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Atualizar saldo da dívida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OpenMonetisCurrencyField(
                    value = balanceMasked,
                    onValueChange = {
                        balanceMasked = it
                        localError = null
                    },
                    label = "Novo saldo atualizado",
                )
                OpenMonetisDatePickerField(
                    label = "Data da atualização",
                    isoDate = date,
                    onDateSelected = { date = it },
                )
                if (!localError.isNullOrBlank()) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = parseBrlCurrencyMask(balanceMasked)
                    if (parsed == null || parsed <= 0.0) {
                        localError = "Informe um saldo maior que zero."
                        return@TextButton
                    }
                    onConfirm(parsed, date)
                },
            ) {
                Text("Atualizar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun DebtAgreementDialog(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (DebtAgreementPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var totalMasked by remember { mutableStateOf(formatDoubleToBrlMask(currentBalance)) }
    var installmentsText by remember { mutableStateOf("6") }
    var firstDueDate by remember { mutableStateOf(LocalDate.now().plusMonths(1).toString()) }
    var downPaymentMasked by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Renegociar acordo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OpenMonetisCurrencyField(
                    value = totalMasked,
                    onValueChange = {
                        totalMasked = it
                        localError = null
                    },
                    label = "Valor total do acordo",
                )
                OpenMonetisTextField(
                    value = installmentsText,
                    onValueChange = {
                        installmentsText = it.filter { ch -> ch.isDigit() }.take(3)
                        localError = null
                    },
                    label = "Número de parcelas",
                    placeholder = "Ex.: 6",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OpenMonetisDatePickerField(
                    label = "1º vencimento",
                    isoDate = firstDueDate,
                    onDateSelected = { firstDueDate = it },
                )
                OpenMonetisCurrencyField(
                    value = downPaymentMasked,
                    onValueChange = { downPaymentMasked = it },
                    label = "Entrada (opcional)",
                )
                if (!localError.isNullOrBlank()) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val total = parseBrlCurrencyMask(totalMasked)
                    val count = installmentsText.toIntOrNull()
                    val down = parseBrlCurrencyMask(downPaymentMasked)
                    when {
                        total == null || total <= 0.0 -> localError = "Informe o valor total do acordo."
                        count == null || count < 1 || count > 120 -> localError = "Parcelas entre 1 e 120."
                        down != null && down >= total -> localError = "A entrada deve ser menor que o total."
                        else -> onConfirm(
                            DebtAgreementPayload(
                                totalAmount = total,
                                installmentCount = count,
                                firstDueDate = firstDueDate,
                                downPaymentAmount = down,
                                downPaymentDueDate = if (down != null) firstDueDate else null,
                            ),
                        )
                    }
                },
            ) {
                Text("Firmar acordo", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
