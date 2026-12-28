package com.openmonetis.feature.home.tabs

import android.app.Activity
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.openmonetis.core.data.repository.DashboardBundle
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisLogoGlyph
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.dashboardAtmosphereBackground
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.model.DashboardAttentionItem
import com.openmonetis.core.model.DashboardCategoryExpense
import com.openmonetis.core.model.DashboardWidgetPreferences
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.DashboardBillItem
import com.openmonetis.core.model.YearMonthPeriod
import com.openmonetis.feature.home.MainTab
import com.openmonetis.feature.home.TransactionAdvancedFilters
import com.openmonetis.feature.home.TransactionConditionFilter
import com.openmonetis.feature.home.TransactionPaymentMethodFilter
import com.openmonetis.feature.home.TransactionSettlementFilter
import com.openmonetis.feature.home.TransactionSortOption
import com.openmonetis.feature.home.TransactionTypeFilter
import com.openmonetis.feature.home.WalletSection
import com.openmonetis.feature.home.composer.ComposerType
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardTab(
    bundle: DashboardBundle?,
    selectedPeriod: YearMonthPeriod,
    userName: String?,
    userAvatarUrl: String?,
    isOffline: Boolean,
    pendingOutboxCount: Int,
    inboxPendingCount: Int = 0,
    isLoading: Boolean,
    isSavingWidgetPrefs: Boolean = false,
    errorMessage: String?,
    hideValues: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleHideValues: () -> Unit,
    onFlushOutbox: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateToTab: (MainTab) -> Unit,
    onQuickCreateTransaction: (ComposerType) -> Unit = {},
    onOpenWalletSection: (WalletSection) -> Unit = { onNavigateToTab(MainTab.WALLET) },
    onOpenAccountDetail: (accountId: String) -> Unit = { onOpenWalletSection(WalletSection.ACCOUNTS) },
    onOpenCardDetail: (cardId: String, period: String?) -> Unit = { _, _ -> onOpenWalletSection(WalletSection.CARDS) },
    onOpenBillDetail: (DashboardBillItem) -> Unit = { onNavigateToTab(MainTab.TRANSACTIONS) },
    onOpenPersonDetail: (personId: String) -> Unit = { onNavigateToTab(MainTab.PEOPLE) },
    onOpenCategoryDetail: (categoryId: String, type: String) -> Unit = { _, _ -> onNavigateToTab(MainTab.CATEGORIES) },
    onOpenTransactionsFiltered: (
        settlement: TransactionSettlementFilter,
        advancedFilters: TransactionAdvancedFilters,
        query: String,
    ) -> Unit = { _, _, _ -> onNavigateToTab(MainTab.TRANSACTIONS) },
    onOpenNotes: () -> Unit = {},
    onQuickCreateNote: () -> Unit = onOpenNotes,
    onAttentionItemClick: (DashboardAttentionItem) -> Unit = {},
    onSaveWidgetPreferences: (DashboardWidgetPreferences) -> Unit = {},
    onResetWidgetPreferences: () -> Unit = {},
    onTopScrolledChanged: (Boolean) -> Unit = {},
    onQuickActionsScrolledAway: (Boolean) -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val view = LocalView.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var showCustomizeSheet by remember { mutableStateOf(false) }
    val hiddenSet = remember(bundle?.widgetPreferences) {
        bundle?.widgetPreferences?.hidden?.toSet().orEmpty()
    }
    val orderedWidgets = remember(bundle?.widgetPreferences) {
        val order = bundle?.widgetPreferences?.order.orEmpty()
        (order + DashboardWidgetPreferences.DEFAULT_WIDGET_ORDER).distinct()
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20
        }
    }
    androidx.compose.runtime.LaunchedEffect(isScrolled) {
        onTopScrolledChanged(isScrolled)
    }
    // The hero's quick action tiles already open the composer, so the floating "+" only joins once
    // they have scrolled out of view (avoids two entry points and the FAB covering the cards).
    val quickActionsBottomPx = with(density) { 300.dp.toPx() }
    val areQuickActionsScrolledAway by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > quickActionsBottomPx
        }
    }
    androidx.compose.runtime.LaunchedEffect(areQuickActionsScrolledAway) {
        onQuickActionsScrolledAway(areQuickActionsScrolledAway)
    }

    OpenMonetisPullToRefreshBox(
        indicatorTopPadding = statusTop + 8.dp,
        isRefreshing = isLoading && bundle != null,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Seamless Full-Bleed Primary Atmospheric Hero (fades smoothly into page background)
                item(key = "hero_primary_card") {
                    DashboardPrimaryHeroCard(
                        selectedPeriod = selectedPeriod,
                        bundle = bundle,
                        userName = userName,
                        userAvatarUrl = userAvatarUrl,
                        hideValues = hideValues,
                        isOffline = isOffline,
                        pendingOutboxCount = pendingOutboxCount,
                        inboxPendingCount = inboxPendingCount,
                        isLoading = isLoading,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onToggleHideValues = onToggleHideValues,
                        onFlushOutbox = onFlushOutbox,
                        onOpenProfileMenu = { onNavigateToTab(MainTab.MENU) },
                        onQuickCreateTransaction = onQuickCreateTransaction,
                        onQuickCreateNote = onQuickCreateNote,
                        onOpenIncomeTransactions = {
                            onOpenTransactionsFiltered(
                                TransactionSettlementFilter.ALL,
                                TransactionAdvancedFilters(type = TransactionTypeFilter.INCOME),
                                "",
                            )
                        },
                        onOpenExpenseTransactions = {
                            onOpenTransactionsFiltered(
                                TransactionSettlementFilter.ALL,
                                TransactionAdvancedFilters(type = TransactionTypeFilter.EXPENSE),
                                "",
                            )
                        },
                    )
                }

            when {
                bundle == null && isLoading -> {
                    item(key = "dashboard_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                }

                bundle == null && errorMessage != null -> {
                    item(key = "dashboard_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
                            OpenMonetisSecondaryButton(
                                text = "Tentar novamente",
                                onClick = onRefresh,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                bundle != null -> {
                    val snapshot = bundle.snapshot

                    orderedWidgets.forEach { widgetId ->
                        if (widgetId in hiddenSet) return@forEach

                        when (widgetId) {
                            "attention" -> if (bundle.attention.isNotEmpty()) {
                                item(key = "widget_attention") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        val visibleAttention = bundle.attention.take(5)
                                        DashboardWidgetCard(title = "Precisa de atenção") {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                visibleAttention.forEachIndexed { index, item ->
                                                    AttentionItemRow(
                                                        item = item,
                                                        hideValues = hideValues,
                                                        isFirst = index == 0,
                                                        isLast = index == visibleAttention.lastIndex,
                                                        onClick = { onAttentionItemClick(item) },
                                                    )
                                                    if (index < visibleAttention.lastIndex) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(start = 52.dp),
                                                            color = colors.border,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            "accounts" -> if (snapshot.accounts.items.isNotEmpty()) {
                                item(key = "widget_accounts") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        val visibleAccounts = snapshot.accounts.items.take(4)
                                        DashboardWidgetCard(
                                            title = "Contas",
                                            actionLabel = "Ver tudo",
                                            onAction = { onOpenWalletSection(WalletSection.ACCOUNTS) },
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                visibleAccounts.forEachIndexed { index, account ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { onOpenAccountDetail(account.id) }
                                                            .padding(
                                                                top = if (index == 0) 2.dp else 10.dp,
                                                                bottom = if (index == visibleAccounts.lastIndex) 2.dp else 10.dp,
                                                            ),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    ) {
                                                        OpenMonetisBrandLogo(
                                                            logo = account.logo,
                                                            fallbackIcon = Icons.Outlined.AccountBalance,
                                                            size = 40.dp,
                                                            cornerRadius = 12.dp,
                                                            showBorder = false,
                                                        )
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = account.name,
                                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                                color = colors.foreground,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            if (account.excludeFromBalance) {
                                                                Text(
                                                                    text = "Fora do saldo total",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = colors.mutedForeground,
                                                                )
                                                            }
                                                        }
                                                        OpenMonetisMoneyText(
                                                            amount = account.balance,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = if (account.balance < 0) colors.destructive else colors.foreground,
                                                            hideValues = hideValues,
                                                            animateChanges = false,
                                                        )
                                                    }
                                                    if (index < visibleAccounts.lastIndex) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(start = 52.dp),
                                                            color = colors.border,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            "invoices" -> bundle.invoices?.takeIf { it.items.isNotEmpty() }?.let { inv ->
                                item(key = "widget_invoices") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        InvoicesDashboardWidget(
                                            invoices = inv,
                                            hideValues = hideValues,
                                            onOpenCards = { onOpenWalletSection(WalletSection.CARDS) },
                                            onCardClick = { cardId, period -> onOpenCardDetail(cardId, period) },
                                        )
                                    }
                                }
                            }

                            "bills" -> bundle.bills?.takeIf { it.items.isNotEmpty() }?.let { bills ->
                                item(key = "widget_bills") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        BillsDashboardWidget(
                                            bills = bills,
                                            hideValues = hideValues,
                                            onOpenTransactions = {
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.UNPAID,
                                                    TransactionAdvancedFilters(sort = TransactionSortOption.DUE_DATE),
                                                    "",
                                                )
                                            },
                                            onBillClick = onOpenBillDetail,
                                        )
                                    }
                                }
                            }

                            "payment-status" -> {
                                item(key = "widget_payment_status") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        PaymentStatusDashboardWidget(
                                            paymentStatus = snapshot.paymentStatus,
                                            hideValues = hideValues,
                                            onOpenTransactions = { onNavigateToTab(MainTab.TRANSACTIONS) },
                                            onOpenStatus = { type, settlement ->
                                                onOpenTransactionsFiltered(
                                                    settlement,
                                                    TransactionAdvancedFilters(type = type),
                                                    "",
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            "income-expense-balance" -> if (snapshot.metrics.history.isNotEmpty()) {
                                item(key = "widget_history") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        HistoryChartDashboardWidget(
                                            history = snapshot.metrics.history,
                                            hideValues = hideValues,
                                            onOpenTransactions = { onNavigateToTab(MainTab.TRANSACTIONS) },
                                        )
                                    }
                                }
                            }

                            "budgets" -> bundle.budgets?.takeIf { it.allocatedAmount > 0 || it.items.isNotEmpty() }?.let { budgets ->
                                item(key = "widget_budgets") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        BudgetsDashboardWidget(
                                            overview = budgets,
                                            hideValues = hideValues,
                                            onOpenBudgets = { onNavigateToTab(MainTab.BUDGETS) },
                                            onCategoryClick = { catId -> onOpenCategoryDetail(catId, "expense") },
                                        )
                                    }
                                }
                            }

                            "budget-rule" -> bundle.budgetRule?.takeIf { it.buckets.isNotEmpty() }?.let { rule ->
                                item(key = "widget_budget_rule") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        BudgetRuleDashboardWidget(
                                            report = rule,
                                            hideValues = hideValues,
                                            onOpenBudgets = { onNavigateToTab(MainTab.BUDGETS) },
                                        )
                                    }
                                }
                            }

                            "goals" -> if (bundle.goals.isNotEmpty()) {
                                item(key = "widget_goals") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        GoalsDashboardWidget(
                                            goals = bundle.goals,
                                            hideValues = hideValues,
                                            onOpenGoals = { onNavigateToTab(MainTab.GOALS) },
                                        )
                                    }
                                }
                            }

                            "recurring-expenses" -> if (bundle.recurringExpenses.isNotEmpty()) {
                                item(key = "widget_recurring") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        RecurringExpensesDashboardWidget(
                                            items = bundle.recurringExpenses,
                                            hideValues = hideValues,
                                            onOpenTransactions = {
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(
                                                        type = TransactionTypeFilter.EXPENSE,
                                                        condition = TransactionConditionFilter.RECURRING,
                                                    ),
                                                    "",
                                                )
                                            },
                                            onItemClick = { rec ->
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(
                                                        type = TransactionTypeFilter.EXPENSE,
                                                        condition = TransactionConditionFilter.RECURRING,
                                                    ),
                                                    rec.name,
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            "inbox" -> {
                                item(key = "widget_inbox") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        InboxDashboardWidget(
                                            pendingCount = bundle.inboxPendingCount,
                                            onOpenInbox = { onNavigateToTab(MainTab.INBOX) },
                                        )
                                    }
                                }
                            }

                            "expense-categories" -> if (snapshot.topExpenseCategories.isNotEmpty()) {
                                item(key = "widget_expense_categories") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        DashboardWidgetCard(
                                            title = "Despesas por categoria",
                                            actionLabel = "Categorias",
                                            onAction = { onNavigateToTab(MainTab.CATEGORIES) },
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                                snapshot.topExpenseCategories.forEach { category ->
                                                    CategoryExpenseBarRow(
                                                        category = category,
                                                        barColor = colors.brand,
                                                        hideValues = hideValues,
                                                        onClick = { onOpenCategoryDetail(category.categoryId, "expense") },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            "income-categories" -> if (snapshot.topIncomeCategories.isNotEmpty()) {
                                item(key = "widget_income_categories") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        DashboardWidgetCard(
                                            title = "Receitas por categoria",
                                            actionLabel = "Categorias",
                                            onAction = { onNavigateToTab(MainTab.CATEGORIES) },
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                                snapshot.topIncomeCategories.forEach { category ->
                                                    CategoryExpenseBarRow(
                                                        category = category,
                                                        barColor = colors.success,
                                                        hideValues = hideValues,
                                                        onClick = { onOpenCategoryDetail(category.categoryId, "income") },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            "people" -> if (snapshot.peopleExpenses.items.isNotEmpty()) {
                                item(key = "widget_people") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        PeopleExpensesDashboardWidget(
                                            peopleExpenses = snapshot.peopleExpenses,
                                            hideValues = hideValues,
                                            onOpenPeople = { onNavigateToTab(MainTab.PEOPLE) },
                                            onPersonClick = onOpenPersonDetail,
                                        )
                                    }
                                }
                            }

                            "payment-conditions" -> if (snapshot.expenseDistribution.conditions.isNotEmpty()) {
                                item(key = "widget_conditions") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        DistributionDashboardWidget(
                                            title = "Condições de pagamento",
                                            slices = snapshot.expenseDistribution.conditions,
                                            labelMapper = ::conditionLabelPtBr,
                                            hideValues = hideValues,
                                            onOpenTransactions = {
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(type = TransactionTypeFilter.EXPENSE),
                                                    "",
                                                )
                                            },
                                            onSliceClick = { key ->
                                                val condition = TransactionConditionFilter.entries
                                                    .firstOrNull { it.apiValue == key }
                                                    ?: TransactionConditionFilter.ALL
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(
                                                        type = TransactionTypeFilter.EXPENSE,
                                                        condition = condition,
                                                    ),
                                                    "",
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            "payment-methods" -> if (snapshot.expenseDistribution.paymentMethods.isNotEmpty()) {
                                item(key = "widget_payment_methods") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        DistributionDashboardWidget(
                                            title = "Meios de pagamento",
                                            slices = snapshot.expenseDistribution.paymentMethods,
                                            labelMapper = ::paymentMethodWidgetLabelPtBr,
                                            hideValues = hideValues,
                                            onOpenTransactions = {
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(type = TransactionTypeFilter.EXPENSE),
                                                    "",
                                                )
                                            },
                                            onSliceClick = { key ->
                                                val method = TransactionPaymentMethodFilter.entries
                                                    .firstOrNull { it.apiValue == key }
                                                    ?: TransactionPaymentMethodFilter.ALL
                                                onOpenTransactionsFiltered(
                                                    TransactionSettlementFilter.ALL,
                                                    TransactionAdvancedFilters(
                                                        type = TransactionTypeFilter.EXPENSE,
                                                        paymentMethod = method,
                                                    ),
                                                    "",
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            "notes" -> if (bundle.recentNotes.isNotEmpty()) {
                                item(key = "widget_notes") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        NotesDashboardWidget(
                                            notes = bundle.recentNotes,
                                            onOpenNotes = onOpenNotes,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Customize widgets footer action
                    item(key = "customize_widgets_footer") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            OpenMonetisSecondaryButton(
                                text = "Personalizar widgets",
                                onClick = { showCustomizeSheet = true },
                                leadingIcon = Icons.Outlined.Tune,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeSheet && bundle != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            DashboardWidgetPreferencesSheet(
                current = bundle.widgetPreferences,
                isSaving = isSavingWidgetPrefs,
                onSave = { next ->
                    onSaveWidgetPreferences(next)
                    showCustomizeSheet = false
                },
                onReset = {
                    onResetWidgetPreferences()
                    showCustomizeSheet = false
                },
            )
        }
    }
}

@Composable
private fun DashboardPrimaryHeroCard(
    selectedPeriod: YearMonthPeriod,
    bundle: DashboardBundle?,
    userName: String?,
    userAvatarUrl: String?,
    hideValues: Boolean,
    isOffline: Boolean,
    pendingOutboxCount: Int,
    inboxPendingCount: Int,
    isLoading: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleHideValues: () -> Unit,
    onFlushOutbox: () -> Unit,
    onOpenProfileMenu: () -> Unit,
    onQuickCreateTransaction: (ComposerType) -> Unit,
    onQuickCreateNote: () -> Unit,
    onOpenIncomeTransactions: () -> Unit,
    onOpenExpenseTransactions: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberPrefersReducedMotion()

    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val maxVisualOffsetPx = with(density) { 26.dp.toPx() }
    val targetOffsetPx = (rawDragPx * 0.25f).coerceIn(-maxVisualOffsetPx, maxVisualOffsetPx)
    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetOffsetPx,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "heroSwipeFeedbackOffset",
    )

    val monthLabel = remember(selectedPeriod) {
        val monthOnly = selectedPeriod.fullLabelPtBr().substringBefore(" de ")
        val currentYear = YearMonthPeriod.current().year
        if (selectedPeriod.year == currentYear) monthOnly else "$monthOnly ${selectedPeriod.year}"
    }

    val cardHorizontalPadding = 16.dp
    val summaryCardShape = RoundedCornerShape(22.dp)
    // Match web .dashboard-hero-header: page ink, with a muted shade a bit darker than usual in light
    // mode to hold contrast over the brand wash.
    val onPrimary = colors.foreground
    val onPrimaryMuted = if (colors.isDark) colors.mutedForeground else colors.foreground.copy(alpha = 0.74f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .dashboardAtmosphereBackground()
            .pointerInput(selectedPeriod) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        rawDragPx += dragAmount
                    },
                    onDragCancel = {
                        rawDragPx = 0f
                    },
                    onDragEnd = {
                        val delta = rawDragPx
                        rawDragPx = 0f
                        when {
                            delta <= -swipeThresholdPx -> {
                                slideDirection = 1
                                onNextMonth()
                            }
                            delta >= swipeThresholdPx -> {
                                slideDirection = -1
                                onPreviousMonth()
                            }
                        }
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar inside Hero: Avatar (left) | Centered Month Navigator | Privacy + Sync (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                // Left: OpenMonetis dark logo mark (non-clickable)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    OpenMonetisLogoGlyph(
                        size = 30.dp,
                        tint = colors.foreground,
                    )
                }

                // Center: Month Navigator (strictly centered in the Hero bar)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = {
                            slideDirection = -1
                            onPreviousMonth()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Mês anterior",
                            tint = onPrimary,
                        )
                    }

                    if (reducedMotion) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = onPrimary,
                            maxLines = 1,
                        )
                    } else {
                        AnimatedContent(
                            targetState = monthLabel,
                            transitionSpec = {
                                (fadeIn(tween(OpenMonetisMotion.DurationFastMs)) +
                                    slideInHorizontally(tween(OpenMonetisMotion.DurationBaseMs)) {
                                        if (slideDirection >= 0) it / 3 else -it / 3
                                    }) togetherWith (fadeOut(tween(OpenMonetisMotion.DurationPressMs)) +
                                    slideOutHorizontally(tween(OpenMonetisMotion.DurationFastMs)) {
                                        if (slideDirection >= 0) -it / 3 else it / 3
                                    })
                            },
                            label = "heroMonthTitle",
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = onPrimary,
                                maxLines = 1,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            slideDirection = 1
                            onNextMonth()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Próximo mês",
                            tint = onPrimary,
                        )
                    }
                }

                // Right: Offline/Outbox badge + Privacy toggle (44dp touch target)
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (pendingOutboxCount > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(onPrimary.copy(alpha = 0.12f))
                                .clickable(onClick = onFlushOutbox)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = "Aguardando envio",
                                tint = onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "$pendingOutboxCount",
                                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                color = onPrimary,
                            )
                        }
                    } else if (isOffline) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(onPrimary.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = "Offline",
                                tint = onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(onPrimary.copy(alpha = 0.10f))
                            .clickable(onClick = onToggleHideValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (hideValues) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (hideValues) "Mostrar valores" else "Ocultar valores",
                            tint = onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Swipeable Hero body (Balance + Floating Quick Actions + Floating Income/Expense card over seamless fade)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                    // Clears the dither that ends the solid band of the atmosphere.
                    .padding(top = 12.dp)
                    .padding(horizontal = cardHorizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val snapshot = bundle?.snapshot

                // Centered Main Balance + Projected Pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Saldo em contas",
                        style = MaterialTheme.typography.labelLarge,
                        color = onPrimaryMuted,
                    )
                    if (snapshot != null) {
                        OpenMonetisMoneyText(
                            amount = snapshot.accounts.totalBalance,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = onPrimary,
                            hideValues = hideValues,
                            mutedDecimals = true,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(onPrimary.copy(alpha = 0.11f))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Projetado",
                                style = MaterialTheme.typography.labelMedium,
                                color = onPrimaryMuted,
                            )
                            OpenMonetisMoneyText(
                                amount = snapshot.metrics.projected.current,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = onPrimary,
                                hideValues = hideValues,
                                animateChanges = false,
                            )
                        }
                    } else if (isLoading) {
                        Text(
                            text = "R$ —",
                            style = MaterialTheme.typography.displaySmall.asTabularMono(),
                            color = onPrimaryMuted,
                        )
                    }
                }

                // 4 Floating Quick Action Tiles matching web DashboardQuickActions
                DashboardQuickActionsRow(
                    onQuickCreateTransaction = onQuickCreateTransaction,
                    onQuickCreateNote = onQuickCreateNote,
                )

                // Floating Summary Card: Income | Expenses melting cleanly into the page background
                if (snapshot != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .shadow(
                                elevation = if (colors.isDark) 0.dp else 10.dp,
                                shape = summaryCardShape,
                                ambientColor = colors.brandStrong.copy(alpha = 0.12f),
                                spotColor = Color.Black.copy(alpha = 0.08f),
                            )
                            .clip(summaryCardShape)
                            .background(colors.card)
                            .border(
                                width = 1.dp,
                                color = if (colors.isDark) colors.border else Color.White.copy(alpha = 0.72f),
                                shape = summaryCardShape,
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroSummaryMetricHalf(
                            title = "Receitas",
                            amount = snapshot.metrics.income.current,
                            confirmed = snapshot.paymentStatus.income.confirmed,
                            total = snapshot.paymentStatus.income.total,
                            accent = colors.success,
                            icon = LucideIcons.ArrowDownLeft,
                            hideValues = hideValues,
                            settledLabel = "recebido",
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenIncomeTransactions),
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(colors.border),
                        )
                        HeroSummaryMetricHalf(
                            title = "Despesas",
                            amount = snapshot.metrics.expenses.current,
                            confirmed = snapshot.paymentStatus.expenses.confirmed,
                            total = snapshot.paymentStatus.expenses.total,
                            accent = colors.destructive,
                            icon = LucideIcons.ArrowUpRight,
                            hideValues = hideValues,
                            settledLabel = "pago",
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenExpenseTransactions),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryMetricHalf(
    title: String,
    amount: Double,
    confirmed: Double,
    total: Double,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hideValues: Boolean,
    settledLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val ratio = if (total > 0.0) (confirmed / total).toFloat().coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedForeground,
                maxLines = 1,
            )
        }

        OpenMonetisMoneyText(
            amount = amount,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.foreground,
            hideValues = hideValues,
            animateChanges = false,
        )

        OpenMonetisTickProgressBar(
            progress = ratio,
            fillColor = accent,
            height = 10.dp,
            tickWidth = 3.dp,
            tickGap = 2.dp,
        )

        // Names what the meter measures: the confirmed share of the month's total.
        Text(
            text = if (total > 0.0) "${(ratio * 100).roundToInt()}% $settledLabel" else "Nada previsto",
            style = MaterialTheme.typography.labelSmall.asTabularMono(),
            color = colors.mutedForeground,
            maxLines = 1,
        )
    }
}

@Composable
private fun DashboardQuickActionsRow(
    onQuickCreateTransaction: (ComposerType) -> Unit,
    onQuickCreateNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DashboardQuickActionTile(
            label = "Receita",
            icon = LucideIcons.ArrowDownLeft,
            iconTint = colors.success,
            onClick = { onQuickCreateTransaction(ComposerType.INCOME) },
            modifier = Modifier.weight(1f),
        )
        DashboardQuickActionTile(
            label = "Despesa",
            icon = LucideIcons.ArrowUpRight,
            iconTint = colors.destructive,
            onClick = { onQuickCreateTransaction(ComposerType.EXPENSE) },
            modifier = Modifier.weight(1f),
        )
        DashboardQuickActionTile(
            label = "Transferir",
            icon = LucideIcons.ArrowLeftRight,
            iconTint = colors.info,
            onClick = { onQuickCreateTransaction(ComposerType.TRANSFER) },
            modifier = Modifier.weight(1f),
        )
        DashboardQuickActionTile(
            label = "Anotação",
            icon = LucideIcons.NotebookPen,
            iconTint = colors.warning,
            onClick = onQuickCreateNote,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DashboardQuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "quickActionTileScale",
    )
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (colors.isDark) 0.dp else 8.dp,
                shape = shape,
                ambientColor = colors.brandStrong.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(shape)
            .background(colors.card)
            .border(
                width = 1.dp,
                color = if (colors.isDark) colors.border else Color.White.copy(alpha = 0.72f),
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    onClick()
                },
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = if (colors.isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-3).dp)
                        .clip(CircleShape)
                        .background(colors.brand)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.asTabularMono().copy(
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.brandForeground,
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AttentionItemRow(
    item: DashboardAttentionItem,
    hideValues: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    // A budget past its limit is already overspent: show it as urgent, not as a mild warning.
    val isBudgetOverLimit = item.kind == "budget" && (item.usagePercentage ?: 0.0) >= 100.0
    val accent = when {
        item.severity == "urgent" || isBudgetOverLimit -> colors.destructive
        item.severity == "warning" -> colors.warning
        else -> colors.info
    }
    val icon = when (item.kind) {
        "inbox" -> Icons.Outlined.Inbox
        "invoice" -> Icons.Outlined.CreditCard
        "bill" -> Icons.AutoMirrored.Outlined.ReceiptLong
        "budget" -> Icons.Outlined.PieChart
        else -> Icons.Outlined.NotificationsActive
    }
    val title = when (item.kind) {
        "inbox" -> {
            val c = item.count ?: 1
            if (c == 1) "1 captura na Caixa de entrada" else "$c capturas na Caixa de entrada"
        }
        else -> item.title ?: "Pendência"
    }
    val subtitle = when {
        item.kind == "inbox" -> "Toque para revisar"
        item.kind == "budget" && item.usagePercentage != null ->
            "${item.usagePercentage!!.toInt()}% do orçamento"
        item.daysUntilDue != null -> when {
            item.daysUntilDue!! < 0 -> "Venceu há ${-item.daysUntilDue!!} dia(s)"
            item.daysUntilDue == 0 -> "Vence hoje"
            item.daysUntilDue == 1 -> "Vence amanhã"
            else -> "Vence em ${item.daysUntilDue} dias"
        }
        item.dueDate != null -> MoneyFormatter.formatCompactDatePtBr(item.dueDate!!)
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                top = if (isFirst) 2.dp else 10.dp,
                bottom = if (isLast) 2.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!item.logo.isNullOrBlank()) {
            OpenMonetisBrandLogo(
                logo = item.logo,
                fallbackIcon = icon,
                size = 40.dp,
                cornerRadius = 20.dp,
                fallbackTint = accent,
                fallbackBackground = accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                showBorder = false,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
        if (item.amount != null && item.amount!! > 0) {
            OpenMonetisMoneyText(
                amount = item.amount!!,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                hideValues = hideValues,
                animateChanges = false,
            )
        }
        // Every row opens its detail, so every row shows the affordance (not only the ones without an amount).
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CategoryExpenseBarRow(
    category: DashboardCategoryExpense,
    barColor: Color,
    hideValues: Boolean,
    onClick: () -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val fraction = (category.percentage / 100.0).toFloat().coerceIn(0.03f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category.categoryName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            OpenMonetisMoneyText(
                amount = category.amount,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                hideValues = hideValues,
                animateChanges = false,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OpenMonetisTickProgressBar(
                progress = fraction,
                fillColor = barColor,
                height = 10.dp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${category.percentage.toInt()}%",
                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                color = colors.mutedForeground,
            )
        }
    }
}
