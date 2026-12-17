package com.openmonetis.feature.home.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.YearMonthPeriod
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** "2026-12" → "Dezembro de 2026" (falls back to the raw value when it is not a period). */
internal fun formatReportPeriod(period: String?): String =
    period?.let { YearMonthPeriod.parse(it)?.fullLabelPtBr() ?: it }.orEmpty()

/**
 * Short date for the narrow fact columns of a list row: "Hoje", "Amanhã" or "23 dez" in the current
 * year, "23/12/2027" otherwise, so the year is never cut off.
 */
internal fun formatReportCompactDate(isoDate: String): String {
    val date = runCatching { java.time.LocalDate.parse(isoDate.take(10)) }.getOrNull() ?: return isoDate
    return if (date.year == java.time.LocalDate.now().year) {
        MoneyFormatter.formatCompactDatePtBr(isoDate)
    } else {
        "%02d/%02d/%04d".format(java.util.Locale.US, date.dayOfMonth, date.monthValue, date.year)
    }
}

/** "2026-12" → "Dez 2026". */
internal fun formatReportShortPeriod(period: String?): String =
    period?.let { YearMonthPeriod.parse(it)?.shortLabelPtBr() ?: it }.orEmpty()

/**
 * Shared frame of a report: glass top bar, pull to refresh, the offline pill and the first-load
 * spinner or error, so the three reports behave the same way.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportScaffold(
    title: String,
    hasData: Boolean,
    isLoading: Boolean,
    isOffline: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    showBackButton: Boolean,
    extraBottomPadding: Dp,
    modifier: Modifier = Modifier,
    listModifier: Modifier = Modifier,
    /** Items shown above the loading and error states too, such as a tab switch. */
    header: LazyListScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
            isRefreshing = isLoading && hasData,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = listModifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 32.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                header()
                when {
                    !hasData && isLoading -> item(key = "report_loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                    !hasData && errorMessage != null -> item(key = "report_error") {
                        ReportEmptyState(
                            icon = LucideIcons.TriangleAlert,
                            title = "Não foi possível carregar o relatório",
                            message = errorMessage,
                            actionLabel = "Tentar novamente",
                            actionIcon = LucideIcons.RefreshCw,
                            onAction = onRefresh,
                        )
                    }
                    else -> {
                        if (hasData && errorMessage != null && !isOffline) {
                            item(key = "report_refresh_error") {
                                OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
                            }
                        }
                        content()
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = title,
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
            actions = { if (isOffline) OpenMonetisOfflinePill() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

/** Segmented control in the style of the Dívidas filter (secondary track, raised selected item). */
@Composable
internal fun <T> ReportSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.secondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(if (isSelected) colors.card else colors.secondary)
                    .then(
                        if (isSelected) Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius)) else Modifier,
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.foreground else colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Horizontally scrolling filter chips. */
@Composable
internal fun <T> ReportFilterChips(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(if (isSelected) colors.primary else colors.secondary)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (isSelected) colors.primaryForeground else colors.foreground,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Small tinted status pill. */
@Composable
internal fun ReportBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
        )
    }
}

/** Warning line (icon + text) for notices the API raises, such as overdue or missing installments. */
@Composable
internal fun ReportNotice(text: String, modifier: Modifier = Modifier, color: Color = OpenMonetisTheme.colors.warning) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = LucideIcons.TriangleAlert,
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = OpenMonetisTheme.colors.foreground,
        )
    }
}

/** One cell of the 2×2 summary grid: icon, label and a money value or a plain text value. */
@Composable
internal fun ReportStatTile(
    icon: ImageVector,
    label: String,
    hideValues: Boolean,
    modifier: Modifier = Modifier,
    amount: Double? = null,
    text: String? = null,
    valueColor: Color = OpenMonetisTheme.colors.foreground,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val valueStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (amount != null) {
                OpenMonetisMoneyText(
                    amount = amount,
                    style = valueStyle,
                    color = valueColor,
                    hideValues = hideValues,
                )
            } else {
                Text(
                    text = text.orEmpty(),
                    style = valueStyle.asTabularMono(),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            footer?.invoke(this)
        }
    }
}

/** Two tiles side by side, so summaries read as a compact 2×2 grid on phones. */
@Composable
internal fun ReportStatRow(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    // Same height for both tiles even when one label wraps to two lines.
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        first(Modifier.weight(1f).fillMaxHeight())
        second(Modifier.weight(1f).fillMaxHeight())
    }
}

