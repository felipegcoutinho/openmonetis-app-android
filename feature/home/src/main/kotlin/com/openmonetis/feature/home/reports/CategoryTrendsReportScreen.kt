package com.openmonetis.feature.home.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.openmonetis.core.designsystem.components.OpenMonetisCategoryIcons
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.theme.OpenMonetisColors
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.CategoryTrendEntry
import com.openmonetis.core.model.CategoryTrendSort
import com.openmonetis.core.model.CategoryTrendSubcategory
import com.openmonetis.core.model.CategoryTrendTone
import com.openmonetis.core.model.CategoryTrendValue
import com.openmonetis.core.model.CategoryTrends
import com.openmonetis.core.model.CategoryTrends.at
import com.openmonetis.core.model.CategoryTrends.hasMovement
import com.openmonetis.core.model.CategoryTrendsReport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.openmonetis.core.model.YearMonthPeriod

enum class CategoryTrendType(val apiValue: String, val label: String) {
    EXPENSE("expense", "Despesas"),
    INCOME("income", "Receitas"),
}

/**
 * One line of the report as the screen shows it: a category, one of its subcategories or what was
 * posted straight to the parent ("Sem subcategoria").
 */
data class TrendLine(
    val key: String,
    /** Category the "Ver lançamentos" shortcut opens: the parent for a subcategory. */
    val openCategoryId: String,
    val name: String,
    val fullLabel: String,
    val icon: String?,
    val type: String,
    val totalAmount: Double,
    val averageAmount: Double,
    val values: List<CategoryTrendValue>,
    val isChild: Boolean,
)

private const val DIRECT_SUFFIX = "#direct"

private fun CategoryTrendEntry.toLine() = TrendLine(
    key = categoryId,
    openCategoryId = categoryId,
    name = name,
    fullLabel = parentName?.let { "$it › $name" } ?: name,
    icon = icon,
    type = type,
    totalAmount = totalAmount,
    averageAmount = averageAmount,
    values = values,
    isChild = false,
)

private fun CategoryTrendSubcategory.toLine(parent: CategoryTrendEntry) = TrendLine(
    key = categoryId,
    openCategoryId = parent.categoryId,
    name = name,
    fullLabel = "${parent.name} › $name",
    icon = icon ?: parent.icon,
    type = type,
    totalAmount = totalAmount,
    averageAmount = averageAmount,
    values = values,
    isChild = true,
)

private fun CategoryTrendSubcategory.toDirectLine(parent: CategoryTrendEntry) = TrendLine(
    key = parent.categoryId + DIRECT_SUFFIX,
    openCategoryId = parent.categoryId,
    name = "Sem subcategoria",
    fullLabel = "${parent.name} (sem subcategoria)",
    icon = parent.icon,
    type = type,
    totalAmount = totalAmount,
    averageAmount = averageAmount,
    values = values,
    isChild = true,
)

private fun findLine(report: CategoryTrendsReport?, key: String): TrendLine? {
    report ?: return null
    for (entry in report.categories) {
        if (entry.categoryId == key) return entry.toLine()
        val direct = entry.directCategory
        if (direct != null && key == entry.categoryId + DIRECT_SUFFIX) return direct.toDirectLine(entry)
        entry.subcategories.firstOrNull { it.categoryId == key }?.let { return it.toLine(entry) }
    }
    return null
}

data class CategoryTrendsUiState(
    val startPeriod: String,
    val endPeriod: String,
    val report: CategoryTrendsReport? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val type: CategoryTrendType = CategoryTrendType.EXPENSE,
    /** Month the list shows; null follows the latest month of the report. */
    val focusPeriod: String? = null,
    val sort: CategoryTrendSort = CategoryTrendSort.MONTH,
    val expandedIds: Set<String> = emptySet(),
    val selectedLineKey: String? = null,
) {
    val periods: List<String> get() = report?.periods.orEmpty().map { it.period }
    val activePeriod: String? get() = focusPeriod?.takeIf { it in periods } ?: periods.lastOrNull()
    val selectedLine: TrendLine? get() = selectedLineKey?.let { findLine(report, it) }
}

