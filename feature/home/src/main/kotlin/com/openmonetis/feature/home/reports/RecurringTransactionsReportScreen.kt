package com.openmonetis.feature.home.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.ReportsRepository
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.formatPrettyDatePtBr
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.RecurringTransactionReportItem
import com.openmonetis.core.model.RecurringTransactionsReport
import com.openmonetis.core.model.ReportLabels
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecurringReportType(val apiValue: String, val label: String) {
    EXPENSE("expense", "Despesas"),
    INCOME("income", "Receitas"),
}

enum class RecurringStatusFilter(val apiValue: String?, val label: String) {
    ACTIVE("active", "Ativas"),
    PAUSED("paused", "Pausadas"),
    ENDED("ended", "Encerradas"),
    ALL(null, "Todas"),
}

data class RecurringReportUiState(
    val type: RecurringReportType = RecurringReportType.EXPENSE,
    val reports: Map<RecurringReportType, RecurringTransactionsReport> = emptyMap(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val statusFilter: RecurringStatusFilter = RecurringStatusFilter.ACTIVE,
    val query: String = "",
    val selectedSeriesId: String? = null,
) {
    val report: RecurringTransactionsReport? get() = reports[type]

    val selectedItem: RecurringTransactionReportItem?
        get() = selectedSeriesId?.let { id -> report?.items?.firstOrNull { it.seriesId == id } }

    val visibleItems: List<RecurringTransactionReportItem>
        get() {
            val term = query.trim().lowercase()
            return report?.items.orEmpty().filter { item ->
                (statusFilter.apiValue == null || item.status == statusFilter.apiValue) &&
                    (
                        term.isEmpty() ||
                            listOfNotNull(item.name, item.accountName, item.cardName, item.categoryName, item.personName)
                                .any { it.lowercase().contains(term) }
                        )
            }
        }

    val hasFilters: Boolean get() = query.isNotBlank() || statusFilter != RecurringStatusFilter.ACTIVE
}

class RecurringTransactionsReportViewModel(
    private val reportsRepository: ReportsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecurringReportUiState())
    val uiState: StateFlow<RecurringReportUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun selectType(type: RecurringReportType) {
        if (type == _uiState.value.type) return
        _uiState.update { it.copy(type = type, selectedSeriesId = null, errorMessage = null, isOffline = false) }
        load()
    }

    fun load() {
        val type = _uiState.value.type
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_uiState.value.reports[type] == null) {
                reportsRepository.readCachedRecurring(type.apiValue)?.let { cached ->
                    _uiState.update { it.copy(reports = it.reports + (type to cached)) }
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = reportsRepository.refreshRecurring(type.apiValue)
            _uiState.update { state ->
                val reports = result.data?.let { state.reports + (type to it) } ?: state.reports
                state.copy(
                    reports = reports,
                    isLoading = false,
                    isOffline = result.fromCache && result.error != null,
                    errorMessage = result.error?.let(UserMessageMapper::mapAppError),
                )
            }
        }
    }

    fun selectStatus(filter: RecurringStatusFilter) = _uiState.update { it.copy(statusFilter = filter) }
    fun onQueryChanged(query: String) = _uiState.update { it.copy(query = query.take(160)) }
    fun clearFilters() = _uiState.update { it.copy(query = "", statusFilter = RecurringStatusFilter.ALL) }
    fun openItem(seriesId: String) = _uiState.update { it.copy(selectedSeriesId = seriesId) }
    fun dismissItem() = _uiState.update { it.copy(selectedSeriesId = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringTransactionsReportScreen(
    viewModel: RecurringTransactionsReportViewModel,
    hideValues: Boolean,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val report = uiState.report
    val income = uiState.type == RecurringReportType.INCOME

    ReportScaffold(
        title = if (income) "Receitas recorrentes" else "Despesas recorrentes",
        hasData = report != null,
        isLoading = uiState.isLoading,
        isOffline = uiState.isOffline,
        errorMessage = uiState.errorMessage,
        onRefresh = viewModel::load,
        onBack = onBack,
        showBackButton = showBackButton,
        extraBottomPadding = extraBottomPadding,
        listModifier = Modifier.swipeBetweenTabs(
            currentIndex = RecurringReportType.entries.indexOf(uiState.type),
            tabCount = RecurringReportType.entries.size,
        ) { viewModel.selectType(RecurringReportType.entries[it]) },
        // The type switch stays visible while the other tab loads for the first time.
        header = {
            item(key = "recurring_type") {
                ReportSegmentedControl(
                    options = RecurringReportType.entries.map { it to it.label },
                    selected = uiState.type,
                    onSelect = viewModel::selectType,
                )
            }
        },
    ) {
        if (report == null) return@ReportScaffold
        val summary = report.summary

        item(key = "recurring_summary") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportStatRow(
                    first = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.Scale,
                            label = if (income) "Recebimento médio por mês" else "Custo médio por mês",
                            amount = summary.monthlyAverage,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                    second = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.CalendarClock,
                            label = "Previsto em ${formatReportShortPeriod(report.period)}",
                            amount = summary.projectedTotal,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                )
                ReportStatTile(
                    icon = LucideIcons.CalendarDays,
                    label = "Próximos 12 meses",
                    amount = summary.projectionTotal,
                    hideValues = hideValues,
                )
            }
        }

        item(key = "recurring_chart") {
            ReportMonthlyBarsCard(
                title = "Próximos 12 meses",
                subtitle = if (income) {
                    "Quanto as receitas recorrentes ativas somam em cada mês."
                } else {
                    "Quanto as despesas recorrentes ativas somam em cada mês."
                },
                points = report.projections.map { it.period to it.total },
                barColor = if (income) colors.chartIncome else colors.chartExpense,
                hideValues = hideValues,
                emptyMessage = if (income) {
                    "Nenhuma receita recorrente ativa nos próximos 12 meses."
                } else {
                    "Nenhuma despesa recorrente ativa nos próximos 12 meses."
                },
            )
        }

        item(key = "recurring_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFilterChips(
                    options = RecurringStatusFilter.entries.map { filter ->
                        val count = when (filter) {
                            RecurringStatusFilter.ACTIVE -> summary.activeCount
                            RecurringStatusFilter.PAUSED -> summary.pausedCount
                            RecurringStatusFilter.ENDED -> summary.endedCount
                            RecurringStatusFilter.ALL -> report.items.size
                        }
                        filter to "${filter.label} ($count)"
                    },
                    selected = uiState.statusFilter,
                    onSelect = viewModel::selectStatus,
                )
                OpenMonetisTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    label = "",
                    placeholder = "Buscar por nome, conta ou categoria",
                    leadingIcon = {
                        Icon(LucideIcons.Search, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                    },
                )
            }
        }

        val visibleItems = uiState.visibleItems
        if (visibleItems.isEmpty()) {
            item(key = "recurring_empty") {
                val hasAny = report.items.isNotEmpty()
                ReportEmptyList(
                    title = when {
                        hasAny -> "Nenhuma recorrência corresponde aos filtros"
                        income -> "Nenhuma receita recorrente cadastrada"
                        else -> "Nenhuma despesa recorrente cadastrada"
                    },
                    message = if (hasAny) {
                        "Ajuste a situação ou a busca."
                    } else {
                        "Cadastre um lançamento recorrente para acompanhar as próximas ocorrências."
                    },
                    actionLabel = if (hasAny) "Ver todas" else null,
                    onAction = if (hasAny) viewModel::clearFilters else null,
                )
            }
        } else {
            items(items = visibleItems, key = { it.seriesId }) { item ->
                RecurringItemCard(
                    item = item,
                    hideValues = hideValues,
                    onClick = { viewModel.openItem(item.seriesId) },
                )
            }
        }
    }

    val selected = uiState.selectedItem
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissItem,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            RecurringItemDetail(item = selected, hideValues = hideValues)
        }
    }
}

