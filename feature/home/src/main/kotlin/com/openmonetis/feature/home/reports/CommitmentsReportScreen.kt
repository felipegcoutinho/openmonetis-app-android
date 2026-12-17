package com.openmonetis.feature.home.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.ReportsRepository
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.theme.OpenMonetisColors
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.CommitmentMonth
import com.openmonetis.core.model.CommitmentsReport
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.ReportLabels
import com.openmonetis.core.model.YearMonthPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

/** Horizons offered on the phone; the API accepts up to 24 months (`maxCommitmentMonths`). */
enum class CommitmentsHorizon(val months: Int, val label: String) {
    THREE(3, "3 meses"),
    SIX(6, "6 meses"),
    TWELVE(12, "12 meses"),
    TWENTY_FOUR(24, "24 meses"),
}

data class CommitmentsReportUiState(
    val startPeriod: YearMonthPeriod = YearMonthPeriod.current(),
    val horizon: CommitmentsHorizon = CommitmentsHorizon.SIX,
    val report: CommitmentsReport? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
) {
    val endPeriod: YearMonthPeriod
        get() {
            val end = YearMonth.of(startPeriod.year, startPeriod.month).plusMonths((horizon.months - 1).toLong())
            return YearMonthPeriod(end.year, end.monthValue)
        }
}

class CommitmentsReportViewModel(
    private val reportsRepository: ReportsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommitmentsReportUiState())
    val uiState: StateFlow<CommitmentsReportUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun selectHorizon(horizon: CommitmentsHorizon) {
        if (horizon == _uiState.value.horizon) return
        _uiState.update { it.copy(horizon = horizon, report = null, errorMessage = null, isOffline = false) }
        load()
    }

    fun load() {
        val state = _uiState.value
        val start = state.startPeriod.apiValue
        val end = state.endPeriod.apiValue
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_uiState.value.report == null) {
                reportsRepository.readCachedCommitments(start, end)?.let { cached ->
                    _uiState.update { it.copy(report = cached) }
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = reportsRepository.refreshCommitments(start, end)
            _uiState.update { current ->
                current.copy(
                    report = result.data ?: current.report,
                    isLoading = false,
                    isOffline = result.fromCache && result.error != null,
                    errorMessage = result.error?.let(UserMessageMapper::mapAppError),
                )
            }
        }
    }
}

private fun OpenMonetisColors.forCommitmentStatus(status: String): Color = when (status) {
    "healthy" -> success
    "attention" -> warning
    else -> destructive
}