class CategoryTrendsReportViewModel(
    private val reportsRepository: ReportsRepository,
) : ViewModel() {

    private val range = CategoryTrends.defaultRange(YearMonthPeriod.current())

    private val _uiState = MutableStateFlow(CategoryTrendsUiState(startPeriod = range.first, endPeriod = range.second))
    val uiState: StateFlow<CategoryTrendsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_uiState.value.report == null) {
                reportsRepository.readCachedCategoryTrends(range.first, range.second)?.let { cached ->
                    _uiState.update { it.copy(report = cached) }
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = reportsRepository.refreshCategoryTrends(range.first, range.second)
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

    fun selectType(type: CategoryTrendType) {
        if (type != _uiState.value.type) _uiState.update { it.copy(type = type) }
    }

    fun focusPeriod(period: String) = _uiState.update { it.copy(focusPeriod = period) }
    fun selectSort(sort: CategoryTrendSort) = _uiState.update { it.copy(sort = sort) }
    fun toggleExpanded(categoryId: String) = _uiState.update {
        it.copy(expandedIds = if (categoryId in it.expandedIds) it.expandedIds - categoryId else it.expandedIds + categoryId)
    }
    fun openLine(key: String) = _uiState.update { it.copy(selectedLineKey = key) }
    fun dismissLine() = _uiState.update { it.copy(selectedLineKey = null) }
}

private fun OpenMonetisColors.forTone(tone: CategoryTrendTone): Color = when (tone) {
    CategoryTrendTone.FAVORABLE -> success
    CategoryTrendTone.UNFAVORABLE -> destructive
    CategoryTrendTone.NEUTRAL -> mutedForeground
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryTrendsReportScreen(
    viewModel: CategoryTrendsReportViewModel,
    hideValues: Boolean,
    onBack: () -> Unit,
    onOpenCategory: (categoryId: String, type: String) -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val report = uiState.report
    val type = uiState.type
    val income = type == CategoryTrendType.INCOME
    val activePeriod = uiState.activePeriod
    val periods = uiState.periods
    val focusIndex = periods.indexOf(activePeriod).coerceAtLeast(0)
    // The first month of the window has no month before it inside the report, so it shows no change.
    val showChange = focusIndex > 0

    val entries = remember(report, type, uiState.sort, activePeriod) {
        CategoryTrends.sort(report?.categories.orEmpty().filter { it.type == type.apiValue }, uiState.sort, activePeriod)
    }
    val highlight = remember(report, activePeriod) { CategoryTrends.biggestIncrease(report?.categories.orEmpty(), activePeriod) }

    ReportScaffold(
        title = "Evolução por categoria",
        hasData = report != null,
        isLoading = uiState.isLoading,
        isOffline = uiState.isOffline,
        errorMessage = uiState.errorMessage,
        onRefresh = viewModel::load,
        onBack = onBack,
        showBackButton = showBackButton,
        extraBottomPadding = extraBottomPadding,
        listModifier = Modifier.swipeBetweenTabs(
            currentIndex = CategoryTrendType.entries.indexOf(type),
            tabCount = CategoryTrendType.entries.size,
        ) { viewModel.selectType(CategoryTrendType.entries[it]) },
        header = {
            item(key = "trends_type") {
                ReportSegmentedControl(
                    options = CategoryTrendType.entries.map { it to it.label },
                    selected = type,
                    onSelect = viewModel::selectType,
                )
            }
        },
    ) {
        if (report == null) return@ReportScaffold
        val summary = report.summary

        item(key = "trends_summary") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${formatReportShortPeriod(uiState.startPeriod)} a ${formatReportShortPeriod(uiState.endPeriod)} · últimos ${periods.size.coerceAtLeast(1)} meses",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                ReportStatRow(
                    first = { modifier ->
                        ReportStatTile(
                            icon = if (income) LucideIcons.ArrowDownLeft else LucideIcons.ArrowUpRight,
                            label = if (income) "Receitas no período" else "Despesas no período",
                            amount = if (income) summary.incomeAmount else summary.expenseAmount,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                    second = { modifier ->
                        ReportStatTile(
                            icon = LucideIcons.Scale,
                            label = "Média por mês",
                            amount = if (income) summary.averageMonthlyIncomeAmount else summary.averageMonthlyExpenseAmount,
                            hideValues = hideValues,
                            modifier = modifier,
                        )
                    },
                )
            }
        }

        if (!income) {
            item(key = "trends_highlight") {
                BiggestIncreaseCard(
                    period = activePeriod,
                    hit = highlight,
                    hideValues = hideValues,
                    onClick = highlight?.let { (entry, _) -> { viewModel.openLine(entry.categoryId) } },
                )
            }
        }

        item(key = "trends_chart") {
            ReportMonthlyBarsCard(
                title = if (income) "Receitas por mês" else "Despesas por mês",
                subtitle = "Toque numa barra para ver aquele mês na lista abaixo.",
                points = CategoryTrends.monthlyTotals(report, type.apiValue),
                barColor = if (income) colors.chartIncome else colors.chartExpense,
                hideValues = hideValues,
                emptyMessage = if (income) "Nenhuma receita no período." else "Nenhuma despesa no período.",
                selectedIndexOverride = focusIndex,
                onSelectIndex = { index -> periods.getOrNull(index)?.let(viewModel::focusPeriod) },
            )
        }

        if (entries.isEmpty()) {
            item(key = "trends_empty") {
                ReportEmptyList(
                    title = "Nenhum lançamento neste recorte",
                    message = if (income) "Não há receitas nos últimos meses." else "Não há despesas nos últimos meses.",
                )
            }
            return@ReportScaffold
        }

        item(key = "trends_list_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Categorias em ${formatReportPeriod(activePeriod).lowercase()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                    Text(
                        text = "A linha mostra os meses do período. Variações são em relação ao mês anterior.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
                ReportFilterChips(
                    options = CategoryTrendSort.entries.map { it to it.label },
                    selected = uiState.sort,
                    onSelect = viewModel::selectSort,
                )
            }
        }

        items(items = entries, key = { it.categoryId }) { entry ->
            TrendCategoryCard(
                entry = entry,
                expanded = entry.categoryId in uiState.expandedIds,
                focusPeriod = activePeriod,
                showChange = showChange,
                hideValues = hideValues,
                onOpen = { line -> viewModel.openLine(line.key) },
                onToggleExpanded = { viewModel.toggleExpanded(entry.categoryId) },
            )
        }

        item(key = "trends_footer") {
            Text(
                text = "Os totais incluem os valores previstos de recorrências. A média considera os meses com movimento.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    val selected = uiState.selectedLine
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissLine,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            TrendLineDetail(
                line = selected,
                focusPeriod = activePeriod,
                hideValues = hideValues,
                onOpenTransactions = {
                    viewModel.dismissLine()
                    onOpenCategory(selected.openCategoryId, selected.type)
                },
            )
        }
    }
}

@Composable
private fun BiggestIncreaseCard(
    period: String?,
    hit: Pair<CategoryTrendEntry, CategoryTrendValue>?,
    hideValues: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(LucideIcons.TrendingUp, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(14.dp))
                Text(
                    text = "Maior alta em ${formatReportShortPeriod(period)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )
            }
            if (hit == null) {
                Text(
                    text = "Nenhuma alta em despesas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )
            } else {
                val (entry, value) = hit
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CategoryIconBadge(icon = entry.icon, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = CategoryTrends.formatChange(value.changePercentage, value.changeKind) + " em relação ao mês anterior",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                    OpenMonetisMoneyText(
                        amount = value.changeAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.destructive,
                        hideValues = hideValues,
                        showPlusSign = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendCategoryCard(
    entry: CategoryTrendEntry,
    expanded: Boolean,
    focusPeriod: String?,
    showChange: Boolean,
    hideValues: Boolean,
    onOpen: (TrendLine) -> Unit,
    onToggleExpanded: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val children = entry.subcategories
    val direct = entry.directCategory?.takeIf { CategoryTrends.hasDirectMovement(it) }

    OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
        val line = entry.toLine()
        TrendLineRow(
            line = line,
            focusPeriod = focusPeriod,
            showChange = showChange,
            hideValues = hideValues,
            onClick = { onOpen(line) },
        )

        if (children.isNotEmpty()) {
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClickLabel = if (expanded) "Recolher subcategorias" else "Expandir subcategorias", onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (children.size == 1) "1 subcategoria" else "${children.size} subcategorias",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.mutedForeground,
                )
                Icon(
                    imageVector = LucideIcons.ChevronDown,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(18.dp).rotate(if (expanded) 180f else 0f),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    children.forEach { child ->
                        val childLine = child.toLine(entry)
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 16.dp))
                        TrendLineRow(
                            line = childLine,
                            focusPeriod = focusPeriod,
                            showChange = showChange,
                            hideValues = hideValues,
                            onClick = { onOpen(childLine) },
                        )
                    }
                    if (direct != null) {
                        val directLine = direct.toDirectLine(entry)
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 16.dp))
                        TrendLineRow(
                            line = directLine,
                            focusPeriod = focusPeriod,
                            showChange = showChange,
                            hideValues = hideValues,
                            onClick = { onOpen(directLine) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLineRow(
    line: TrendLine,
    focusPeriod: String?,
    showChange: Boolean,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val value = line.values.at(focusPeriod)
    val lineColor = if (line.type == "income") colors.chartIncome else colors.chartExpense

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Ver detalhes de ${line.name}", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (line.isChild) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIconBadge(icon = line.icon, size = if (line.isChild) 32.dp else 40.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = line.name,
                style = if (line.isChild) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (line.isChild) colors.mutedForeground else colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!line.isChild) {
                TrendSparkline(
                    values = line.values.map { it.totalAmount },
                    focusIndex = line.values.indexOfFirst { it.period == focusPeriod },
                    color = lineColor,
                    modifier = Modifier.width(104.dp).height(24.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (value == null || value.totalAmount == 0.0) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            } else {
                OpenMonetisMoneyText(
                    amount = value.totalAmount,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (line.isChild) colors.mutedForeground else colors.foreground,
                    hideValues = hideValues,
                )
            }
            if (showChange && value != null && value.hasMovement) {
                TrendChangeLabel(value = value, type = line.type)
            }
        }
    }
}

/** Arrow plus percentage ("▲ +12,5%"), coloured by whether the change is good for the user. */
@Composable
private fun TrendChangeLabel(value: CategoryTrendValue, type: String) {
    val colors = OpenMonetisTheme.colors
    val tone = CategoryTrends.tone(type, value)
    val color = colors.forTone(tone)
    val (icon, description) = when (value.changeKind) {
        "increase" -> LucideIcons.ArrowUp to "Alta"
        "decrease" -> LucideIcons.ArrowDown to "Queda"
        "stable" -> LucideIcons.Minus to "Estável"
        else -> null to null
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = description, tint = color, modifier = Modifier.size(12.dp))
        }
        Text(
            text = CategoryTrends.formatChange(value.changePercentage, value.changeKind),
            style = MaterialTheme.typography.labelSmall.asTabularMono().copy(fontWeight = FontWeight.Medium),
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryIconBadge(icon: String?, size: Dp) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.secondary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = OpenMonetisCategoryIcons.resolve(icon),
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/**
 * Tiny trend line of a category over the whole window, scaled to its own peak; the dot marks the
 * month in focus. Decorative: the row already says the month's value and change.
 */
@Composable
private fun TrendSparkline(
    values: List<Double>,
    focusIndex: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val baseline = colors.border
    val surface = colors.card
    Canvas(modifier = modifier.clearAndSetSemantics { }) {
        if (values.size < 2) return@Canvas
        val pad = 4.dp.toPx()
        val peak = values.maxOf { it }
        val bottom = size.height - pad
        if (peak <= 0.0) {
            drawLine(baseline, Offset(pad, bottom), Offset(size.width - pad, bottom), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
            return@Canvas
        }
        val stepX = (size.width - 2 * pad) / (values.size - 1)
        val usable = size.height - 2 * pad
        fun yOf(value: Double) = bottom - (value.coerceAtLeast(0.0) / peak).toFloat() * usable
        val path = Path().apply {
            values.forEachIndexed { index, value ->
                val x = pad + index * stepX
                if (index == 0) moveTo(x, yOf(value)) else lineTo(x, yOf(value))
            }
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.55f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val dotIndex = focusIndex.coerceIn(0, values.lastIndex)
        val center = Offset(pad + dotIndex * stepX, yOf(values[dotIndex]))
        drawCircle(surface, radius = 4.5.dp.toPx(), center = center)
        drawCircle(color, radius = 3.dp.toPx(), center = center)
    }
}

@Composable
private fun TrendLineDetail(
    line: TrendLine,
    focusPeriod: String?,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
    val income = line.type == "income"
    val focusIndex = line.values.indexOfFirst { it.period == focusPeriod }.coerceAtLeast(0)
    val monthsNewestFirst = remember(line) { line.values.withIndex().toList().asReversed() }
    // The chart opens on the month the list was showing.
    var selectedMonth by remember(line.key) { mutableIntStateOf(focusIndex) }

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
                CategoryIconBadge(icon = line.icon, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = line.fullLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                    Text(
                        text = if (income) "Receita" else "Despesa",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
            }
        }

        item(key = "facts") {
            Column {
                ReportDetailRow("Total no período") {
                    OpenMonetisMoneyText(line.totalAmount, valueStyle, colors.foreground, hideValues = hideValues)
                }
                ReportDetailRow("Média por mês") {
                    OpenMonetisMoneyText(line.averageAmount, valueStyle, colors.foreground, hideValues = hideValues)
                }
                Text(
                    text = "A média considera os meses com movimento.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }
        }

        item(key = "chart") {
            Spacer(Modifier.height(8.dp))
            ReportMonthlyBarsCard(
                title = "Mês a mês",
                subtitle = null,
                points = line.values.map { it.period to it.totalAmount },
                barColor = if (income) colors.chartIncome else colors.chartExpense,
                hideValues = hideValues,
                emptyMessage = "Sem movimento no período.",
                selectedIndexOverride = selectedMonth,
                onSelectIndex = { selectedMonth = it },
            )
        }

        item(key = "open_transactions") {
            Spacer(Modifier.height(8.dp))
            OpenMonetisSecondaryButton(
                text = "Ver lançamentos da categoria",
                onClick = onOpenTransactions,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "months_title") {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = colors.border)
                Text(
                    text = "Detalhe por mês",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        items(items = monthsNewestFirst, key = { it.value.period }) { (index, value) ->
            TrendMonthRow(
                value = value,
                type = line.type,
                showChange = index > 0,
                highlighted = index == focusIndex,
                hideValues = hideValues,
            )
        }
    }
}

@Composable
private fun TrendMonthRow(
    value: CategoryTrendValue,
    type: String,
    showChange: Boolean,
    highlighted: Boolean,
    hideValues: Boolean,
) {
    val colors = OpenMonetisTheme.colors
    val small = MaterialTheme.typography.labelSmall

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatReportPeriod(value.period),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal),
                color = colors.foreground,
            )
            if (value.totalAmount == 0.0) {
                Text("—", style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground, modifier = Modifier.clearAndSetSemantics { })
            } else {
                OpenMonetisMoneyText(
                    amount = value.totalAmount,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    hideValues = hideValues,
                )
            }
        }
        if (value.hasMovement) {
            if (showChange) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrendChangeLabel(value = value, type = type)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mês anterior", style = small, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = value.previousAmount,
                            style = small,
                            color = colors.mutedForeground,
                            hideValues = hideValues,
                        )
                    }
                }
            }
            if (value.recurringAmount > 0.004) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recorrente previsto", style = small, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = value.recurringAmount,
                        style = small,
                        color = colors.mutedForeground,
                        hideValues = hideValues,
                    )
                }
            }
        }
    }
}
