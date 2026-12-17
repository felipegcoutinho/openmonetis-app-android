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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.formatPrettyDatePtBr
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.InstallmentEntry
import com.openmonetis.core.model.InstallmentGroup
import com.openmonetis.core.model.InstallmentsReport
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.ReportLabels
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InstallmentsReportUiState(
    val report: InstallmentsReport? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val query: String = "",
    /** Card filter applied to the list only; null keeps every payment method. */
    val cardId: String? = null,
    /** Hides completed purchases from the list without changing the summary or the chart. */
    val hideCompleted: Boolean = false,
    val selectedSeriesId: String? = null,
) {
    val selectedGroup: InstallmentGroup?
        get() = selectedSeriesId?.let { id -> report?.groups?.firstOrNull { it.seriesId == id } }

    val cardOptions: List<Pair<String, String>>
        get() = report?.groups.orEmpty()
            .mapNotNull { group -> group.cardId?.let { it to (group.cardName ?: "Cartão") } }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

    val visibleGroups: List<InstallmentGroup>
        get() {
            val term = query.trim().lowercase()
            return report?.groups.orEmpty().filter { group ->
                (cardId == null || group.cardId == cardId) &&
                    (!hideCompleted || !group.isCompleted) &&
                    (
                        term.isEmpty() ||
                            listOfNotNull(group.name, group.cardName, group.accountName, group.categoryName)
                                .any { it.lowercase().contains(term) }
                        )
            }
        }

    val hasFilters: Boolean get() = query.isNotBlank() || cardId != null || hideCompleted
}