@Composable
fun CommitmentsReportScreen(
    viewModel: CommitmentsReportViewModel,
    hideValues: Boolean,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val report = uiState.report

    ReportScaffold(
        title = "Compromissos futuros",
        hasData = report != null,
        isLoading = uiState.isLoading,
        isOffline = uiState.isOffline,
        errorMessage = uiState.errorMessage,
        onRefresh = viewModel::load,
        onBack = onBack,
        showBackButton = showBackButton,
        extraBottomPadding = extraBottomPadding,
        header = {
            item(key = "commitments_horizon") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportFilterChips(
                        options = CommitmentsHorizon.entries.map { it to it.label },
                        selected = uiState.horizon,
                        onSelect = viewModel::selectHorizon,
                    )
                    Text(
                        text = "${formatReportShortPeriod(uiState.startPeriod.apiValue)} a ${formatReportShortPeriod(uiState.endPeriod.apiValue)}. " +
                            "Considera parcelas, recorrências e despesas avulsas lançadas, descontando estornos. " +
                            "Receita prevista: recorrentes e lançadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        },
    ) {
        if (report == null) return@ReportScaffold
        val current = report.months.firstOrNull()

        if (current == null) {
            item(key = "commitments_empty") {
                ReportEmptyList(
                    title = "Nenhum compromisso no período",
                    message = "Lance parcelas, recorrências ou contas futuras para acompanhar quanto da renda já está comprometido.",
                )
            }
            return@ReportScaffold
        }

        item(key = "commitments_current") {
            CurrentCommitmentCard(month = current, hideValues = hideValues)
        }

        item(key = "commitments_chart") {
            ReportMonthlyBarsCard(
                title = "Comprometido por mês",
                subtitle = "Parcelas, recorrências e contas já lançadas em cada mês.",
                points = report.months.map { it.period to it.committedAmount },
                barColor = colors.brand,
                hideValues = hideValues,
                emptyMessage = "Nenhum compromisso lançado no período.",
                valueCaption = { index ->
                    report.months.getOrNull(index)?.let { month ->
                        "${ReportLabels.percentage(month.commitmentPercentage)} da receita · ${ReportLabels.commitmentStatus(month.status)}"
                    }
                },
            )
        }

        item(key = "commitments_relief") {
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportCardTitle(icon = LucideIcons.TrendingDown, title = "Próximo alívio")
                    val relief = report.relief
                    Text(
                        text = if (relief != null) {
                            val amount = if (hideValues) "um valor" else MoneyFormatter.formatBrl(relief.releasedAmount)
                            "Em ${formatReportPeriod(relief.period).lowercase()} os compromissos caem $amount " +
                                "(${ReportLabels.percentage(relief.percentage)}) em relação a ${formatReportPeriod(relief.previousPeriod).lowercase()}."
                        } else {
                            "Nenhuma queda relevante de compromissos no período analisado."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                }
            }
        }

        item(key = "commitments_ending") {
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportCardTitle(icon = LucideIcons.CalendarCheck, title = "Parcelamentos que terminam")
                    if (report.endingSeries.isEmpty()) {
                        Text(
                            text = "Nenhum parcelamento termina no período analisado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                        )
                    } else {
                        Text(
                            text = "Valor mensal que cada um libera ao chegar à última parcela.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                        report.endingSeries.forEach { series ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OpenMonetisEstablishmentLogo(name = series.name, categoryIcon = null, size = 28.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = series.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Termina em ${formatReportPeriod(series.endPeriod).lowercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.mutedForeground,
                                    )
                                }
                                OpenMonetisMoneyText(
                                    amount = series.monthlyAmount,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.foreground,
                                    hideValues = hideValues,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "commitments_months_title") {
            Text(
                text = "Mês a mês",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }

        items(items = report.months, key = { "month_${it.period}" }) { month ->
            CommitmentMonthCard(month = month, hideValues = hideValues)
        }
    }
}

@Composable
private fun ReportCardTitle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
) {
    val colors = OpenMonetisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.foreground,
            modifier = Modifier.size(16.dp),
        )
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.foreground)
    }
}

@Composable
private fun CurrentCommitmentCard(month: CommitmentMonth, hideValues: Boolean) {
    val colors = OpenMonetisTheme.colors
    val statusColor = colors.forCommitmentStatus(month.status)
    OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Comprometido em ${formatReportPeriod(month.period).lowercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = month.committedAmount,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                        color = colors.foreground,
                        hideValues = hideValues,
                    )
                }
                ReportBadge(ReportLabels.commitmentStatus(month.status), statusColor)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Comprometimento da receita", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    Text(
                        text = ReportLabels.percentage(month.commitmentPercentage),
                        style = MaterialTheme.typography.labelMedium.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                    )
                }
                OpenMonetisTickProgressBar(
                    progress = ((month.commitmentPercentage ?: 100.0) / 100.0).toFloat(),
                    fillColor = statusColor,
                    height = 8.dp,
                )
                if (month.commitmentPercentage == null) {
                    Text(
                        text = "Sem receita prevista neste mês.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
            }

            HorizontalDivider(color = colors.border)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFact(label = "Receita prevista", modifier = Modifier.weight(1f)) {
                    OpenMonetisMoneyText(
                        amount = month.incomeAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                    )
                }
                ReportFact(label = "Folga estimada", modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    OpenMonetisMoneyText(
                        amount = month.freeAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (month.freeAmount < 0) colors.destructive else colors.success,
                        hideValues = hideValues,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommitmentMonthCard(month: CommitmentMonth, hideValues: Boolean) {
    val colors = OpenMonetisTheme.colors
    val statusColor = colors.forCommitmentStatus(month.status)
    var expanded by rememberSaveable(month.period) { mutableStateOf(false) }
    val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable { expanded = !expanded },
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatReportPeriod(month.period),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = ReportLabels.percentage(month.commitmentPercentage),
                    style = MaterialTheme.typography.labelMedium.asTabularMono(),
                    color = colors.mutedForeground,
                )
                ReportBadge(ReportLabels.commitmentStatus(month.status), statusColor)
                Icon(
                    imageVector = LucideIcons.ChevronRight,
                    contentDescription = if (expanded) "Recolher detalhes" else "Ver detalhes",
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(16.dp).rotate(if (expanded) 90f else 0f),
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportFact(label = "Comprometido", modifier = Modifier.weight(1f)) {
                    OpenMonetisMoneyText(month.committedAmount, valueStyle.copy(fontWeight = FontWeight.SemiBold), colors.foreground, hideValues = hideValues)
                }
                ReportFact(label = "Receita", modifier = Modifier.weight(1f)) {
                    OpenMonetisMoneyText(month.incomeAmount, valueStyle, colors.foreground, hideValues = hideValues)
                }
                ReportFact(label = "Folga", modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    OpenMonetisMoneyText(
                        amount = month.freeAmount,
                        style = valueStyle,
                        color = if (month.freeAmount < 0) colors.destructive else colors.foreground,
                        hideValues = hideValues,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(bottom = 4.dp))
                    ReportDetailRow("Parcelas") {
                        OpenMonetisMoneyText(month.installmentsAmount, valueStyle, colors.foreground, hideValues = hideValues)
                    }
                    ReportDetailRow("Recorrentes") {
                        OpenMonetisMoneyText(month.recurringAmount, valueStyle, colors.foreground, hideValues = hideValues)
                    }
                    ReportDetailRow("Contas avulsas") {
                        OpenMonetisMoneyText(month.billsAmount, valueStyle, colors.foreground, hideValues = hideValues)
                    }
                    if (month.creditsAmount > 0.004) {
                        ReportDetailRow("Estornos e descontos") {
                            OpenMonetisMoneyText(-month.creditsAmount, valueStyle, colors.success, hideValues = hideValues)
                        }
                    }
                }
            }
        }
    }
}