private fun RecurringTransactionReportItem.destinationLabel(): String {
    val destination = cardName ?: accountName ?: ReportLabels.paymentMethod(paymentMethod)
    return if (categoryName != null) "$destination · $categoryName" else destination
}

@Composable
private fun RecurringItemCard(
    item: RecurringTransactionReportItem,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val active = item.status == "active"
    val shared = item.splitPeople.isNotEmpty()

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OpenMonetisEstablishmentLogo(
                    name = item.name,
                    categoryIcon = item.categoryIcon,
                    size = 40.dp,
                    modifier = if (active) Modifier else Modifier.alpha(0.7f),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.destinationLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!active) ReportBadge(ReportLabels.recurringStatus(item.status), colors.mutedForeground)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFact(label = if (shared) "Sua parte" else "Valor", modifier = Modifier.weight(1f)) {
                    OpenMonetisMoneyText(
                        amount = item.amount,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                    )
                    Text(
                        text = ReportLabels.frequencySuffix(item.frequency),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
                ReportFact(label = "Próxima", modifier = Modifier.weight(1f)) {
                    val next = item.nextOccurrenceDate
                    Text(
                        text = when {
                            active && next != null -> formatReportCompactDate(next)
                            active -> "Sem previsão"
                            else -> "Nenhuma"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active && next != null) colors.foreground else colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ReportFact(label = "Termina em", modifier = Modifier.weight(1f)) {
                    val end = item.recurrenceEndDate
                    Text(
                        text = when {
                            end != null -> formatReportCompactDate(end)
                            item.status == "ended" -> "Encerrada"
                            else -> "Sem prazo"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (end != null) colors.foreground else colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecurringItemDetail(
    item: RecurringTransactionReportItem,
    hideValues: Boolean,
) {
    val colors = OpenMonetisTheme.colors
    val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OpenMonetisEstablishmentLogo(name = item.name, categoryIcon = item.categoryIcon, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                )
                Text(item.destinationLabel(), style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
            }
            ReportBadge(
                text = ReportLabels.recurringStatus(item.status),
                color = when (item.status) {
                    "active" -> colors.success
                    "paused" -> colors.warning
                    else -> colors.mutedForeground
                },
            )
        }

        val shared = item.splitPeople.isNotEmpty()
        ReportDetailRow(if (shared) "Sua parte" else "Valor") {
            OpenMonetisMoneyText(item.amount, valueStyle, colors.foreground, hideValues = hideValues)
        }
        if (shared) {
            ReportDetailRow("Valor total") {
                OpenMonetisMoneyText(item.totalAmount, valueStyle, colors.foreground, hideValues = hideValues)
            }
        }
        ReportDetailRow("Frequência") { ReportDetailText(ReportLabels.frequency(item.frequency)) }
        ReportDetailRow("Meio de pagamento") { ReportDetailText(ReportLabels.paymentMethod(item.paymentMethod)) }
        (item.cardName ?: item.accountName)?.let { destination ->
            ReportDetailRow(if (item.cardName != null) "Cartão" else "Conta") { ReportDetailText(destination) }
        }
        item.categoryName?.let { ReportDetailRow("Categoria") { ReportDetailText(it) } }
        if (item.purchaseDate.isNotBlank()) {
            ReportDetailRow("Começou em") { ReportDetailText(formatPrettyDatePtBr(item.purchaseDate)) }
        }
        ReportDetailRow("Próxima ocorrência") {
            ReportDetailText(
                text = item.nextOccurrenceDate?.takeIf { item.status == "active" }?.let(::formatPrettyDatePtBr) ?: "Nenhuma",
                color = if (item.status == "active" && item.nextOccurrenceDate != null) colors.foreground else colors.mutedForeground,
            )
        }
        ReportDetailRow("Termina em") {
            ReportDetailText(
                text = item.recurrenceEndDate?.let(::formatPrettyDatePtBr) ?: if (item.status == "ended") "Encerrada" else "Sem prazo",
                color = if (item.recurrenceEndDate != null) colors.foreground else colors.mutedForeground,
            )
        }
        if (item.personName.isNotBlank()) {
            ReportDetailRow("Pessoa") { ReportDetailText(item.personName) }
        }

        if (shared) {
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = "Divisão",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
            )
            item.splitPeople.forEach { person ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OpenMonetisPersonAvatar(name = person.name, avatarUrl = person.avatarUrl, size = 28.dp)
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.foreground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OpenMonetisMoneyText(person.amount, valueStyle, colors.foreground, hideValues = hideValues)
                }
            }
        }

        Text(
            text = "Para pausar, editar ou encerrar esta recorrência, use o OpenMonetis na web.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