class InstallmentsReportViewModel(
    private val reportsRepository: ReportsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InstallmentsReportUiState())
    val uiState: StateFlow<InstallmentsReportUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            if (_uiState.value.report == null) {
                reportsRepository.readCachedInstallments()?.let { cached ->
                    _uiState.update { it.copy(report = cached) }
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = reportsRepository.refreshInstallments()
            _uiState.update { state ->
                state.copy(
                    report = result.data ?: state.report,
                    isLoading = false,
                    isOffline = result.fromCache && result.error != null,
                    errorMessage = result.error?.let(UserMessageMapper::mapAppError),
                )
            }
        }
    }

    fun onQueryChanged(query: String) = _uiState.update { it.copy(query = query.take(160)) }
    fun selectCard(cardId: String?) = _uiState.update { it.copy(cardId = cardId) }
    fun setHideCompleted(hide: Boolean) = _uiState.update { it.copy(hideCompleted = hide) }
    fun clearFilters() = _uiState.update { it.copy(query = "", cardId = null, hideCompleted = false) }
    fun openGroup(seriesId: String) = _uiState.update { it.copy(selectedSeriesId = seriesId) }
    fun dismissGroup() = _uiState.update { it.copy(selectedSeriesId = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsReportScreen(
    viewModel: InstallmentsReportViewModel,
    hideValues: Boolean,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val report = uiState.report

    ReportScaffold(
        title = "Despesas parceladas",
        hasData = report != null,
        isLoading = uiState.isLoading,
        isOffline = uiState.isOffline,
        errorMessage = uiState.errorMessage,
        onRefresh = viewModel::load,
        onBack = onBack,
        showBackButton = showBackButton,
        extraBottomPadding = extraBottomPadding,
    ) {
        if (report == null) return@ReportScaffold
        val summary = report.summary

        item(key = "installments_summary") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportStatRow(
                    first = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.Wallet,
                            label = "Saldo a pagar",
                            amount = summary.totalPendingAmount,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                    second = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.CalendarClock,
                            label = "A pagar em ${formatReportShortPeriod(report.referencePeriod)}",
                            amount = summary.dueInPeriodAmount,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                )
                ReportStatRow(
                    first = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.Receipt,
                            label = "Compras em andamento",
                            text = summary.openSeriesCount.toString(),
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                    second = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.CalendarDays,
                            label = "Última parcela",
                            text = summary.lastInstallmentPeriod?.let(::formatReportShortPeriod) ?: "Nenhuma",
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                )
            }
        }

        val missing = summary.missingInstallmentCount
        if (summary.overdueAmount > 0.004 || missing > 0) {
            item(key = "installments_notices") {
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (summary.overdueAmount > 0.004) {
                            ReportNotice(
                                if (hideValues) {
                                    "Parte do saldo é de parcelas de meses anteriores que ainda não foram pagas."
                                } else {
                                    "${MoneyFormatter.formatBrl(summary.overdueAmount)} do saldo são parcelas de meses anteriores que ainda não foram pagas."
                                },
                            )
                        }
                        if (missing > 0) {
                            ReportNotice(
                                if (missing == 1) {
                                    "Falta 1 parcela no cronograma de uma compra, então o saldo pode estar menor. Revise a compra marcada na lista."
                                } else {
                                    "Faltam $missing parcelas no cronograma de algumas compras, então o saldo pode estar menor. Revise as compras marcadas na lista."
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "installments_chart") {
            ReportMonthlyBarsCard(
                title = "Próximos meses",
                subtitle = "Quanto as parcelas somam em cada mês, a partir de agora.",
                points = report.upcomingMonths.map { it.period to it.totalAmount },
                barColor = colors.brand,
                hideValues = hideValues,
                emptyMessage = "Nenhuma parcela prevista para os próximos meses.",
                valueCaption = { index ->
                    report.upcomingMonths.getOrNull(index)?.activePurchaseCount?.let { count ->
                        if (count == 1) "1 compra" else "$count compras"
                    }
                },
            )
        }

        item(key = "installments_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OpenMonetisTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    label = "",
                    placeholder = "Buscar compra ou cartão",
                    leadingIcon = {
                        Icon(LucideIcons.Search, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                    },
                )
                val cardOptions = uiState.cardOptions
                if (cardOptions.isNotEmpty()) {
                    ReportFilterChips(
                        options = listOf<Pair<String?, String>>(null to "Todos os cartões") + cardOptions,
                        selected = uiState.cardId,
                        onSelect = viewModel::selectCard,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setHideCompleted(!uiState.hideCompleted) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val count = uiState.visibleGroups.size
                    Text(
                        text = if (count == 1) "1 compra" else "$count compras",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.mutedForeground,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ocultar quitadas", style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                        Switch(
                            checked = uiState.hideCompleted,
                            onCheckedChange = viewModel::setHideCompleted,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = colors.primary,
                                checkedThumbColor = colors.primaryForeground,
                            ),
                        )
                    }
                }
            }
        }

        val visibleGroups = uiState.visibleGroups
        if (visibleGroups.isEmpty()) {
            item(key = "installments_empty") {
                val hasAny = report.groups.isNotEmpty()
                ReportEmptyList(
                    title = if (hasAny) "Nenhuma compra corresponde aos filtros" else "Nenhuma compra parcelada",
                    message = if (hasAny) {
                        "Ajuste os filtros para ver outras compras."
                    } else {
                        "Cadastre uma despesa parcelada para acompanhar o cronograma aqui."
                    },
                    actionLabel = if (hasAny && uiState.hasFilters) "Limpar filtros" else null,
                    onAction = if (hasAny && uiState.hasFilters) viewModel::clearFilters else null,
                )
            }
        } else {
            items(items = visibleGroups, key = { it.seriesId }) { group ->
                InstallmentGroupCard(
                    group = group,
                    referencePeriod = report.referencePeriod,
                    hideValues = hideValues,
                    onClick = { viewModel.openGroup(group.seriesId) },
                )
            }
        }
    }

    val selected = uiState.selectedGroup
    if (selected != null && report != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissGroup,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            InstallmentGroupDetail(
                group = selected,
                referencePeriod = report.referencePeriod,
                hideValues = hideValues,
            )
        }
    }
}

private fun InstallmentGroup.destinationLabel(): String =
    cardName ?: accountName ?: ReportLabels.paymentMethod(paymentMethod)

private fun InstallmentGroup.nextPendingInstallment(): InstallmentEntry? =
    installments.filterNot { it.isPaid }.minByOrNull { it.installmentNumber }

@Composable
private fun InstallmentGroupCard(
    group: InstallmentGroup,
    referencePeriod: String,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val next = remember(group) { group.nextPendingInstallment() }
    val overdue = group.overdueInstallmentCount > 0

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OpenMonetisEstablishmentLogo(name = group.name, categoryIcon = group.categoryIcon, size = 40.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = group.destinationLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (group.isCompleted) ReportBadge("Quitada", colors.success)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OpenMonetisTickProgressBar(
                    progress = (group.progressPercentage / 100.0).toFloat(),
                    fillColor = if (group.isCompleted) colors.success else colors.brand,
                    height = 7.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${group.paidInstallmentCount}/${group.trackedInstallmentCount} pagas",
                    style = MaterialTheme.typography.labelSmall.asTabularMono(),
                    color = colors.mutedForeground,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFact(label = "A pagar", modifier = Modifier.weight(1f)) {
                    if (group.isCompleted) {
                        Text("Quitada", style = MaterialTheme.typography.bodyMedium, color = colors.success)
                    } else {
                        OpenMonetisMoneyText(
                            amount = group.pendingAmount,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                        )
                        Text(
                            text = if (group.pendingInstallmentCount == 1) "1 restante" else "${group.pendingInstallmentCount} restantes",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
                ReportFact(label = if (overdue) "Em atraso desde" else "Próxima", modifier = Modifier.weight(1f)) {
                    if (next != null) {
                        Text(
                            text = next.dueDate?.let(::formatReportCompactDate) ?: formatReportShortPeriod(next.period),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (overdue || next.period < referencePeriod) colors.destructive else colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OpenMonetisMoneyText(
                            amount = next.amount,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                            hideValues = hideValues,
                        )
                    } else {
                        Text("Nenhuma", style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground)
                    }
                }
                ReportFact(label = if (group.isCompleted) "Terminou em" else "Termina em", modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.endPeriod?.let(::formatReportShortPeriod) ?: "Sem previsão",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (group.endPeriod != null) colors.foreground else colors.mutedForeground,
                    )
                    if (group.originalEndPeriod != null) {
                        Text("Por antecipação", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    }
                }
            }

            if (group.missingInstallmentCount > 0) {
                ReportNotice(
                    text = "Cronograma incompleto: " + if (group.missingInstallmentCount == 1) {
                        "1 parcela ausente."
                    } else {
                        "${group.missingInstallmentCount} parcelas ausentes."
                    },
                    color = colors.destructive,
                )
            }
        }
    }
}

@Composable
private fun InstallmentGroupDetail(
    group: InstallmentGroup,
    referencePeriod: String,
    hideValues: Boolean,
) {
    val colors = OpenMonetisTheme.colors
    val installments = remember(group) { group.installments.sortedBy { it.installmentNumber } }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OpenMonetisEstablishmentLogo(name = group.name, categoryIcon = group.categoryIcon, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                    Text(group.destinationLabel(), style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                }
                ReportBadge(
                    text = when (group.status) {
                        "completed" -> "Quitada"
                        "incomplete" -> "Cronograma incompleto"
                        else -> "Em andamento"
                    },
                    color = when (group.status) {
                        "completed" -> colors.success
                        "incomplete" -> colors.destructive
                        else -> colors.info
                    },
                )
            }
        }

        item(key = "facts") {
            Column {
                ReportDetailRow("Valor da compra") {
                    OpenMonetisMoneyText(group.originalAmount, MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), colors.foreground, hideValues = hideValues)
                }
                ReportDetailRow("Pago") {
                    OpenMonetisMoneyText(group.paidAmount, MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), colors.success, hideValues = hideValues)
                }
                ReportDetailRow("A pagar") {
                    OpenMonetisMoneyText(group.pendingAmount, MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), colors.foreground, hideValues = hideValues)
                }
                ReportDetailRow("Parcelas") {
                    ReportDetailText("${group.paidInstallmentCount} de ${group.totalInstallments} pagas")
                }
                if (group.untrackedInstallmentCount > 0) {
                    ReportDetailRow("Acompanhada desde") {
                        ReportDetailText("Parcela ${group.trackedFromInstallment}")
                    }
                }
                group.categoryName?.let { ReportDetailRow("Categoria") { ReportDetailText(it) } }
                if (group.personName.isNotBlank()) {
                    ReportDetailRow("Pessoa") { ReportDetailText(group.personName) }
                }
                ReportDetailRow("Meio de pagamento") { ReportDetailText(ReportLabels.paymentMethod(group.paymentMethod)) }
                group.endPeriod?.let { end ->
                    ReportDetailRow("Termina em") { ReportDetailText(formatReportPeriod(end)) }
                }
                group.originalEndPeriod?.let { original ->
                    ReportDetailRow("Término original") { ReportDetailText(formatReportPeriod(original), colors.mutedForeground) }
                }
                group.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        item(key = "schedule_title") {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = colors.border)
                Text(
                    text = "Cronograma",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (installments.isEmpty()) {
            item(key = "schedule_empty") {
                Text(
                    text = "Nenhuma parcela acompanhada nesta compra.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )
            }
        } else {
            items(items = installments, key = { it.id }) { installment ->
                InstallmentScheduleRow(
                    installment = installment,
                    totalInstallments = group.totalInstallments,
                    referencePeriod = referencePeriod,
                    hideValues = hideValues,
                )
            }
        }
    }
}

@Composable
private fun InstallmentScheduleRow(
    installment: InstallmentEntry,
    totalInstallments: Int,
    referencePeriod: String,
    hideValues: Boolean,
) {
    val colors = OpenMonetisTheme.colors
    val overdue = !installment.isPaid && installment.period < referencePeriod
    val (statusLabel, statusColor) = when {
        installment.isPaid -> "Paga" to colors.success
        overdue -> "Em atraso" to colors.destructive
        else -> "Pendente" to colors.warning
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "${installment.installmentNumber}/$totalInstallments",
            style = MaterialTheme.typography.labelMedium.asTabularMono(),
            color = colors.mutedForeground,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatReportPeriod(installment.period),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
            )
            val detail = buildList {
                installment.dueDate?.let { add("Vence em ${formatPrettyDatePtBr(it)}") }
                installment.originalPeriod?.let { add("Antecipada de ${formatReportShortPeriod(it)}") }
            }.joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OpenMonetisMoneyText(
                amount = installment.amount,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                hideValues = hideValues,
            )
            ReportBadge(statusLabel, statusColor)
        }
    }
}
