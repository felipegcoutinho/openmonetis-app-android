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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.PlanningRepository
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisFullWidthMonthBar
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.BudgetItem
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CreateBudgetPayload
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.UpdateBudgetRulePayload
import com.openmonetis.core.model.YearMonthPeriod
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetsUiState(
    val period: YearMonthPeriod = YearMonthPeriod.current(),
    val overview: BudgetOverview? = null,
    val previousOverview: BudgetOverview? = null,
    val expenseCategories: List<CategoryItem> = emptyList(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
)

class BudgetsViewModel(
    private val planningRepository: PlanningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetsUiState())
    val uiState: StateFlow<BudgetsUiState> = _uiState.asStateFlow()

    init {
        loadBudgets()
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun previousMonth() {
        val next = _uiState.value.period.previous()
        _uiState.update { it.copy(period = next) }
        loadBudgets(next)
    }

    fun nextMonth() {
        val next = _uiState.value.period.next()
        _uiState.update { it.copy(period = next) }
        loadBudgets(next)
    }

    fun loadBudgets(period: YearMonthPeriod = _uiState.value.period) {
        viewModelScope.launch {
            val cached = planningRepository.readCachedBudgets(period.apiValue)
            if (cached != null) _uiState.update { it.copy(overview = cached) }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val prevPeriod = period.previous()
            val (currentRes, prevRes, categories) = coroutineScope {
                val curDef = async { planningRepository.refreshBudgets(period.apiValue) }
                val prevDef = async { planningRepository.refreshBudgets(prevPeriod.apiValue) }
                val catDef = async { planningRepository.fetchExpenseCategories() }
                Triple(curDef.await(), prevDef.await(), catDef.await())
            }

            val error = currentRes.error
            _uiState.update { state ->
                state.copy(
                    overview = currentRes.data ?: state.overview,
                    previousOverview = prevRes.data,
                    expenseCategories = categories.ifEmpty { state.expenseCategories },
                    isLoading = false,
                    isOffline = currentRes.fromCache && error != null,
                    errorMessage = if (currentRes.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun createBudget(categoryId: String, amount: Double, repeatMonthly: Boolean, onDone: () -> Unit) {
        val period = _uiState.value.period.apiValue
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val result = planningRepository.createBudget(
                    CreateBudgetPayload(
                        categoryId = categoryId,
                        period = period,
                        amount = amount,
                        repeatMonthly = repeatMonthly,
                    ),
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Orçamento criado.") }
                    onDone()
                    loadBudgets()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun updateBudget(item: BudgetItem, amount: Double, scope: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (item.recurrence != null) {
                planningRepository.updateBudgetRule(
                    ruleId = item.recurrence!!.ruleId,
                    payload = UpdateBudgetRulePayload(scope = scope, period = item.period, amount = amount),
                )
            } else {
                val id = item.budgetId ?: item.id
                planningRepository.updateBudgetAmount(id, amount)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Orçamento atualizado.") }
                    onDone()
                    loadBudgets()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun repeatBudget(item: BudgetItem, onDone: () -> Unit) {
        val id = item.budgetId ?: item.id
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.repeatBudget(id)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Orçamento definido como mensal.") }
                    onDone()
                    loadBudgets()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun removeBudget(item: BudgetItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (item.recurrence != null) {
                planningRepository.stopBudgetRule(item.recurrence!!.ruleId, item.period)
            } else {
                planningRepository.deleteBudget(item.budgetId ?: item.id)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (item.recurrence != null) {
                                "Recorrência encerrada a partir deste mês."
                            } else {
                                "Orçamento removido."
                            },
                        )
                    }
                    onDone()
                    loadBudgets()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun copyFromPreviousMonth() {
        val prevItems = _uiState.value.previousOverview?.items.orEmpty()
        val copyableIds = prevItems.mapNotNull { it.budgetId }.distinct()
        if (copyableIds.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Nenhum orçamento avulso encontrado no mês anterior.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (
                val result = planningRepository.copyPreviousBudgets(
                    period = _uiState.value.period.apiValue,
                    sourceBudgetIds = copyableIds,
                )
            ) {
                is AppResult.Success -> {
                    val created = result.data.createdCount
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (created > 0) {
                                "$created orçamento(s) copiado(s) do mês anterior."
                            } else {
                                "Todos os orçamentos do mês anterior já existem aqui."
                            },
                        )
                    }
                    loadBudgets()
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
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
    hideValues: Boolean = false,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetItem?>(null) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val overview = uiState.overview
    val existingCategoryIds = remember(overview?.items) {
        overview?.items.orEmpty().map { it.categoryId }.toSet()
    }
    val availableCategories = remember(uiState.expenseCategories, existingCategoryIds) {
        uiState.expenseCategories
            .filter { it.id !in existingCategoryIds }
            .sortedBy { (it.parentName ?: it.name).lowercase() }
    }
    val canCopyPrevious = remember(uiState.previousOverview) {
        uiState.previousOverview?.items.orEmpty().any { it.budgetId != null }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
            isRefreshing = uiState.isLoading && overview != null,
            onRefresh = { viewModel.loadBudgets() },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 96.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "budgets_month_bar") {
                    OpenMonetisFullWidthMonthBar(
                        label = uiState.period.fullLabelPtBr(),
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
                    )
                }

                if (overview == null && uiState.isLoading) {
                    item(key = "budgets_loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (overview == null && uiState.errorMessage != null) {
                    item(key = "budgets_error") {
                        OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                    }
                } else if (overview != null) {
                    // Consolidated Overview Summary Card
                    if (overview.items.isNotEmpty()) {
                        item(key = "budgets_summary_card") {
                            BudgetOverviewHeroCard(
                                overview = overview,
                                hideValues = hideValues,
                            )
                        }
                    }

                    if (overview.unbudgetedCommittedAmount > 0.004) {
                        item(key = "budgets_unbudgeted") {
                            val formatted = if (hideValues) "••••" else MoneyFormatter.formatBrl(overview.unbudgetedCommittedAmount)
                            OpenMonetisStatusBanner(
                                message = "Gastos fora de orçamento neste mês: $formatted",
                                tone = BannerTone.INFO,
                            )
                        }
                    }

                    if (overview.items.isEmpty()) {
                        item(key = "budgets_empty") {
                            OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PieChart,
                                        contentDescription = null,
                                        tint = colors.mutedForeground,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = "Sem orçamentos em ${uiState.period.shortLabelPtBr()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.foreground,
                                    )
                                    Text(
                                        text = "Defina limites por categoria para acompanhar seus gastos do mês.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.mutedForeground,
                                    )
                                    if (canCopyPrevious) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OpenMonetisSecondaryButton(
                                            text = "Copiar do mês anterior",
                                            onClick = viewModel::copyFromPreviousMonth,
                                            enabled = !uiState.isSubmitting,
                                            leadingIcon = Icons.Outlined.ContentCopy,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = overview.items.sortedByDescending { it.usagePercentage },
                            key = { it.id },
                        ) { item ->
                            BudgetCategoryCard(
                                item = item,
                                hideValues = hideValues,
                                onClick = { editingBudget = item },
                            )
                        }

                        if (canCopyPrevious) {
                            item(key = "budgets_copy_footer") {
                                OpenMonetisSecondaryButton(
                                    text = "Copiar faltantes do mês anterior",
                                    onClick = viewModel::copyFromPreviousMonth,
                                    enabled = !uiState.isSubmitting,
                                    leadingIcon = Icons.Outlined.ContentCopy,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Orçamentos",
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
            onClick = { showCreateSheet = true },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Novo orçamento", modifier = Modifier.size(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSubmitting) showCreateSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            CreateBudgetSheetContent(
                periodLabel = uiState.period.shortLabelPtBr(),
                categories = availableCategories,
                isSubmitting = uiState.isSubmitting,
                onSave = { categoryId, amount, repeatMonthly ->
                    viewModel.createBudget(categoryId, amount, repeatMonthly) {
                        showCreateSheet = false
                    }
                },
            )
        }
    }

    val currentEdit = editingBudget
    if (currentEdit != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSubmitting) editingBudget = null },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            EditBudgetSheetContent(
                item = currentEdit,
                isSubmitting = uiState.isSubmitting,
                onSave = { amount, scope ->
                    viewModel.updateBudget(currentEdit, amount, scope) {
                        editingBudget = null
                    }
                },
                onRepeat = if (currentEdit.recurrence == null) {
                    {
                        viewModel.repeatBudget(currentEdit) {
                            editingBudget = null
                        }
                    }
                } else {
                    null
                },
                onRemove = {
                    viewModel.removeBudget(currentEdit) {
                        editingBudget = null
                    }
                },
            )
        }
    }
}

@Composable
private fun BudgetOverviewHeroCard(
    overview: BudgetOverview,
    hideValues: Boolean,
) {
    val colors = OpenMonetisTheme.colors
    val usageFraction = (overview.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val fillColor = when {
        overview.exceededAmount > 0.004 || overview.usagePercentage >= 100.0 -> colors.destructive
        overview.usagePercentage >= 80.0 -> colors.warning
        else -> colors.brand
    }

    OpenMonetisSurfaceCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Comprometido no mês",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = overview.committedAmount,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (overview.exceededAmount > 0.004) colors.destructive else colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(fillColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${overview.usagePercentage.toInt()}%",
                        style = MaterialTheme.typography.labelMedium.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                        color = fillColor,
                    )
                }
            }

            OpenMonetisTickProgressBar(
                progress = usageFraction,
                fillColor = fillColor,
                height = 9.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Planejado", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = overview.allocatedAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val exceeded = overview.exceededAmount > 0.004
                    Text(
                        text = if (exceeded) "Excedido" else "Disponível",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = if (exceeded) overview.exceededAmount else overview.availableAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (exceeded) colors.destructive else colors.success,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetCategoryCard(
    item: BudgetItem,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val fillColor = when (item.status) {
        "exceeded" -> colors.destructive
        "warning" -> colors.warning
        else -> colors.brand
    }
    val statusLabel = when (item.status) {
        "exceeded" -> "Estourado"
        "warning" -> "Atenção"
        else -> "No limite"
    }

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.recurrence != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(colors.secondary)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Mensal",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(fillColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "$statusLabel · ${item.usagePercentage.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.asTabularMono().copy(fontWeight = FontWeight.Medium),
                        color = fillColor,
                    )
                }
            }

            OpenMonetisTickProgressBar(
                progress = (item.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f),
                fillColor = fillColor,
                height = 8.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OpenMonetisMoneyText(
                        amount = item.committedAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                    Text(
                        text = if (hideValues) "de ••••" else "de ${MoneyFormatter.formatBrl(item.amount)}",
                        style = MaterialTheme.typography.bodySmall.asTabularMono(),
                        color = colors.mutedForeground,
                    )
                }
                val exceeded = item.exceededAmount > 0.004
                Text(
                    text = if (hideValues) {
                        "••••"
                    } else if (exceeded) {
                        "+${MoneyFormatter.formatBrl(item.exceededAmount)}"
                    } else {
                        "Restam ${MoneyFormatter.formatBrl(item.remainingAmount)}"
                    },
                    style = MaterialTheme.typography.labelSmall.asTabularMono().copy(fontWeight = FontWeight.Medium),
                    color = if (exceeded) colors.destructive else colors.success,
                )
            }
        }
    }
}

@Composable
private fun CreateBudgetSheetContent(
    periodLabel: String,
    categories: List<CategoryItem>,
    isSubmitting: Boolean,
    onSave: (categoryId: String, amount: Double, repeatMonthly: Boolean) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id.orEmpty()) }
    var amountMasked by remember { mutableStateOf("") }
    var repeatMonthly by remember { mutableStateOf(true) }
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
            text = "Novo orçamento ($periodLabel)",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.foreground,
        )

        if (categories.isEmpty()) {
            OpenMonetisStatusBanner(
                message = "Todas as suas categorias de despesa já possuem orçamento neste mês.",
                tone = BannerTone.INFO,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categoria de despesa", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { cat ->
                        val selected = cat.id == selectedCategoryId
                        val label = if (!cat.parentName.isNullOrBlank()) "${cat.parentName} › ${cat.name}" else cat.name
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(if (selected) colors.primary else colors.background)
                                .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                .clickable {
                                    selectedCategoryId = cat.id
                                    localError = null
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) colors.primaryForeground else colors.foreground,
                            )
                        }
                    }
                }
            }
        }

        OpenMonetisCurrencyField(
            value = amountMasked,
            onValueChange = {
                amountMasked = it
                localError = null
            },
            label = "Limite mensal",
        )

        OpenMonetisSurfaceCard(
            containerColor = colors.background,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { repeatMonthly = !repeatMonthly },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Repetir todo mês", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                    Text(
                        "Aplica este limite automaticamente nos meses seguintes",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
                Switch(
                    checked = repeatMonthly,
                    onCheckedChange = { repeatMonthly = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.primaryForeground,
                        checkedTrackColor = colors.primary,
                    ),
                )
            }
        }

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Criar orçamento",
            enabled = categories.isNotEmpty(),
            loading = isSubmitting,
            onClick = {
                val parsed = parseBrlCurrencyMask(amountMasked)
                when {
                    selectedCategoryId.isBlank() -> localError = "Selecione uma categoria."
                    parsed == null || parsed <= 0.0 -> localError = "Informe um limite maior que zero."
                    else -> onSave(selectedCategoryId, parsed, repeatMonthly)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun EditBudgetSheetContent(
    item: BudgetItem,
    isSubmitting: Boolean,
    onSave: (amount: Double, scope: String) -> Unit,
    onRepeat: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var amountMasked by remember(item.id) { mutableStateOf(formatDoubleToBrlMask(item.amount)) }
    var scope by remember(item.id) { mutableStateOf("future") }
    var localError by remember { mutableStateOf<String?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.categoryName,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
            )
            Text(
                text = if (item.recurrence != null) "Orçamento mensal recorrente" else "Orçamento avulso deste mês",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }

        OpenMonetisCurrencyField(
            value = amountMasked,
            onValueChange = {
                amountMasked = it
                localError = null
            },
            label = "Valor do limite",
        )

        if (item.recurrence != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aplicar alteração em", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("single" to "Somente este mês", "future" to "Este e próximos").forEach { (value, label) ->
                        val selected = scope == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                .background(if (selected) colors.primary else colors.background)
                                .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                .clickable { scope = value }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.primaryForeground else colors.foreground,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = "Salvar limite",
            loading = isSubmitting,
            onClick = {
                val parsed = parseBrlCurrencyMask(amountMasked)
                if (parsed == null || parsed <= 0.0) {
                    localError = "Informe um valor maior que zero."
                    return@OpenMonetisPrimaryButton
                }
                onSave(parsed, scope)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (onRepeat != null) {
            OpenMonetisSecondaryButton(
                text = "Tornar recorrente todo mês",
                onClick = onRepeat,
                enabled = !isSubmitting,
                leadingIcon = Icons.Outlined.Repeat,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OpenMonetisSecondaryButton(
            text = if (item.recurrence != null) "Encerrar a partir deste mês" else "Excluir orçamento",
            onClick = { confirmRemove = true },
            enabled = !isSubmitting,
            leadingIcon = Icons.Outlined.DeleteOutline,
            contentColor = colors.destructive,
            borderColor = colors.destructive.copy(alpha = 0.36f),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = colors.card,
            title = { Text(if (item.recurrence != null) "Encerrar orçamento mensal?" else "Excluir orçamento?") },
            text = {
                Text(
                    if (item.recurrence != null) {
                        "O limite de \"${item.categoryName}\" deixará de ser aplicado a partir deste mês."
                    } else {
                        "O orçamento de \"${item.categoryName}\" será removido."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = false
                        onRemove()
                    },
                ) {
                    Text("Confirmar", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Cancelar") }
            },
        )
    }
}
