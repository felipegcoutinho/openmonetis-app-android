package com.openmonetis.feature.home

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.DockNavItem
import com.openmonetis.core.designsystem.components.rememberConfirmHaptic
import com.openmonetis.core.designsystem.components.LocalEstablishmentLogoLoader
import com.openmonetis.core.designsystem.components.LocalInstanceBaseUrl
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisFloatingBottomBar
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.feature.home.composer.TransactionComposerScreen
import com.openmonetis.feature.home.composer.TransactionComposerViewModel
import com.openmonetis.feature.home.notes.NoteEditorSheetContent
import com.openmonetis.feature.home.notes.NotesScreen
import com.openmonetis.feature.home.notes.NotesViewModel
import com.openmonetis.feature.home.organization.AttachmentsScreen
import com.openmonetis.feature.home.organization.AttachmentsViewModel
import com.openmonetis.feature.home.organization.CategoriesScreen
import com.openmonetis.feature.home.organization.CategoriesViewModel
import com.openmonetis.feature.home.organization.PeopleScreen
import com.openmonetis.feature.home.organization.PeopleViewModel
import com.openmonetis.feature.home.organization.TagsScreen
import com.openmonetis.feature.home.organization.TagsViewModel
import com.openmonetis.feature.home.planning.BudgetsScreen
import com.openmonetis.feature.home.planning.BudgetsViewModel
import com.openmonetis.feature.home.planning.DebtsScreen
import com.openmonetis.feature.home.planning.DebtsViewModel
import com.openmonetis.feature.home.planning.GoalsScreen
import com.openmonetis.feature.home.planning.GoalsViewModel
import com.openmonetis.feature.home.reports.CategoryTrendsReportScreen
import com.openmonetis.feature.home.reports.CategoryTrendsReportViewModel
import com.openmonetis.feature.home.reports.CommitmentsReportScreen
import com.openmonetis.feature.home.reports.CommitmentsReportViewModel
import com.openmonetis.feature.home.reports.InstallmentsReportScreen
import com.openmonetis.feature.home.reports.InstallmentsReportViewModel
import com.openmonetis.feature.home.reports.RecurringTransactionsReportScreen
import com.openmonetis.feature.home.reports.RecurringTransactionsReportViewModel
import com.openmonetis.feature.home.sheets.TransactionDetailSheetContent
import com.openmonetis.feature.home.tabs.DashboardTab
import com.openmonetis.feature.home.tabs.InboxTab
import com.openmonetis.feature.home.tabs.MenuTab
import com.openmonetis.feature.home.tabs.TransactionsTab
import com.openmonetis.feature.home.tabs.WalletTab
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    viewModel: MainShellViewModel,
    pendingSharedUris: List<Uri> = emptyList(),
    onSharedUrisConsumed: () -> Unit = {},
    pendingOpenTab: String? = null,
    onOpenTabConsumed: () -> Unit = {},
    pendingOpenNewTransaction: Boolean = false,
    onOpenNewTransactionConsumed: () -> Unit = {},
    onOpenCompanionSettings: () -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenTags: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onOpenAttachments: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSessionExpired: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val composerViewModel: TransactionComposerViewModel = koinViewModel()
    val colors = OpenMonetisTheme.colors
    val density = LocalDensity.current
    val reducedMotion = com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion()
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    var isComposerOpen by remember { mutableStateOf(false) }
    var isNewNoteSheetOpen by remember { mutableStateOf(false) }
    var pendingOpenWalletCreator by remember { mutableStateOf(false) }
    var showShortcutPickerSheet by remember { mutableStateOf(false) }
    var isDockVisible by remember { mutableStateOf(true) }
    var isDashboardScrolled by remember { mutableStateOf(false) }
    var areDashboardQuickActionsScrolledAway by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.selectedTab) {
        isDockVisible = true
        if (uiState.selectedTab != MainTab.DASHBOARD) {
            isDashboardScrolled = false
        }
    }

    val scrollThresholdPx = with(density) { 16.dp.toPx() }
    val dockScrollConnection = remember(scrollThresholdPx) {
        var accumulatedDy = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (abs(dy) < 0.5f) return Offset.Zero
                // Reset accumulator when user reverses scroll direction
                if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                    accumulatedDy = 0f
                }
                accumulatedDy += dy
                // Finger drags up (dy < 0, scrolling down content) -> hide dock
                if (accumulatedDy <= -scrollThresholdPx && isDockVisible) {
                    isDockVisible = false
                    accumulatedDy = 0f
                } else if (accumulatedDy >= scrollThresholdPx && !isDockVisible) {
                    // Finger drags down (dy > 0, scrolling back up) -> show dock
                    isDockVisible = true
                    accumulatedDy = 0f
                }
                return Offset.Zero
            }
        }
    }

    val dockVisibilityProgress by animateFloatAsState(
        targetValue = if (isDockVisible) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "floatingDockScrollVisibility",
    )

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                MainShellEvent.SessionExpired -> onSessionExpired()
                MainShellEvent.SignedOut -> onSignedOut()
            }
        }
    }

    LaunchedEffect(pendingSharedUris) {
        if (pendingSharedUris.isNotEmpty()) {
            composerViewModel.initialize(
                period = uiState.selectedPeriod,
                sharedUris = pendingSharedUris,
            )
            isComposerOpen = true
            onSharedUrisConsumed()
        }
    }

    LaunchedEffect(pendingOpenTab) {
        if (!pendingOpenTab.isNullOrBlank()) {
            when (pendingOpenTab.lowercase()) {
                "inbox" -> viewModel.selectTab(MainTab.INBOX)
                "wallet" -> viewModel.selectTab(MainTab.WALLET)
                "transactions" -> viewModel.selectTab(MainTab.TRANSACTIONS)
                "menu" -> viewModel.selectTab(MainTab.MENU)
                else -> viewModel.selectTab(MainTab.DASHBOARD)
            }
            onOpenTabConsumed()
        }
    }

    LaunchedEffect(pendingOpenNewTransaction) {
        if (pendingOpenNewTransaction) {
            composerViewModel.initialize(period = uiState.selectedPeriod)
            isComposerOpen = true
            onOpenNewTransactionConsumed()
        }
    }

    val confirmHaptic = rememberConfirmHaptic()
    LaunchedEffect(uiState.successFeedbackTick) {
        if (uiState.successFeedbackTick > 0) confirmHaptic()
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val message = uiState.feedbackMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedbackMessage()
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabBottomPadding by animateDpAsState(
        targetValue = if (isDockVisible) navBottom + 80.dp else navBottom + 20.dp,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "fabScrollBottomPadding",
    )
    // Lists end above the floating "+" (dock 80dp + FAB 56dp + 16dp breathing room), so it never
    // covers the last row's amount.
    val contentPadding = PaddingValues(
        top = statusTop + 76.dp,
        start = 16.dp,
        end = 16.dp,
        bottom = navBottom + 152.dp,
    )

    BackHandler(enabled = !isComposerOpen && uiState.selectedTab != MainTab.DASHBOARD) {
        viewModel.navigateBackFromTab()
    }

    val isCurrentTabOffline = when (uiState.selectedTab) {
        MainTab.DASHBOARD -> uiState.isDashboardOffline
        MainTab.INBOX -> uiState.isInboxOffline
        MainTab.TRANSACTIONS -> uiState.isTransactionsOffline
        MainTab.WALLET -> uiState.isWalletOffline
        else -> false
    }

    val showNewTransactionFab = when (uiState.selectedTab) {
        MainTab.DASHBOARD -> areDashboardQuickActionsScrolledAway
        MainTab.TRANSACTIONS, MainTab.WALLET -> true
        else -> false
    }

    val topBarTitle = when (uiState.selectedTab) {
        MainTab.DASHBOARD -> "Início"
        MainTab.INBOX -> "Caixa de entrada"
        MainTab.TRANSACTIONS -> "Lançamentos"
        MainTab.WALLET -> "Carteira"
        MainTab.MENU -> "Menu"
        MainTab.PEOPLE -> "Pessoas"
        MainTab.CATEGORIES -> "Categorias"
        MainTab.TAGS -> "Etiquetas"
        MainTab.NOTES -> "Notas e tarefas"
        MainTab.ATTACHMENTS -> "Anexos"
        MainTab.BUDGETS -> "Orçamentos"
        MainTab.GOALS -> "Metas"
        MainTab.DEBTS -> "Dívidas"
        MainTab.INSTALLMENTS_REPORT -> "Despesas parceladas"
        MainTab.RECURRING_REPORT -> "Despesas recorrentes"
        MainTab.COMMITMENTS_REPORT -> "Compromissos futuros"
        MainTab.CATEGORY_TRENDS_REPORT -> "Evolução por categoria"
    }

    val activeShortcutOption = remember(uiState.mobileShortcut) {
        DockShortcutChoice.fromApiValue(uiState.mobileShortcut)
    }

    val currentUserName = uiState.sessionSnapshot.session?.user?.name
    val currentUserAvatarUrl = uiState.sessionSnapshot.session?.user?.image

    val dockItems = remember(uiState.inboxPendingCount, activeShortcutOption, currentUserName, currentUserAvatarUrl) {
        listOf(
            DockNavItem(
                route = DockSlot.DASHBOARD,
                label = "Início",
                icon = LucideIcons.Home,
                selectedIcon = LucideIcons.Home,
            ),
            DockNavItem(
                route = DockSlot.TRANSACTIONS,
                label = "Lançamentos",
                icon = LucideIcons.ArrowLeftRight,
                selectedIcon = LucideIcons.ArrowLeftRight,
            ),
            DockNavItem(
                route = DockSlot.SHORTCUT,
                label = activeShortcutOption.dockLabel,
                icon = activeShortcutOption.icon,
                selectedIcon = activeShortcutOption.selectedIcon,
                badgeCount = if (activeShortcutOption == DockShortcutChoice.INBOX) uiState.inboxPendingCount else 0,
                isEditableShortcut = true,
                onLongPress = { showShortcutPickerSheet = true },
            ),
            DockNavItem(
                route = DockSlot.WALLET,
                label = "Carteira",
                icon = LucideIcons.Wallet,
                selectedIcon = LucideIcons.Wallet,
            ),
            DockNavItem(
                route = DockSlot.MENU,
                label = "Menu",
                icon = Icons.Outlined.GridView,
                selectedIcon = Icons.Rounded.GridView,
                avatarName = currentUserName?.takeIf { it.isNotBlank() } ?: "Perfil",
                avatarUrl = currentUserAvatarUrl,
            ),
        )
    }

    val dockSlots = remember { DockSlot.entries }
    fun dockSlotForTab(tab: MainTab): DockSlot = when (tab) {
        MainTab.DASHBOARD -> DockSlot.DASHBOARD
        MainTab.TRANSACTIONS -> DockSlot.TRANSACTIONS
        MainTab.WALLET -> DockSlot.WALLET
        MainTab.MENU -> DockSlot.MENU
        MainTab.INBOX -> if (activeShortcutOption == DockShortcutChoice.INBOX) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.PEOPLE -> if (activeShortcutOption == DockShortcutChoice.PEOPLE) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.CATEGORIES -> if (activeShortcutOption == DockShortcutChoice.CATEGORIES) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.NOTES -> if (activeShortcutOption == DockShortcutChoice.NOTES) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.ATTACHMENTS -> if (activeShortcutOption == DockShortcutChoice.ATTACHMENTS) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.BUDGETS -> if (activeShortcutOption == DockShortcutChoice.BUDGETS) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.GOALS -> if (activeShortcutOption == DockShortcutChoice.GOALS) DockSlot.SHORTCUT else DockSlot.MENU
        MainTab.TAGS,
        MainTab.DEBTS,
        MainTab.INSTALLMENTS_REPORT,
        MainTab.RECURRING_REPORT,
        MainTab.COMMITMENTS_REPORT,
        MainTab.CATEGORY_TRENDS_REPORT,
        -> DockSlot.MENU
    }

    val selectedDockSlot = dockSlotForTab(uiState.selectedTab)

    fun selectDockSlot(slot: DockSlot) {
        isDockVisible = true
        when (slot) {
            DockSlot.DASHBOARD -> viewModel.selectTab(MainTab.DASHBOARD)
            DockSlot.TRANSACTIONS -> viewModel.selectTab(MainTab.TRANSACTIONS)
            DockSlot.WALLET -> viewModel.selectTab(MainTab.WALLET)
            DockSlot.MENU -> viewModel.selectTab(MainTab.MENU)
            DockSlot.SHORTCUT -> {
                when (activeShortcutOption) {
                    DockShortcutChoice.INBOX -> viewModel.selectTab(MainTab.INBOX)
                    DockShortcutChoice.ACCOUNTS -> viewModel.openWalletSection(WalletSection.ACCOUNTS)
                    DockShortcutChoice.CARDS -> viewModel.openWalletSection(WalletSection.CARDS)
                    DockShortcutChoice.BUDGETS -> viewModel.selectTab(MainTab.BUDGETS)
                    DockShortcutChoice.GOALS -> viewModel.selectTab(MainTab.GOALS)
                    DockShortcutChoice.PEOPLE -> viewModel.selectTab(MainTab.PEOPLE)
                    DockShortcutChoice.CATEGORIES -> viewModel.selectTab(MainTab.CATEGORIES)
                    DockShortcutChoice.NOTES -> viewModel.selectTab(MainTab.NOTES)
                    DockShortcutChoice.ATTACHMENTS -> viewModel.selectTab(MainTab.ATTACHMENTS)
                }
            }
        }
    }

    val keepAliveTabs = remember {
        setOf(MainTab.DASHBOARD, MainTab.TRANSACTIONS, MainTab.INBOX, MainTab.WALLET, MainTab.MENU)
    }
    var visitedKeepAliveTabs by remember { mutableStateOf(setOf(MainTab.DASHBOARD)) }
    var lastDockSlotOrdinal by remember { mutableIntStateOf(selectedDockSlot.ordinal) }
    var movingForward by remember { mutableStateOf(true) }

    if (uiState.selectedTab in keepAliveTabs && uiState.selectedTab !in visitedKeepAliveTabs) {
        visitedKeepAliveTabs = visitedKeepAliveTabs + uiState.selectedTab
    }
    if (selectedDockSlot.ordinal != lastDockSlotOrdinal) {
        movingForward = selectedDockSlot.ordinal > lastDockSlotOrdinal
        lastDockSlotOrdinal = selectedDockSlot.ordinal
    }

    val useMainHazeSource = !uiState.selectedTab.isOrganizationDestination

    CompositionLocalProvider(
        LocalInstanceBaseUrl provides uiState.sessionSnapshot.instanceConfig?.baseUrl,
        LocalEstablishmentLogoLoader provides viewModel::lookupEstablishmentLogo,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(dockScrollConnection)
                    .then(if (useMainHazeSource) Modifier.hazeSource(hazeState) else Modifier),
            ) {
                // Keep-alive primary dock tabs: composed ONCE on first visit, then preserved in memory
                // so switching tabs is a pure GPU graphicsLayer slide+fade with zero cold-composition stalls.
                visitedKeepAliveTabs.forEach { tab ->
                    key(tab) {
                        KeepAliveTabSlot(
                            isActive = uiState.selectedTab == tab,
                            movingForward = movingForward,
                            reducedMotion = reducedMotion,
                            animateOnFirstMount = tab != MainTab.DASHBOARD,
                        ) {
                            when (tab) {
                                MainTab.DASHBOARD -> DashboardTab(
                                    bundle = uiState.dashboard,
                                    selectedPeriod = uiState.selectedPeriod,
                                    userName = uiState.sessionSnapshot.session?.user?.name,
                                    userAvatarUrl = uiState.sessionSnapshot.session?.user?.image,
                                    isOffline = uiState.isDashboardOffline,
                                    pendingOutboxCount = uiState.pendingOutbox.size,
                                    inboxPendingCount = uiState.inboxPendingCount,
                                    isLoading = uiState.isDashboardLoading,
                                    isSavingWidgetPrefs = uiState.isSavingWidgetPrefs,
                                    errorMessage = uiState.dashboardError,
                                    hideValues = uiState.hideValues,
                                    bottomPadding = navBottom + 152.dp,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onToggleHideValues = viewModel::toggleHideValues,
                                    onFlushOutbox = viewModel::flushOutboxNow,
                                    onRefresh = { viewModel.loadDashboard() },
                                    onNavigateToTab = viewModel::selectTab,
                                    onQuickCreateTransaction = { type ->
                                        composerViewModel.initialize(
                                            period = uiState.selectedPeriod,
                                            initialType = type,
                                        )
                                        isComposerOpen = true
                                    },
                                    onOpenWalletSection = viewModel::openWalletSection,
                                    onOpenAccountDetail = viewModel::openAccountDetail,
                                    onOpenCardDetail = viewModel::openCardDetail,
                                    onOpenBillDetail = viewModel::openDashboardBill,
                                    onOpenPersonDetail = viewModel::openPersonDetail,
                                    onOpenCategoryDetail = viewModel::openCategoryDetail,
                                    onOpenTransactionsFiltered = viewModel::openTransactionsWithFilters,
                                    onOpenNotes = { viewModel.selectTab(MainTab.NOTES) },
                                    onQuickCreateNote = { isNewNoteSheetOpen = true },
                                    onAttentionItemClick = viewModel::openAttentionItem,
                                    onSaveWidgetPreferences = viewModel::saveDashboardWidgetPreferences,
                                    onResetWidgetPreferences = viewModel::resetDashboardWidgetPreferences,
                                    onTopScrolledChanged = { isDashboardScrolled = it },
                                    onQuickActionsScrolledAway = { areDashboardQuickActionsScrolledAway = it },
                                )

                                MainTab.INBOX -> InboxTab(
                                    page = uiState.inboxPage,
                                    statusFilter = uiState.inboxStatusFilter,
                                    accounts = uiState.wallet?.accounts.orEmpty(),
                                    cards = uiState.wallet?.cards.orEmpty(),
                                    ruleSuggestions = uiState.inboxRuleSuggestions,
                                    peopleByRuleId = uiState.inboxPeopleByRuleId,
                                    isLoading = uiState.isInboxLoading,
                                    isBatchSubmitting = uiState.isBatchSubmitting,
                                    errorMessage = uiState.inboxError,
                                    hideValues = uiState.hideValues,
                                    detail = uiState.inboxDetail,
                                    contentPadding = contentPadding,
                                    onSelectFilter = viewModel::selectInboxStatusFilter,
                                    onRefresh = { viewModel.loadInbox() },
                                    onOpenDetail = viewModel::openInboxDetail,
                                    onDismissDetail = viewModel::dismissInboxDetail,
                                    onReconcile = viewModel::reconcileInboxItem,
                                    onConfirmAsNewTransaction = { inboxItem, ruleSuggestion ->
                                        composerViewModel.initialize(
                                            period = uiState.selectedPeriod,
                                            inboxItem = inboxItem,
                                            inboxRuleSuggestion = ruleSuggestion,
                                            accounts = uiState.wallet?.accounts.orEmpty(),
                                            cards = uiState.wallet?.cards.orEmpty(),
                                        )
                                        isComposerOpen = true
                                    },
                                    onDiscard = viewModel::discardInboxItem,
                                    onDiscardBatch = viewModel::discardInboxItemsBatch,
                                    onRestore = viewModel::restoreInboxItem,
                                )

                                MainTab.TRANSACTIONS -> TransactionsTab(
                                    periodLabel = uiState.selectedPeriod.fullLabelPtBr(),
                                    items = uiState.transactions,
                                    query = uiState.transactionsQuery,
                                    filter = uiState.transactionsFilter,
                                    advancedFilters = uiState.transactionsAdvancedFilters,
                                    isLoading = uiState.isTransactionsLoading,
                                    isBatchSubmitting = uiState.isBatchSubmitting,
                                    errorMessage = uiState.transactionsError,
                                    hideValues = uiState.hideValues,
                                    settlingTransactionId = uiState.settlingTransactionId,
                                    contentPadding = contentPadding,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onQueryChanged = viewModel::onTransactionsQueryChanged,
                                    onSelectFilter = viewModel::selectTransactionFilter,
                                    onUpdateAdvancedFilters = viewModel::updateTransactionAdvancedFilters,
                                    onClearAllFilters = viewModel::clearAllTransactionFilters,
                                    onRefresh = { viewModel.loadTransactions() },
                                    onToggleSettlement = viewModel::toggleSettlement,
                                    onSettleBatch = viewModel::settleTransactionsBatch,
                                    onOpenDetail = viewModel::openTransactionDetail,
                                )

                                MainTab.WALLET -> WalletTab(
                                    selectedPeriod = uiState.selectedPeriod,
                                    periodLabel = uiState.selectedPeriod.fullLabelPtBr(),
                                    bundle = uiState.wallet,
                                    section = uiState.walletSection,
                                    activePeople = uiState.activePeople,
                                    isLoading = uiState.isWalletLoading,
                                    errorMessage = uiState.walletError,
                                    hideValues = uiState.hideValues,
                                    activeCarouselCardId = uiState.activeCarouselCardId,
                                    activeCarouselCardItems = uiState.activeCarouselCardItems,
                                    isActiveCarouselCardLoading = uiState.isActiveCarouselCardLoading,
                                    activeWalletAccountId = uiState.activeWalletAccountId,
                                    activeWalletAccountItems = uiState.activeWalletAccountItems,
                                    isActiveWalletAccountLoading = uiState.isActiveWalletAccountLoading,
                                    drilldown = uiState.drilldownStatement,
                                    contentPadding = contentPadding,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSelectSection = viewModel::selectWalletSection,
                                    onSelectCarouselCard = { cardId -> viewModel.selectCarouselCard(cardId) },
                                    onSelectWalletAccount = { accountId -> viewModel.selectWalletAccount(accountId) },
                                    onQuickCreateCardExpense = { card ->
                                        composerViewModel.initialize(
                                            period = uiState.selectedPeriod,
                                            initialType = com.openmonetis.feature.home.composer.ComposerType.EXPENSE,
                                            initialCardId = card.id,
                                        )
                                        isComposerOpen = true
                                    },
                                    onQuickCreateAccountTransaction = { account ->
                                        composerViewModel.initialize(
                                            period = uiState.selectedPeriod,
                                            initialType = com.openmonetis.feature.home.composer.ComposerType.EXPENSE,
                                            initialAccountId = account.id,
                                        )
                                        isComposerOpen = true
                                    },
                                    openCreatorRequest = pendingOpenWalletCreator,
                                    onCreatorRequestConsumed = { pendingOpenWalletCreator = false },
                                    focusAccountId = uiState.pendingWalletFocusAccountId,
                                    onFocusAccountConsumed = viewModel::consumePendingWalletFocusAccountId,
                                    focusCardId = uiState.pendingWalletFocusCardId,
                                    onFocusCardConsumed = viewModel::consumePendingWalletFocusCardId,
                                    onRefresh = { viewModel.loadWallet() },
                                    onAccountClick = { viewModel.openAccountStatement(it.id, it.name) },
                                    onCardClick = { viewModel.openCardInvoiceItems(it.id, it.name) },
                                    onDismissDrilldown = viewModel::dismissDrilldownStatement,
                                    onTransactionClick = viewModel::openTransactionDetail,
                                    settlingTransactionId = uiState.settlingTransactionId,
                                    onToggleSettlement = viewModel::toggleSettlement,
                                    onPayInvoice = viewModel::payCurrentInvoice,
                                    onUndoInvoicePayment = viewModel::undoCurrentInvoicePayment,
                                    onReopenInvoice = viewModel::reopenCurrentInvoice,
                                    isSubmittingWalletEntity = uiState.isSubmittingWalletEntity,
                                    walletEditorError = uiState.walletEditorError,
                                    onClearWalletEditorError = viewModel::clearWalletEditorError,
                                    onSaveAccount = viewModel::saveAccount,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onSaveCard = viewModel::saveCard,
                                    onDeleteCard = viewModel::deleteCard,
                                    onRequestActivePeople = viewModel::ensureActivePeopleLoaded,
                                    onPreviewAccountBalanceAdjustment = viewModel::previewAccountBalanceAdjustment,
                                    onAddAccountYield = viewModel::addAccountYield,
                                    onAdjustAccountBalance = viewModel::adjustAccountBalance,
                                    onAdjustCardInvoice = viewModel::adjustCardInvoice,
                                    onUpdateCardInvoiceDates = viewModel::updateCardInvoiceDates,
                                )

                                MainTab.MENU -> MenuTab(
                                    snapshot = uiState.sessionSnapshot,
                                    inboxPendingCount = uiState.inboxPendingCount,
                                    contentPadding = contentPadding,
                                    onNavigateToTab = viewModel::selectTab,
                                    onOpenWalletSection = viewModel::openWalletSection,
                                    dockShortcut = activeShortcutOption.apiValue,
                                    onOpenBudgets = { viewModel.selectTab(MainTab.BUDGETS) },
                                    onOpenGoals = { viewModel.selectTab(MainTab.GOALS) },
                                    onOpenDebts = { viewModel.selectTab(MainTab.DEBTS) },
                                    onOpenInstallmentsReport = { viewModel.selectTab(MainTab.INSTALLMENTS_REPORT) },
                                    onOpenRecurringReport = { viewModel.selectTab(MainTab.RECURRING_REPORT) },
                                    onOpenCommitmentsReport = { viewModel.selectTab(MainTab.COMMITMENTS_REPORT) },
                                    onOpenCategoryTrendsReport = { viewModel.selectTab(MainTab.CATEGORY_TRENDS_REPORT) },
                                    onOpenPeople = { viewModel.selectTab(MainTab.PEOPLE) },
                                    onOpenCategories = { viewModel.selectTab(MainTab.CATEGORIES) },
                                    onOpenTags = { viewModel.selectTab(MainTab.TAGS) },
                                    onOpenNotes = { viewModel.selectTab(MainTab.NOTES) },
                                    onOpenAttachments = { viewModel.selectTab(MainTab.ATTACHMENTS) },
                                    onOpenCompanion = onOpenCompanionSettings,
                                    onOpenSettings = onOpenSettings,
                                )

                                else -> Unit
                            }
                        }
                    }
                }

                // Secondary destinations (Organization / Planning / Notes) mounted on demand
                if (uiState.selectedTab !in keepAliveTabs) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            fadeIn(tween(OpenMonetisMotion.DurationFastMs)) togetherWith
                                fadeOut(tween(OpenMonetisMotion.DurationPressMs))
                        },
                        label = "secondaryTabTransition",
                        // The main haze source is off on these destinations, so they feed the dock's
                        // blur themselves; otherwise the content scrolling under the dock stays sharp.
                        modifier = Modifier
                            .zIndex(2f)
                            .hazeSource(hazeState),
                    ) { tab ->
                        when (tab) {
                            MainTab.PEOPLE -> {
                                val peopleVm: PeopleViewModel = koinViewModel()
                                PeopleScreen(
                                    viewModel = peopleVm,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.PEOPLE,
                                    focusPersonId = uiState.pendingFocusPersonId,
                                    focusPeriod = uiState.selectedPeriod,
                                    onFocusPersonConsumed = viewModel::consumePendingFocusPersonId,
                                )
                            }

                            MainTab.CATEGORIES -> {
                                val categoriesVm: CategoriesViewModel = koinViewModel()
                                CategoriesScreen(
                                    viewModel = categoriesVm,
                                    onBack = viewModel::navigateBackFromTab,
                                    onTransactionClick = viewModel::openTransactionDetail,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.CATEGORIES,
                                    focusCategoryId = uiState.pendingFocusCategoryId,
                                    focusCategoryType = uiState.pendingFocusCategoryType,
                                    focusPeriod = uiState.selectedPeriod,
                                    onFocusCategoryConsumed = viewModel::consumePendingFocusCategory,
                                )
                            }

                            MainTab.TAGS -> {
                                val tagsVm: TagsViewModel = koinViewModel()
                                TagsScreen(
                                    viewModel = tagsVm,
                                    onBack = viewModel::navigateBackFromTab,
                                    onTransactionClick = viewModel::openTransactionDetail,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = true,
                                )
                            }

                            MainTab.NOTES -> {
                                val notesVm: NotesViewModel = koinViewModel()
                                NotesScreen(
                                    viewModel = notesVm,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.NOTES,
                                )
                            }

                            MainTab.ATTACHMENTS -> {
                                val attachmentsVm: AttachmentsViewModel = koinViewModel()
                                AttachmentsScreen(
                                    viewModel = attachmentsVm,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.ATTACHMENTS,
                                )
                            }

                            MainTab.BUDGETS -> {
                                val budgetsVm: BudgetsViewModel = koinViewModel()
                                BudgetsScreen(
                                    viewModel = budgetsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.BUDGETS,
                                )
                            }

                            MainTab.GOALS -> {
                                val goalsVm: GoalsViewModel = koinViewModel()
                                GoalsScreen(
                                    viewModel = goalsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = activeShortcutOption != DockShortcutChoice.GOALS,
                                )
                            }

                            MainTab.DEBTS -> {
                                val debtsVm: DebtsViewModel = koinViewModel()
                                DebtsScreen(
                                    viewModel = debtsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                    showBackButton = true,
                                )
                            }

                            MainTab.INSTALLMENTS_REPORT -> {
                                val installmentsVm: InstallmentsReportViewModel = koinViewModel()
                                InstallmentsReportScreen(
                                    viewModel = installmentsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                )
                            }

                            MainTab.RECURRING_REPORT -> {
                                val recurringVm: RecurringTransactionsReportViewModel = koinViewModel()
                                RecurringTransactionsReportScreen(
                                    viewModel = recurringVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                )
                            }

                            MainTab.COMMITMENTS_REPORT -> {
                                val commitmentsVm: CommitmentsReportViewModel = koinViewModel()
                                CommitmentsReportScreen(
                                    viewModel = commitmentsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    extraBottomPadding = 84.dp,
                                )
                            }

                            MainTab.CATEGORY_TRENDS_REPORT -> {
                                val trendsVm: CategoryTrendsReportViewModel = koinViewModel()
                                CategoryTrendsReportScreen(
                                    viewModel = trendsVm,
                                    hideValues = uiState.hideValues,
                                    onBack = viewModel::navigateBackFromTab,
                                    onOpenCategory = viewModel::openCategoryDetail,
                                    extraBottomPadding = 84.dp,
                                )
                            }

                            else -> Unit
                        }
                    }
                }
            }

            // Progressive top status-bar optical blur (no hard edge, no white tint — feathers 100% -> 0%)
            val showDashboardStatusBlur = uiState.selectedTab == MainTab.DASHBOARD && isDashboardScrolled
            AnimatedVisibility(
                visible = showDashboardStatusBlur,
                enter = fadeIn(tween(OpenMonetisMotion.DurationFastMs)),
                exit = fadeOut(tween(OpenMonetisMotion.DurationPressMs)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val statusBlurStyle = remember(colors.background) {
                    HazeStyle(
                        backgroundColor = colors.background,
                        tint = HazeTint(Color.Transparent),
                        blurRadius = 22.dp,
                    )
                }
                val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.hazeEffect(state = hazeState, style = statusBlurStyle) {
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = 1f,
                            endIntensity = 0f,
                        )
                    }
                } else {
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = 0.72f),
                            1.0f to Color.Transparent,
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(statusTop + 28.dp)
                        .then(blurMod),
                )
            }

            // Floating Haze Top Bar with smooth fade (prevents top-bar flicker when switching from Dashboard)
            val showGlassTopBar = uiState.selectedTab != MainTab.DASHBOARD &&
                !uiState.selectedTab.isOrganizationDestination
            AnimatedVisibility(
                visible = showGlassTopBar,
                enter = fadeIn(tween(OpenMonetisMotion.DurationFastMs)),
                exit = fadeOut(tween(OpenMonetisMotion.DurationPressMs)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                OpenMonetisGlassTopBar(
                    title = topBarTitle,
                    hazeState = hazeState,
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (uiState.pendingOutbox.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(colors.info.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                                        .border(1.dp, colors.info.copy(alpha = 0.35f), RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .clickable(onClick = viewModel::flushOutboxNow)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = "Aguardando envio",
                                        tint = colors.info,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${uiState.pendingOutbox.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.info,
                                    )
                                }
                            } else if (isCurrentTabOffline) {
                                OpenMonetisOfflinePill()
                            }

                            if (uiState.selectedTab != MainTab.MENU) {
                                IconButton(onClick = viewModel::toggleHideValues) {
                                    Icon(
                                        imageVector = if (uiState.hideValues) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = if (uiState.hideValues) "Mostrar valores" else "Ocultar valores",
                                        tint = colors.foreground,
                                    )
                                }
                            }
                        }
                    },
                )
            }

            // Quick-add FAB above floating dock (context-aware: New Account / New Card on Wallet, New Transaction elsewhere)
            AnimatedVisibility(
                visible = showNewTransactionFab && !isComposerOpen,
                enter = fadeIn(tween(OpenMonetisMotion.DurationFastMs)),
                exit = fadeOut(tween(OpenMonetisMotion.DurationPressMs)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = fabBottomPadding),
            ) {
                val fabDescription = when {
                    uiState.selectedTab == MainTab.WALLET && uiState.walletSection == WalletSection.ACCOUNTS -> "Nova conta"
                    uiState.selectedTab == MainTab.WALLET && uiState.walletSection == WalletSection.CARDS -> "Novo cartão"
                    else -> "Novo lançamento"
                }
                FloatingActionButton(
                    onClick = {
                        if (uiState.selectedTab == MainTab.WALLET) {
                            pendingOpenWalletCreator = true
                        } else {
                            composerViewModel.initialize(period = uiState.selectedPeriod)
                            isComposerOpen = true
                        }
                    },
                    shape = CircleShape,
                    containerColor = colors.primary,
                    contentColor = colors.primaryForeground,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 2.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = fabDescription,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Snackbar above bottom dock
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 76.dp),
            )

            // Edge-to-edge Twitter/X-style Blurred Bottom Dock (auto-hides on scroll down, returns on scroll up)
            val dockHideOffsetPx = with(density) { (72.dp + navBottom).toPx() }
            OpenMonetisFloatingBottomBar(
                items = dockItems,
                selected = selectedDockSlot,
                onSelect = ::selectDockSlot,
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        translationY = (1f - dockVisibilityProgress) * dockHideOffsetPx
                        alpha = dockVisibilityProgress
                    },
            )

            // Full-screen Transaction / Inbox-Confirm Composer overlay
            AnimatedVisibility(
                visible = isComposerOpen,
                enter = slideInVertically(tween(OpenMonetisMotion.DurationBaseMs)) { it / 6 } +
                    fadeIn(tween(OpenMonetisMotion.DurationFastMs)),
                exit = slideOutVertically(tween(OpenMonetisMotion.DurationFastMs)) { it / 6 } +
                    fadeOut(tween(OpenMonetisMotion.DurationPressMs)),
            ) {
                TransactionComposerScreen(
                    viewModel = composerViewModel,
                    onClose = { isComposerOpen = false },
                    onSubmitted = { message ->
                        isComposerOpen = false
                        viewModel.onComposerSubmitted(message)
                    },
                )
            }

            // Quick-create Note sheet triggered from Dashboard Hero "Anotação" quick action
            if (isNewNoteSheetOpen) {
                val quickNotesVm: NotesViewModel = koinViewModel()
                val quickNotesState by quickNotesVm.uiState.collectAsStateWithLifecycle()
                val noteSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val noteScope = androidx.compose.runtime.rememberCoroutineScope()
                ModalBottomSheet(
                    onDismissRequest = {
                        if (!quickNotesState.isSubmitting) isNewNoteSheetOpen = false
                    },
                    sheetState = noteSheetState,
                    containerColor = colors.card,
                    contentColor = colors.foreground,
                ) {
                    NoteEditorSheetContent(
                        editingNote = null,
                        isSubmitting = quickNotesState.isSubmitting,
                        onSave = { draft ->
                            quickNotesVm.saveNote(editingNote = null, draft = draft) {
                                isNewNoteSheetOpen = false
                                viewModel.loadDashboard()
                                noteScope.launch {
                                    snackbarHostState.showSnackbar("Anotação criada com sucesso.")
                                }
                            }
                        },
                        onArchiveToggle = {},
                        onDelete = {},
                    )
                }
            }

            // Unified Transaction Detail + Refund + Attachments Sheet
            val txDetail = uiState.transactionDetail
            if (txDetail != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = viewModel::dismissTransactionDetail,
                    sheetState = sheetState,
                    containerColor = colors.card,
                    contentColor = colors.foreground,
                ) {
                    TransactionDetailSheetContent(
                        detail = txDetail,
                        hideValues = uiState.hideValues,
                        isSettling = uiState.settlingTransactionId == txDetail.item.id,
                        onToggleSettlement = { viewModel.toggleSettlement(txDetail.item) },
                        onEdit = { item ->
                            viewModel.dismissTransactionDetail()
                            composerViewModel.initializeForEdit(item, uiState.selectedPeriod)
                            isComposerOpen = true
                        },
                        onDuplicate = viewModel::duplicateTransaction,
                        onDelete = viewModel::deleteTransaction,
                        onCreateRefund = viewModel::createTransactionRefund,
                        onOpenAttachment = viewModel::openAttachment,
                        onDetachAttachment = viewModel::detachAttachment,
                        onDismiss = viewModel::dismissTransactionDetail,
                    )
                }
            }
            // Editable middle Dock shortcut picker sheet (triggered by long press)
            if (showShortcutPickerSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showShortcutPickerSheet = false },
                    sheetState = sheetState,
                    containerColor = colors.card,
                    contentColor = colors.foreground,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Escolher atalho",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.foreground,
                        )
                        Text(
                            text = "Escolha o destino do botão central da barra inferior.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                        )

                        OpenMonetisSurfaceCard(
                            containerColor = colors.background,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            DockShortcutChoice.entries.forEachIndexed { idx, choice ->
                                val isCurrent = choice == activeShortcutOption
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !uiState.isUpdatingShortcut) {
                                            showShortcutPickerSheet = false
                                            viewModel.updateMobileShortcut(choice.apiValue, choice.label)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isCurrent) choice.selectedIcon else choice.icon,
                                        contentDescription = null,
                                        tint = if (isCurrent) colors.brandStrong else colors.mutedForeground,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = choice.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Selecionado",
                                            tint = colors.brandStrong,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (idx < DockShortcutChoice.entries.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp),
                                        color = colors.border,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepAliveTabSlot(
    isActive: Boolean,
    movingForward: Boolean,
    reducedMotion: Boolean,
    animateOnFirstMount: Boolean = false,
    content: @Composable () -> Unit,
) {
    val startAnimated = isActive && animateOnFirstMount && !reducedMotion
    val alphaAnim = remember { Animatable(if (isActive && !startAnimated) 1f else 0f) }
    val offsetAnim = remember { Animatable(if (startAnimated) (if (movingForward) 0.12f else -0.12f) else 0f) }
    var isAttachedToLayout by remember { mutableStateOf(isActive) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(isActive) {
        if (!hasInitialized) {
            hasInitialized = true
            isAttachedToLayout = isActive
            if (startAnimated) {
                kotlinx.coroutines.coroutineScope {
                    launch {
                        alphaAnim.animateTo(1f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
                    }
                    launch {
                        offsetAnim.animateTo(0f, tween(durationMillis = 210, easing = FastOutSlowInEasing))
                    }
                }
            } else {
                alphaAnim.snapTo(if (isActive) 1f else 0f)
                offsetAnim.snapTo(0f)
            }
            return@LaunchedEffect
        }
        if (isActive) {
            isAttachedToLayout = true
            if (reducedMotion) {
                alphaAnim.snapTo(1f)
                offsetAnim.snapTo(0f)
            } else {
                offsetAnim.snapTo(if (movingForward) 0.12f else -0.12f)
                alphaAnim.snapTo(0f)
                kotlinx.coroutines.coroutineScope {
                    launch {
                        alphaAnim.animateTo(1f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
                    }
                    launch {
                        offsetAnim.animateTo(0f, tween(durationMillis = 210, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            if (reducedMotion) {
                alphaAnim.snapTo(0f)
                offsetAnim.snapTo(0f)
            } else {
                kotlinx.coroutines.coroutineScope {
                    launch {
                        alphaAnim.animateTo(0f, tween(durationMillis = 130, easing = FastOutSlowInEasing))
                    }
                    launch {
                        offsetAnim.animateTo(
                            if (movingForward) -0.06f else 0.06f,
                            tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        )
                    }
                }
            }
            isAttachedToLayout = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (isActive) 1f else 0f)
            .layout { measurable, constraints ->
                if (!isAttachedToLayout) {
                    layout(0, 0) {}
                } else {
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.place(0, 0)
                    }
                }
            }
            .graphicsLayer {
                alpha = alphaAnim.value
                translationX = size.width * offsetAnim.value
            },
    ) {
        content()
    }
}

private enum class DockSlot {
    DASHBOARD,
    TRANSACTIONS,
    SHORTCUT,
    WALLET,
    MENU,
}

private enum class DockShortcutChoice(
    val apiValue: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    /** Fits the dock's labelled slot (a fifth of the screen width). */
    val dockLabel: String = label,
) {
    INBOX("inbox", "Caixa de entrada", LucideIcons.Inbox, LucideIcons.Inbox, dockLabel = "Entrada"),
    ACCOUNTS("accounts", "Contas", LucideIcons.Landmark, LucideIcons.Landmark),
    CARDS("cards", "Cartões", LucideIcons.CreditCard, LucideIcons.CreditCard),
    BUDGETS("budgets", "Orçamentos", LucideIcons.Target, LucideIcons.Target),
    GOALS("goals", "Metas", LucideIcons.Goal, LucideIcons.Goal),
    PEOPLE("people", "Pessoas", LucideIcons.Users, LucideIcons.Users),
    CATEGORIES("categories", "Categorias", LucideIcons.Tags, LucideIcons.Tags),
    NOTES("notes", "Anotações", LucideIcons.NotebookText, LucideIcons.NotebookText),
    ATTACHMENTS("attachments", "Anexos", LucideIcons.Paperclip, LucideIcons.Paperclip);

    companion object {
        fun fromApiValue(raw: String): DockShortcutChoice =
            entries.firstOrNull { it.apiValue == raw } ?: INBOX
    }
}
