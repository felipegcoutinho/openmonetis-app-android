package com.openmonetis.feature.home.tabs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisTransactionSubline
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisMultiSegmentTickBar
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.BudgetOverview
import com.openmonetis.core.model.BudgetRuleReportSummary
import com.openmonetis.core.model.DashboardBillItem
import com.openmonetis.core.model.DashboardBillsSnapshot
import com.openmonetis.core.model.DashboardDistributionSlice
import com.openmonetis.core.model.DashboardHistoryPoint
import com.openmonetis.core.model.DashboardInvoicesSnapshot
import com.openmonetis.core.model.DashboardPaymentStatus
import com.openmonetis.core.model.DashboardPeopleExpenses
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.GoalItem
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.NoteItem
import com.openmonetis.core.model.RecurringExpenseSummaryItem
import com.openmonetis.core.model.YearMonthPeriod
import com.openmonetis.feature.home.TransactionSettlementFilter
import com.openmonetis.feature.home.TransactionTypeFilter

/**
 * Unified native Android Dashboard widget card container:
 * uniform 18dp/16dp padding, crisp integrated title + optional action link, and tight 12dp rhythm.
 */
@Composable
internal fun DashboardWidgetCard(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (actionLabel != null && onAction != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAction)
                            .padding(start = 8.dp, end = 0.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.brandStrong,
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = colors.brandStrong,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun InvoicesDashboardWidget(
    invoices: DashboardInvoicesSnapshot,
    hideValues: Boolean,
    onOpenCards: () -> Unit,
    onCardClick: (cardId: String, period: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val visible = remember(invoices.items) { invoices.items.take(4) }
    DashboardWidgetCard(
        title = "Faturas do mês",
        actionLabel = "Cartões",
        onAction = onOpenCards,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            visible.forEachIndexed { idx, inv ->
                val (statusLabel, statusTint) = when (inv.status) {
                    "paid" -> "Paga" to colors.success
                    "overdue" -> "Vencida" to colors.destructive
                    "closed" -> "Fechada" to colors.warning
                    "partial" -> "Parcial" to colors.info
                    else -> "Aberta" to colors.brandStrong
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCardClick(inv.cardId, inv.period) }
                        .padding(
                            top = if (idx == 0) 2.dp else 10.dp,
                            bottom = if (idx == visible.lastIndex) 2.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OpenMonetisBrandLogo(
                        logo = inv.logo,
                        fallbackIcon = Icons.Outlined.CreditCard,
                        size = 40.dp,
                        cornerRadius = 12.dp,
                        showBorder = false,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = inv.cardName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Vence ${MoneyFormatter.formatCompactDatePtBr(inv.dueDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OpenMonetisMoneyText(
                            amount = inv.remainingAmount.takeIf { it > 0.004 } ?: inv.amount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (inv.status == "paid") colors.success else colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusTint,
                        )
                    }
                }
                if (idx < visible.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.border)
                }
            }
        }
    }
}

@Composable
internal fun BillsDashboardWidget(
    bills: DashboardBillsSnapshot,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit,
    onBillClick: (DashboardBillItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val openBills = remember(bills.items) { bills.items.filterNot { it.isSettled }.take(4) }
    DashboardWidgetCard(
        title = "Contas a pagar",
        actionLabel = "Extrato",
        onAction = onOpenTransactions,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Total em aberto",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisMoneyText(
                    amount = bills.totalOpen,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (bills.overdueCount > 0) colors.destructive else colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
            }
            if (bills.overdueCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(colors.destructive.copy(alpha = if (colors.isDark) 0.20f else 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${bills.overdueCount} vencida(s)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.destructive,
                    )
                }
            }
        }

        if (openBills.isNotEmpty()) {
            HorizontalDivider(color = colors.border)
            Column(modifier = Modifier.fillMaxWidth()) {
                openBills.forEachIndexed { idx, bill ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBillClick(bill) }
                            .padding(
                                top = if (idx == 0) 2.dp else 10.dp,
                                bottom = if (idx == openBills.lastIndex) 2.dp else 10.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpenMonetisEstablishmentLogo(
                            name = bill.name,
                            categoryIcon = null,
                            size = 40.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = bill.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = "Vence ${MoneyFormatter.formatCompactDatePtBr(bill.dueDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (bill.status == "overdue") colors.destructive else colors.mutedForeground,
                                    maxLines = 1,
                                )
                                if (!bill.accountName.isNullOrBlank()) {
                                    Text(
                                        text = "·",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedForeground,
                                    )
                                    if (!bill.accountLogo.isNullOrBlank()) {
                                        OpenMonetisBrandLogo(
                                            logo = bill.accountLogo,
                                            fallbackIcon = Icons.Outlined.AccountBalance,
                                            size = 15.dp,
                                            cornerRadius = 8.dp,
                                            showBorder = false,
                                        )
                                    }
                                    Text(
                                        text = bill.accountName!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedForeground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        OpenMonetisMoneyText(
                            amount = bill.amount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    if (idx < openBills.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.border)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaymentStatusDashboardWidget(
    paymentStatus: DashboardPaymentStatus,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit = {},
    onOpenStatus: (TransactionTypeFilter, TransactionSettlementFilter) -> Unit = { _, _ -> },
) {
    val colors = OpenMonetisTheme.colors
    DashboardWidgetCard(
        title = "Status de pagamentos",
        actionLabel = "Extrato",
        onAction = onOpenTransactions,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PaymentStatusProgressRow(
                label = "Receitas confirmadas",
                confirmed = paymentStatus.income.confirmed,
                pending = paymentStatus.income.pending,
                total = paymentStatus.income.total,
                barColor = colors.success,
                hideValues = hideValues,
                onHeaderClick = { onOpenStatus(TransactionTypeFilter.INCOME, TransactionSettlementFilter.ALL) },
                onConfirmedClick = { onOpenStatus(TransactionTypeFilter.INCOME, TransactionSettlementFilter.PAID) },
                onPendingClick = { onOpenStatus(TransactionTypeFilter.INCOME, TransactionSettlementFilter.UNPAID) },
            )
            HorizontalDivider(color = colors.border)
            PaymentStatusProgressRow(
                label = "Despesas pagas",
                confirmed = paymentStatus.expenses.confirmed,
                pending = paymentStatus.expenses.pending,
                total = paymentStatus.expenses.total,
                barColor = colors.brand,
                hideValues = hideValues,
                onHeaderClick = { onOpenStatus(TransactionTypeFilter.EXPENSE, TransactionSettlementFilter.ALL) },
                onConfirmedClick = { onOpenStatus(TransactionTypeFilter.EXPENSE, TransactionSettlementFilter.PAID) },
                onPendingClick = { onOpenStatus(TransactionTypeFilter.EXPENSE, TransactionSettlementFilter.UNPAID) },
            )
        }
    }
}

@Composable
private fun PaymentStatusProgressRow(
    label: String,
    confirmed: Double,
    pending: Double,
    total: Double,
    barColor: Color,
    hideValues: Boolean,
    onHeaderClick: () -> Unit,
    onConfirmedClick: () -> Unit,
    onPendingClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val ratio = if (total > 0.0) (confirmed / total).toFloat().coerceIn(0f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onHeaderClick)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.foreground,
                )
                Text(
                    text = "${(ratio * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall.asTabularMono().copy(fontWeight = FontWeight.Bold),
                    color = barColor,
                )
            }
            OpenMonetisTickProgressBar(
                progress = ratio,
                fillColor = barColor,
                height = 10.dp,
            )
        }
        // Two clean aligned columns so values never wrap or collide
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onConfirmedClick)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "Confirmado",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisMoneyText(
                    amount = confirmed,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onPendingClick)
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "Pendente",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisMoneyText(
                    amount = pending,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.mutedForeground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
            }
        }
    }
}

@Composable
internal fun HistoryChartDashboardWidget(
    history: List<DashboardHistoryPoint>,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val maxVal = remember(history) {
        history.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val latest = history.lastOrNull()
    val guideColor = colors.border

    DashboardWidgetCard(
        title = "Receitas vs Despesas (6 meses)",
        actionLabel = "Extrato",
        onAction = onOpenTransactions,
    ) {
        if (latest != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Saldo do período",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisMoneyText(
                    amount = latest.balance,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (latest.balance >= 0) colors.success else colors.destructive,
                    hideValues = hideValues,
                    showPlusSign = true,
                    animateChanges = false,
                )
            }
        }

        // Dedicated legend row with breathing room (never collides with KPI amount)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot("Receitas", colors.success)
            LegendDot("Despesas", colors.brand)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            if (history.isEmpty()) return@Canvas
            val groupWidth = size.width / history.size
            val barWidth = (groupWidth * 0.25f).coerceAtMost(16.dp.toPx())
            val gap = 4.dp.toPx()
            val chartHeight = size.height - 6.dp.toPx()
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), 0f)

            listOf(0.25f, 0.55f, 0.85f).forEach { frac ->
                val y = chartHeight * (1f - frac)
                drawLine(
                    color = guideColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
            }

            history.forEachIndexed { idx, pt ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val incH = ((pt.income / maxVal).toFloat().coerceIn(0f, 1f)) * chartHeight
                val expH = ((pt.expenses / maxVal).toFloat().coerceIn(0f, 1f)) * chartHeight
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                val isLatest = idx == history.lastIndex

                drawRoundRect(
                    color = colors.success.copy(alpha = if (isLatest) 1f else 0.72f),
                    topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incH),
                    size = Size(barWidth, incH.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = colors.brand.copy(alpha = if (isLatest) 1f else 0.72f),
                    topLeft = Offset(centerX + gap / 2f, chartHeight - expH),
                    size = Size(barWidth, expH.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = radius,
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            history.forEachIndexed { idx, pt ->
                val shortMonth = YearMonthPeriod.parse(pt.period)?.shortLabelPtBr()?.substringBefore(' ') ?: pt.period.takeLast(2)
                val isLatest = idx == history.lastIndex
                Text(
                    text = shortMonth,
                    style = MaterialTheme.typography.labelSmall.asTabularMono().copy(
                        fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isLatest) colors.foreground else colors.mutedForeground,
                )
            }
        }

        if (latest != null) {
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                VerticalTickLegendMetric(
                    label = "Receitas",
                    amount = latest.income,
                    color = colors.success,
                    hideValues = hideValues,
                    modifier = Modifier.weight(1f),
                )
                VerticalTickLegendMetric(
                    label = "Despesas",
                    amount = latest.expenses,
                    color = colors.brand,
                    hideValues = hideValues,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium, color = OpenMonetisTheme.colors.mutedForeground)
    }
}

@Composable
private fun VerticalTickLegendMetric(
    label: String,
    amount: Double,
    color: Color,
    hideValues: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(color),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OpenMonetisMoneyText(
                amount = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                hideValues = hideValues,
                animateChanges = false,
            )
        }
    }
}

@Composable
private fun SemiCircularGauge(
    progress: Float,
    accentColor: Color,
    centerValue: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
) {
    val colors = OpenMonetisTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = OpenMonetisMotion.gentleSpring(),
        label = "semiGaugeProgress",
    )
    val trackColor = colors.mutedForeground.copy(alpha = 0.20f)

    Box(
        modifier = modifier.size(width = size, height = size * 0.58f),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 8.dp.toPx()
            val arcDiameter = this.size.width - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = accentColor,
                    startAngle = 180f,
                    sweepAngle = 180f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Column(
            modifier = Modifier.padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleSmall.asTabularMono().copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
internal fun BudgetsDashboardWidget(
    overview: BudgetOverview,
    hideValues: Boolean,
    onOpenBudgets: (() -> Unit)? = null,
    onCategoryClick: ((String) -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val totalPct = (overview.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val gaugeColor = when {
        overview.exceededAmount > 0 -> colors.destructive
        totalPct >= 0.85f -> colors.warning
        else -> colors.brand
    }

    DashboardWidgetCard(
        title = "Orçamentos",
        actionLabel = if (onOpenBudgets != null) "Ver tudo" else null,
        onAction = onOpenBudgets,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("Comprometido", style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                OpenMonetisMoneyText(
                    amount = overview.committedAmount,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (overview.exceededAmount > 0) colors.destructive else colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
                Text(
                    text = if (hideValues) "Limite: ••••" else "de ${MoneyFormatter.formatBrl(overview.allocatedAmount)}",
                    style = MaterialTheme.typography.bodySmall.asTabularMono(),
                    color = colors.mutedForeground,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            SemiCircularGauge(
                progress = totalPct,
                accentColor = gaugeColor,
                centerValue = "${overview.usagePercentage.toInt()}%",
                centerSubtitle = "usado",
            )
        }

        if (overview.items.isNotEmpty()) {
            HorizontalDivider(color = colors.border)
            val topItems = remember(overview.items) { overview.items.sortedByDescending { it.usagePercentage }.take(4) }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                topItems.forEach { item ->
                    val frac = (item.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f)
                    val (statusText, statusColor) = when (item.status) {
                        "exceeded" -> "Acima" to colors.destructive
                        "warning", "reached" -> "Atenção" to colors.warning
                        else -> "No ritmo" to colors.success
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (onCategoryClick != null) {
                                    onCategoryClick(item.categoryId)
                                } else {
                                    onOpenBudgets?.invoke()
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            OpenMonetisMoneyText(
                                amount = item.committedAmount,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.foreground,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${item.usagePercentage.toInt()}% do limite",
                                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                color = colors.mutedForeground,
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = statusColor,
                            )
                        }
                        OpenMonetisTickProgressBar(
                            progress = frac,
                            fillColor = statusColor,
                            height = 10.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BudgetRuleDashboardWidget(
    report: BudgetRuleReportSummary,
    hideValues: Boolean,
    onOpenBudgets: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val bucketVisuals = remember(report.buckets, colors) {
        report.buckets.map { bucket ->
            val label = when (bucket.bucket) {
                "needs" -> "Essenciais"
                "wants" -> "Desejos"
                "savings" -> "Poupança"
                else -> bucket.bucket
            }
            val tint = when (bucket.bucket) {
                "needs" -> colors.chartBalance
                "wants" -> colors.budgetRuleWants
                else -> colors.success
            }
            Triple(bucket, label, tint)
        }
    }
    val ruleTitle = remember(report.buckets) {
        val needs = report.buckets.firstOrNull { it.bucket == "needs" }?.targetPercentage?.toInt()
        val wants = report.buckets.firstOrNull { it.bucket == "wants" }?.targetPercentage?.toInt()
        val savings = report.buckets.firstOrNull { it.bucket == "savings" }?.targetPercentage?.toInt()
        if (needs != null && wants != null && savings != null) {
            "Regra $needs/$wants/$savings"
        } else {
            "Regra 50/30/20"
        }
    }

    DashboardWidgetCard(
        title = ruleTitle,
        actionLabel = if (onOpenBudgets != null) "Orçamentos" else null,
        onAction = onOpenBudgets,
    ) {
        OpenMonetisMultiSegmentTickBar(
            segments = bucketVisuals.map { (bucket, _, tint) ->
                (bucket.actualPercentage ?: 0.0).toFloat() to tint
            },
            height = 10.dp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            bucketVisuals.forEach { (_, label, tint) ->
                LegendDot(label = label, color = tint)
            }
        }

        HorizontalDivider(color = colors.border)

        Column(modifier = Modifier.fillMaxWidth()) {
            bucketVisuals.forEachIndexed { idx, (bucket, label, tint) ->
                val actualPct = (bucket.actualPercentage ?: 0.0).toInt()
                val statusText = when {
                    bucket.bucket == "savings" && actualPct >= bucket.targetPercentage -> "Excelente"
                    bucket.bucket != "savings" && actualPct > bucket.targetPercentage + 5 -> "Acima"
                    else -> "No ritmo"
                }
                val statusColor = when (statusText) {
                    "Acima" -> colors.destructive
                    "Excelente" -> colors.success
                    else -> tint
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (idx == 0) 2.dp else 10.dp,
                            bottom = if (idx == bucketVisuals.lastIndex) 2.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tint),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.foreground,
                        )
                        Text(
                            text = "$actualPct% atual · meta ${bucket.targetPercentage}%",
                            style = MaterialTheme.typography.bodySmall.asTabularMono(),
                            color = colors.mutedForeground,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OpenMonetisMoneyText(
                            amount = bucket.actualAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor,
                        )
                    }
                }
                if (idx < bucketVisuals.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 22.dp), color = colors.border)
                }
            }
        }
    }
}

@Composable
internal fun GoalsDashboardWidget(
    goals: List<GoalItem>,
    hideValues: Boolean,
    onOpenGoals: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val activeGoals = remember(goals) { goals.filter { it.status == "active" }.ifEmpty { goals }.take(4) }
    val totalCurrent = remember(activeGoals) { activeGoals.sumOf { it.currentAmount } }
    val totalTarget = remember(activeGoals) { activeGoals.sumOf { it.targetAmount }.coerceAtLeast(1.0) }
    val overallPct = (totalCurrent / totalTarget).toFloat().coerceIn(0f, 1f)

    DashboardWidgetCard(
        title = "Metas",
        actionLabel = if (onOpenGoals != null) "Ver tudo" else null,
        onAction = onOpenGoals,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Acumulado em metas", style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                OpenMonetisMoneyText(
                    amount = totalCurrent,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
                Text(
                    text = if (hideValues) "Alvo: ••••" else "alvo ${MoneyFormatter.formatBrl(totalTarget)}",
                    style = MaterialTheme.typography.bodySmall.asTabularMono(),
                    color = colors.mutedForeground,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            SemiCircularGauge(
                progress = overallPct,
                accentColor = if (overallPct >= 1f) colors.success else colors.brand,
                centerValue = "${(overallPct * 100).toInt()}%",
                centerSubtitle = "metas",
            )
        }

        HorizontalDivider(color = colors.border)

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            activeGoals.forEach { goal ->
                val frac = (goal.progressPercentage / 100.0).toFloat().coerceIn(0f, 1f)
                val pctInt = goal.progressPercentage.toInt()
                val (statusText, statusColor) = when {
                    pctInt >= 100 -> "Concluída" to colors.success
                    pctInt >= 60 -> "No ritmo" to colors.brandStrong
                    else -> "Em andamento" to colors.info
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = onOpenGoals != null) { onOpenGoals?.invoke() }
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpenMonetisBrandLogo(
                            logo = goal.accountLogo,
                            fallbackIcon = Icons.Outlined.Flag,
                            size = 40.dp,
                            cornerRadius = 12.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$pctInt% concluído",
                                style = MaterialTheme.typography.bodySmall.asTabularMono(),
                                color = colors.mutedForeground,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            OpenMonetisMoneyText(
                                amount = goal.currentAmount,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.foreground,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = statusColor,
                            )
                        }
                    }
                    OpenMonetisTickProgressBar(
                        progress = frac,
                        fillColor = if (frac >= 1f) colors.success else colors.brand,
                        height = 10.dp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecurringExpensesDashboardWidget(
    items: List<RecurringExpenseSummaryItem>,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit,
    onItemClick: (RecurringExpenseSummaryItem) -> Unit = { onOpenTransactions() },
) {
    val colors = OpenMonetisTheme.colors
    val total = remember(items) { items.sumOf { it.amount } }
    val visible = remember(items) { items.take(4) }

    DashboardWidgetCard(
        title = "Despesas recorrentes",
        actionLabel = "Extrato",
        onAction = onOpenTransactions,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Total mensal",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisMoneyText(
                    amount = total,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(colors.secondary)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "${items.size} fixa(s)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.mutedForeground,
                )
            }
        }
        HorizontalDivider(color = colors.border)
        Column(modifier = Modifier.fillMaxWidth()) {
            visible.forEachIndexed { idx, rec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(rec) }
                        .padding(
                            top = if (idx == 0) 2.dp else 10.dp,
                            bottom = if (idx == visible.lastIndex) 2.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OpenMonetisEstablishmentLogo(
                        name = rec.name,
                        categoryIcon = rec.categoryIcon,
                        size = 40.dp,
                        fallbackIcon = Icons.Outlined.Repeat,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = rec.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OpenMonetisTransactionSubline(
                            prefixText = rec.categoryName,
                            sourceName = rec.cardName ?: rec.accountName,
                            sourceLogo = rec.cardLogo ?: rec.accountLogo,
                            isCardSource = rec.cardName != null,
                            suffixText = if (rec.categoryName == null && rec.cardName == null && rec.accountName == null) "Recorrente" else null,
                        )
                    }
                    OpenMonetisMoneyText(
                        amount = rec.amount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                if (idx < visible.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.border)
                }
            }
        }
    }
}

@Composable
internal fun PeopleExpensesDashboardWidget(
    peopleExpenses: DashboardPeopleExpenses,
    hideValues: Boolean,
    onOpenPeople: () -> Unit = {},
    onPersonClick: (personId: String) -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    DashboardWidgetCard(
        title = "Gastos por pessoa",
        actionLabel = "Pessoas",
        onAction = onOpenPeople,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            peopleExpenses.items.take(5).forEach { person ->
                val frac = (person.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPersonClick(person.personId) }
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpenMonetisPersonAvatar(
                            name = person.personName,
                            avatarUrl = person.personAvatarUrl,
                            size = 38.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = person.personName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${person.percentage.toInt()}% do total",
                                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                color = colors.mutedForeground,
                            )
                        }
                        OpenMonetisMoneyText(
                            amount = person.amount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    OpenMonetisTickProgressBar(
                        progress = frac,
                        fillColor = colors.brand,
                        height = 10.dp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DistributionDashboardWidget(
    title: String,
    slices: List<DashboardDistributionSlice>,
    labelMapper: (String) -> String,
    hideValues: Boolean,
    onOpenTransactions: () -> Unit = {},
    onSliceClick: (key: String) -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val palette = listOf(colors.brand, colors.info, colors.success, colors.teal, colors.warning, colors.destructive)
    val sorted = remember(slices) { slices.sortedByDescending { it.amount }.take(6) }

    DashboardWidgetCard(
        title = title,
        actionLabel = "Extrato",
        onAction = onOpenTransactions,
    ) {
        OpenMonetisMultiSegmentTickBar(
            segments = sorted.mapIndexed { idx, slice ->
                slice.percentage.toFloat() to palette[idx % palette.size]
            },
            height = 10.dp,
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sorted.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    pair.forEach { slice ->
                        val idx = sorted.indexOf(slice)
                        val segColor = palette[idx % palette.size]
                        VerticalTickLegendMetric(
                            label = labelMapper(slice.key),
                            amount = slice.amount,
                            color = segColor,
                            hideValues = hideValues,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSliceClick(slice.key) }
                                .padding(vertical = 2.dp),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun InboxDashboardWidget(
    pendingCount: Int,
    onOpenInbox: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    DashboardWidgetCard(
        title = "Caixa de entrada",
        actionLabel = "Abrir",
        onAction = onOpenInbox,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenInbox)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.brandStrong.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Inbox, contentDescription = null, tint = colors.brandStrong, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (pendingCount > 0) "$pendingCount captura(s) pendente(s)" else "Tudo revisado",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.foreground,
                )
                Text(
                    text = if (pendingCount > 0) "Toque para conciliar ou lançar" else "Sem notificações aguardando revisão",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            if (pendingCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(colors.brand)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "$pendingCount",
                        style = MaterialTheme.typography.labelMedium.asTabularMono().copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryForeground,
                    )
                }
            }
        }
    }
}

@Composable
internal fun NotesDashboardWidget(
    notes: List<NoteItem>,
    onOpenNotes: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val visible = remember(notes) { notes.take(4) }

    DashboardWidgetCard(
        title = "Anotações",
        actionLabel = "Abrir",
        onAction = onOpenNotes,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            visible.forEachIndexed { idx, note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenNotes)
                        .padding(
                            top = if (idx == 0) 2.dp else 10.dp,
                            bottom = if (idx == visible.lastIndex) 2.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                (if (note.isCompleted) colors.success else colors.brandStrong)
                                    .copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (note.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = if (note.isCompleted) colors.success else colors.brandStrong,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = when (note.kind) {
                            "checklist" -> "${note.completedItemCount}/${note.totalItemCount} concluídos"
                            "task" -> note.dueDate?.let { "Até ${MoneyFormatter.formatCompactDatePtBr(it)}" } ?: "Tarefa"
                            else -> note.content?.take(60) ?: "Nota"
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (idx < visible.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp), color = colors.border)
                }
            }
        }
    }
}

@Composable
internal fun DashboardWidgetPreferencesSheet(
    current: DashboardWidgetPreferences,
    isSaving: Boolean,
    onSave: (DashboardWidgetPreferences) -> Unit,
    onReset: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val supportedIds = remember { DashboardWidgetPreferences.DEFAULT_WIDGET_ORDER }
    val ordered = remember(current) {
        val merged = (current.order.filter { it in supportedIds } + supportedIds).distinct()
        mutableStateListOf<String>().apply { addAll(merged) }
    }
    val hidden = remember(current) {
        mutableStateListOf<String>().apply { addAll(current.hidden.filter { it in supportedIds }) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Widgets do Início", style = MaterialTheme.typography.headlineSmall, color = colors.foreground)
        Text(
            text = "Ative, oculte ou reordene os blocos. A preferência sincroniza com sua conta.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.mutedForeground,
        )

        OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(0.dp)) {
            ordered.forEachIndexed { index, id ->
                val visible = id !in hidden
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(widgetLabelPtBr(id), style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                    }
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val moved = ordered.removeAt(index)
                                ordered.add(index - 1, moved)
                            }
                        },
                        enabled = index > 0 && !isSaving,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Subir", tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (index < ordered.lastIndex) {
                                val moved = ordered.removeAt(index)
                                ordered.add(index + 1, moved)
                            }
                        },
                        enabled = index < ordered.lastIndex && !isSaving,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Descer", tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                    }
                    Switch(
                        checked = visible,
                        enabled = !isSaving,
                        onCheckedChange = { shouldShow ->
                            if (shouldShow) hidden.remove(id) else if (id !in hidden) hidden.add(id)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.primaryForeground,
                            checkedTrackColor = colors.primary,
                        ),
                    )
                }
                if (index < ordered.lastIndex) HorizontalDivider(color = colors.border)
            }
        }

        OpenMonetisPrimaryButton(
            text = if (isSaving) "Salvando..." else "Salvar ordem",
            loading = isSaving,
            onClick = {
                val extraOrder = current.order.filter { it !in supportedIds }
                val extraHidden = current.hidden.filter { it !in supportedIds }
                onSave(
                    DashboardWidgetPreferences(
                        order = ordered.toList() + extraOrder,
                        hidden = hidden.toList() + extraHidden,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OpenMonetisSecondaryButton(
            text = "Restaurar padrão",
            onClick = onReset,
            enabled = !isSaving,
            leadingIcon = Icons.Outlined.RestartAlt,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

internal fun widgetLabelPtBr(id: String): String = when (id) {
    "attention" -> "Precisa de atenção"
    "accounts" -> "Contas"
    "invoices" -> "Faturas do mês"
    "bills" -> "Contas a pagar"
    "payment-status" -> "Status de pagamentos"
    "recurring-expenses" -> "Despesas recorrentes"
    "inbox" -> "Caixa de entrada"
    "budgets" -> "Orçamentos"
    "goals" -> "Metas"
    "budget-rule" -> "Regra 50/30/20"
    "income-expense-balance" -> "Receitas vs Despesas (6 meses)"
    "expense-categories" -> "Despesas por categoria"
    "income-categories" -> "Receitas por categoria"
    "people" -> "Gastos por pessoa"
    "payment-conditions" -> "Condições de pagamento"
    "payment-methods" -> "Meios de pagamento"
    "notes" -> "Anotações"
    else -> id
}

internal fun conditionLabelPtBr(key: String): String = when (key) {
    "single" -> "À vista"
    "installment" -> "Parcelado"
    "recurring" -> "Recorrente"
    else -> key
}

internal fun paymentMethodWidgetLabelPtBr(key: String): String = when (key) {
    "pix" -> "Pix"
    "credit_card" -> "Cartão de crédito"
    "debit_card" -> "Cartão de débito"
    "bank_transfer" -> "Transferência"
    "boleto" -> "Boleto"
    "cash" -> "Dinheiro"
    "benefits" -> "Benefício"
    else -> key
}