/** Label over a value, used for the facts of a list row (A pagar, Próxima, Termina em…). */
@Composable
internal fun ReportFact(
    label: String,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, horizontalAlignment = horizontalAlignment, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = OpenMonetisTheme.colors.mutedForeground, maxLines = 1)
        content()
    }
}

/**
 * Monthly bars for a report outlook. Tapping a bar selects it and shows its exact value above the
 * chart; the first month starts selected because it is the current one.
 */
@Composable
internal fun ReportMonthlyBarsCard(
    title: String,
    subtitle: String?,
    points: List<Pair<String, Double>>,
    barColor: Color,
    hideValues: Boolean,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    /** Controls the selected bar from outside (and reports taps through [onSelectIndex]); null keeps it local, starting on the first month. */
    selectedIndexOverride: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null,
    valueCaption: (index: Int) -> String? = { null },
) {
    val colors = OpenMonetisTheme.colors
    var localIndex by remember(points) { mutableIntStateOf(0) }
    val selectedIndex = (selectedIndexOverride ?: localIndex).coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val maxValue = remember(points) { points.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0 }
    val guideColor = colors.border
    val hasValues = points.any { it.second > 0.004 }

    OpenMonetisSurfaceCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.foreground)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                }
            }

            if (points.isEmpty() || !hasValues) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                return@Column
            }

            val selected = points.getOrNull(selectedIndex) ?: points.first()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formatReportPeriod(selected.first),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = selected.second,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        color = colors.foreground,
                        hideValues = hideValues,
                    )
                }
                valueCaption(selectedIndex)?.let { caption ->
                    Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
            }

            val chartDescription = remember(points, hideValues) {
                if (hideValues) {
                    "Gráfico mensal com valores ocultos"
                } else {
                    points.joinToString(prefix = "Gráfico mensal: ") { (period, value) ->
                        "${formatReportShortPeriod(period)}, ${MoneyFormatter.formatBrl(value)}"
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .semantics { contentDescription = chartDescription }
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val slot = size.width.toFloat() / points.size
                            val tapped = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                            localIndex = tapped
                            onSelectIndex?.invoke(tapped)
                        }
                    },
            ) {
                val slot = size.width / points.size
                val barWidth = (slot * 0.56f).coerceAtMost(22.dp.toPx())
                val chartHeight = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), 0f)
                listOf(0.33f, 0.66f, 1f).forEach { fraction ->
                    val y = chartHeight * (1f - fraction) + 1.dp.toPx()
                    drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                }
                points.forEachIndexed { index, (_, value) ->
                    val height = ((value / maxValue).toFloat().coerceIn(0f, 1f) * chartHeight)
                        .coerceAtLeast(if (value > 0.004) 4.dp.toPx() else 2.dp.toPx())
                    val left = index * slot + (slot - barWidth) / 2f
                    drawRoundRect(
                        color = barColor.copy(alpha = if (index == selectedIndex) 1f else 0.45f),
                        topLeft = Offset(left, chartHeight - height),
                        size = Size(barWidth, height),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { index, (period, _) ->
                    val isSelected = index == selectedIndex
                    Text(
                        text = YearMonthPeriod.parse(period)?.shortLabelPtBr()?.substringBefore(' ') ?: period.takeLast(2),
                        style = MaterialTheme.typography.labelSmall.asTabularMono().copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = if (points.size > 12) 9.sp else 11.sp,
                        ),
                        color = if (isSelected) colors.foreground else colors.mutedForeground,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Empty state for a filtered list, with an optional action to clear the filters. */
@Composable
internal fun ReportEmptyList(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ReportEmptyState(
        icon = LucideIcons.Search,
        title = title,
        message = message,
        actionLabel = actionLabel,
        onAction = onAction,
    )
}

/** Row of a bottom sheet: label on the left, value on the right. */
@Composable
internal fun ReportDetailRow(label: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = OpenMonetisTheme.colors.mutedForeground)
        Box(modifier = Modifier.padding(start = 16.dp)) { value() }
    }
}

@Composable
internal fun ReportDetailText(text: String, color: Color = OpenMonetisTheme.colors.foreground) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Empty state that says what is missing and, when there is one, offers the action that fixes it.
 * Local to the reports so they do not depend on a shared component.
 */
@Composable
private fun ReportEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.brand.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.brandStrong,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.foreground,
                textAlign = TextAlign.Center,
            )
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OpenMonetisSecondaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    leadingIcon = actionIcon,
                    modifier = Modifier.widthIn(min = 200.dp),
                )
            }
        }
    }
}
