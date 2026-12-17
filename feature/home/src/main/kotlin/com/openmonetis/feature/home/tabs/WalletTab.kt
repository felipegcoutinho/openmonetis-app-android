package com.openmonetis.feature.home.tabs

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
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
import com.openmonetis.core.designsystem.components.OpenMonetisEmptyState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import com.openmonetis.core.data.repository.WalletBundle
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCardBrandBadge
import com.openmonetis.core.designsystem.components.OpenMonetisFullWidthMonthBar
import com.openmonetis.core.designsystem.components.cardBrandAssetUri
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.OpenMonetisWalletPalette
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.model.AccountBalanceAdjustmentPreview
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AddAccountYieldPayload
import com.openmonetis.core.model.AdjustAccountBalancePayload
import com.openmonetis.core.model.AdjustInvoicePayload
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.CreateInvoicePaymentPayload
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.UpdateInvoiceDatesPayload
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import com.openmonetis.core.model.YearMonthPeriod
import com.openmonetis.feature.home.DrilldownStatementState
import com.openmonetis.feature.home.WalletSection
import com.openmonetis.feature.home.sheets.AccountEditorSheetContent
import com.openmonetis.feature.home.sheets.AddAccountYieldSheetContent
import com.openmonetis.feature.home.sheets.AdjustAccountBalanceSheetContent
import com.openmonetis.feature.home.sheets.AdjustInvoiceSheetContent
import com.openmonetis.feature.home.sheets.CardEditorSheetContent
import com.openmonetis.feature.home.sheets.InvoiceDatesSheetContent
import com.openmonetis.feature.home.sheets.InvoiceSummaryHeaderCard

private val WalletCardHeight = 200.dp
private val WalletStackPeekStep = 68.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTab(
    selectedPeriod: YearMonthPeriod = YearMonthPeriod.current(),
    periodLabel: String,
    bundle: WalletBundle?,
    section: WalletSection,
    activePeople: List<PersonItem> = emptyList(),
    isLoading: Boolean,
    errorMessage: String?,
    hideValues: Boolean,
    activeCarouselCardId: String? = null,
    activeCarouselCardItems: List<TransactionItem> = emptyList(),
    isActiveCarouselCardLoading: Boolean = false,
    activeWalletAccountId: String? = null,
    activeWalletAccountItems: List<TransactionItem> = emptyList(),
    isActiveWalletAccountLoading: Boolean = false,
    drilldown: DrilldownStatementState?,
    contentPadding: PaddingValues,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectSection: (WalletSection) -> Unit,
    onSelectCarouselCard: (String) -> Unit = {},
    onSelectWalletAccount: (String) -> Unit = {},
    onQuickCreateCardExpense: (CardItem) -> Unit = {},
    onQuickCreateAccountTransaction: (AccountItem) -> Unit = {},
    openCreatorRequest: Boolean = false,
    onCreatorRequestConsumed: () -> Unit = {},
    focusAccountId: String? = null,
    onFocusAccountConsumed: () -> Unit = {},
    focusCardId: String? = null,
    onFocusCardConsumed: () -> Unit = {},
    onRefresh: () -> Unit,
    onAccountClick: (AccountItem) -> Unit,
    onCardClick: (CardItem) -> Unit,
    onDismissDrilldown: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    settlingTransactionId: String? = null,
    onToggleSettlement: (TransactionItem) -> Unit = {},
    onPayInvoice: (CreateInvoicePaymentPayload) -> Unit,
    onUndoInvoicePayment: (paymentId: String) -> Unit,
    onReopenInvoice: () -> Unit,
    isSubmittingWalletEntity: Boolean = false,
    walletEditorError: String? = null,
    onClearWalletEditorError: () -> Unit = {},
    onSaveAccount: (accountId: String?, payload: UpsertAccountPayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onDeleteAccount: (accountId: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onSaveCard: (cardId: String?, payload: UpsertCardPayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onDeleteCard: (cardId: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onRequestActivePeople: () -> Unit = {},
    onPreviewAccountBalanceAdjustment: suspend (accountId: String, payload: AdjustAccountBalancePayload) -> AccountBalanceAdjustmentPreview? = { _, _ -> null },
    onAddAccountYield: (accountId: String, payload: AddAccountYieldPayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onAdjustAccountBalance: (accountId: String, payload: AdjustAccountBalancePayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onAdjustCardInvoice: (cardId: String, payload: AdjustInvoicePayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onUpdateCardInvoiceDates: (cardId: String, payload: UpdateInvoiceDatesPayload, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onEdgeSwipe: ((direction: Int) -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    var showAccountEditor by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountItem?>(null) }
    var showCardEditor by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardItem?>(null) }
    var yieldTargetAccount by remember { mutableStateOf<AccountItem?>(null) }
    var adjustBalanceTargetAccount by remember { mutableStateOf<AccountItem?>(null) }
    var adjustInvoiceTargetCard by remember { mutableStateOf<CardItem?>(null) }
    var invoiceDatesTargetCard by remember { mutableStateOf<CardItem?>(null) }

    // Interactive stacked deck expansion state (null = stacked wallet view; id = focused card + details)
    var expandedAccountId by remember { mutableStateOf<String?>(null) }
    var expandedCardId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openCreatorRequest) {
        if (openCreatorRequest) {
            onClearWalletEditorError()
            if (section == WalletSection.ACCOUNTS) {
                editingAccount = null
                showAccountEditor = true
            } else {
                editingCard = null
                showCardEditor = true
            }
            onCreatorRequestConsumed()
        }
    }

    // Clear invalid selection if list changes (e.g. after delete)
    LaunchedEffect(bundle?.accounts) {
        if (expandedAccountId != null && bundle?.accounts?.none { it.id == expandedAccountId } == true) {
            expandedAccountId = null
        }
    }
    LaunchedEffect(bundle?.cards) {
        if (expandedCardId != null && bundle?.cards?.none { it.id == expandedCardId } == true) {
            expandedCardId = null
        }
    }
    LaunchedEffect(focusAccountId, bundle?.accounts) {
        val targetId = focusAccountId ?: return@LaunchedEffect
        val accounts = bundle?.accounts ?: return@LaunchedEffect
        if (accounts.any { it.id == targetId }) {
            expandedCardId = null
            expandedAccountId = targetId
            onSelectWalletAccount(targetId)
            onFocusAccountConsumed()
        }
    }
    LaunchedEffect(focusCardId, bundle?.cards) {
        val targetId = focusCardId ?: return@LaunchedEffect
        val cards = bundle?.cards ?: return@LaunchedEffect
        if (cards.any { it.id == targetId }) {
            expandedAccountId = null
            expandedCardId = targetId
            onSelectCarouselCard(targetId)
            onFocusCardConsumed()
        }
    }

    val hasExpandedWalletItem = when (section) {
        WalletSection.ACCOUNTS -> expandedAccountId != null
        WalletSection.CARDS -> expandedCardId != null
    }
    BackHandler(
        enabled = hasExpandedWalletItem &&
            drilldown == null &&
            !showAccountEditor &&
            !showCardEditor &&
            yieldTargetAccount == null &&
            adjustBalanceTargetAccount == null &&
            adjustInvoiceTargetCard == null &&
            invoiceDatesTargetCard == null,
    ) {
        when (section) {
            WalletSection.ACCOUNTS -> expandedAccountId = null
            WalletSection.CARDS -> expandedCardId = null
        }
    }

    val verticalOnlyPadding = PaddingValues(
        top = contentPadding.calculateTopPadding(),
        bottom = contentPadding.calculateBottomPadding(),
    )

    OpenMonetisPullToRefreshBox(
        indicatorTopPadding = contentPadding.calculateTopPadding(),
        isRefreshing = isLoading && bundle != null,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        val walletSections = WalletSection.entries
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .swipeBetweenTabs(
                    currentIndex = walletSections.indexOf(section),
                    tabCount = walletSections.size,
                    enabled = !hasExpandedWalletItem,
                    onEdgeSwipe = onEdgeSwipe,
                ) { index ->
                    expandedAccountId = null
                    expandedCardId = null
                    onSelectSection(walletSections[index])
                },
            contentPadding = verticalOnlyPadding,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "wallet_month_bar") {
                OpenMonetisFullWidthMonthBar(
                    label = periodLabel,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "wallet_segment") {
                // No spacedBy here: the expanded nav bar carries its own top padding so collapsing
                // animates the full height smoothly (no 12dp step at the end of the exit).
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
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
                            WalletSection.ACCOUNTS to "Contas",
                            WalletSection.CARDS to "Cartões",
                        ).forEach { (sec, label) ->
                            val isSelected = sec == section
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(if (isSelected) colors.card else colors.secondary)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        expandedAccountId = null
                                        expandedCardId = null
                                        onSelectSection(sec)
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) colors.foreground else colors.mutedForeground,
                                )
                            }
                        }
                    }

                    // Expanded-card navigation bar (shown only when a card/account is focused; no count header above stack)
                    val expandedAccountsList = bundle?.accounts.orEmpty()
                    val expandedCardsList = bundle?.cards.orEmpty()
                    val activeExpandedIndex = when (section) {
                        WalletSection.ACCOUNTS -> expandedAccountsList.indexOfFirst { it.id == expandedAccountId }
                        WalletSection.CARDS -> expandedCardsList.indexOfFirst { it.id == expandedCardId }
                    }
                    val activeTotalCount = when (section) {
                        WalletSection.ACCOUNTS -> expandedAccountsList.size
                        WalletSection.CARDS -> expandedCardsList.size
                    }
                    val hapticHeader = LocalHapticFeedback.current

                    AnimatedVisibility(
                        visible = hasExpandedWalletItem,
                        enter = fadeIn(tween(180)) + expandVertically(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 340f),
                        ),
                        exit = fadeOut(tween(120)) + shrinkVertically(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .height(38.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(colors.card)
                                    .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .clickable {
                                        if (section == WalletSection.ACCOUNTS) {
                                            expandedAccountId = null
                                        } else {
                                            expandedCardId = null
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Voltar para a pilha",
                                    tint = colors.foreground,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (section == WalletSection.ACCOUNTS) "Todas as contas" else "Todos os cartões",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.foreground,
                                )
                            }

                            if (activeTotalCount > 1 && activeExpandedIndex >= 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(colors.secondary)
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    IconButton(
                                        onClick = {
                                            val prev = if (activeExpandedIndex > 0) activeExpandedIndex - 1 else activeTotalCount - 1
                                            if (section == WalletSection.ACCOUNTS) {
                                                val target = expandedAccountsList[prev]
                                                expandedAccountId = target.id
                                                onSelectWalletAccount(target.id)
                                            } else {
                                                val target = expandedCardsList[prev]
                                                expandedCardId = target.id
                                                onSelectCarouselCard(target.id)
                                            }
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronLeft,
                                            contentDescription = "Anterior",
                                            tint = colors.foreground,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = "${activeExpandedIndex + 1} / $activeTotalCount",
                                        style = MaterialTheme.typography.labelMedium.asTabularMono(),
                                        color = colors.foreground,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = if (activeExpandedIndex < activeTotalCount - 1) activeExpandedIndex + 1 else 0
                                            if (section == WalletSection.ACCOUNTS) {
                                                val target = expandedAccountsList[next]
                                                expandedAccountId = target.id
                                                onSelectWalletAccount(target.id)
                                            } else {
                                                val target = expandedCardsList[next]
                                                expandedCardId = target.id
                                                onSelectCarouselCard(target.id)
                                            }
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = "Próximo",
                                            tint = colors.foreground,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (bundle == null && isLoading) {
                item(key = "wallet_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.brand)
                    }
                }
            } else if (bundle == null && errorMessage != null) {
                item(key = "wallet_error") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
                        OpenMonetisSecondaryButton(
                            text = "Tentar novamente",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (bundle != null) {
                item(key = "wallet_section_content") {
                    val orderedAccounts = remember(bundle.accounts) {
                        // Hidden accounts (excludeFromBalance) sit at the back of the card stack
                        bundle.accounts.sortedByDescending { it.excludeFromBalance }
                    }
                    val reducedMotion = rememberPrefersReducedMotion()
                    AnimatedContent(
                        targetState = section,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                val movingForward = targetState.ordinal > initialState.ordinal
                                val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                    durationMillis = 280,
                                    easing = FastOutSlowInEasing,
                                )
                                val fadeSpec = tween<Float>(
                                    durationMillis = 200,
                                    easing = FastOutSlowInEasing,
                                )
                                (slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
                                    if (movingForward) fullWidth else -fullWidth
                                } + fadeIn(animationSpec = fadeSpec)) togetherWith
                                    (slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
                                        if (movingForward) -fullWidth else fullWidth
                                    } + fadeOut(animationSpec = fadeSpec))
                            }
                        },
                        label = "walletSectionSmoothPageTransition",
                    ) { activeSection ->
                        when (activeSection) {
                            WalletSection.ACCOUNTS -> {
                                if (orderedAccounts.isEmpty()) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OpenMonetisEmptyState(
                                            icon = Icons.Outlined.AccountBalance,
                                            title = "Nenhuma conta ainda",
                                            message = "Cadastre a conta onde seu dinheiro está e informe o saldo atual.",
                                            actionLabel = "Cadastrar conta",
                                            actionIcon = Icons.Outlined.Add,
                                            onAction = {
                                                onClearWalletEditorError()
                                                editingAccount = null
                                                showAccountEditor = true
                                            },
                                        )
                                    }
                                } else {
                                    WalletStackedDeckExperience(
                                        items = orderedAccounts,
                                        selectedId = expandedAccountId,
                                        idOf = { it.id },
                                        onSelect = { account ->
                                            expandedAccountId = account?.id
                                            if (account != null) {
                                                onSelectWalletAccount(account.id)
                                            }
                                        },
                                        cardFace = { account, index, isSelected, isFrontInStack, onTap ->
                                            AccountWalletCardFace(
                                                account = account,
                                                colorVariantIndex = index,
                                                hideValues = hideValues,
                                                isSelected = isSelected,
                                                isFrontOrSelected = isSelected || isFrontInStack,
                                                onClick = onTap,
                                            )
                                        },
                                        idleHint = "Toque em uma conta para ver saldo e extrato do mês",
                                        detailPanel = { selectedAccount ->
                                            AccountExpandedDetailsPanel(
                                                account = selectedAccount,
                                                selectedPeriod = selectedPeriod,
                                                recentItems = if (activeWalletAccountId == selectedAccount.id) {
                                                    activeWalletAccountItems
                                                } else {
                                                    emptyList()
                                                },
                                                isActivityLoading = isActiveWalletAccountLoading ||
                                                    activeWalletAccountId != selectedAccount.id,
                                                hideValues = hideValues,
                                                onOpenFullStatement = { onAccountClick(selectedAccount) },
                                                onQuickCreateTransaction = { onQuickCreateAccountTransaction(selectedAccount) },
                                                onAddYield = {
                                                    onClearWalletEditorError()
                                                    yieldTargetAccount = selectedAccount
                                                },
                                                onAdjustBalance = {
                                                    onClearWalletEditorError()
                                                    adjustBalanceTargetAccount = selectedAccount
                                                },
                                                onEditAccount = {
                                                    onClearWalletEditorError()
                                                    editingAccount = selectedAccount
                                                    showAccountEditor = true
                                                },
                                                onTransactionClick = onTransactionClick,
                                                settlingTransactionId = settlingTransactionId,
                                                onToggleSettlement = onToggleSettlement,
                                            )
                                        },
                                    )
                                }
                            }

                            WalletSection.CARDS -> {
                                if (bundle.cards.isEmpty()) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OpenMonetisEmptyState(
                                            icon = Icons.Outlined.CreditCard,
                                            title = "Nenhum cartão ainda",
                                            message = "Adicione seus cartões para acompanhar faturas, limites e vencimentos.",
                                            actionLabel = "Cadastrar cartão",
                                            actionIcon = Icons.Outlined.Add,
                                            onAction = {
                                                onClearWalletEditorError()
                                                editingCard = null
                                                showCardEditor = true
                                            },
                                        )
                                    }
                                } else {
                                    WalletStackedDeckExperience(
                                        items = bundle.cards,
                                        selectedId = expandedCardId,
                                        idOf = { it.id },
                                        onSelect = { card ->
                                            expandedCardId = card?.id
                                            if (card != null) {
                                                onSelectCarouselCard(card.id)
                                            }
                                        },
                                        cardFace = { card, index, isSelected, isFrontInStack, onTap ->
                                            VisualCreditCardFace(
                                                card = card,
                                                colorVariantIndex = index,
                                                hideValues = hideValues,
                                                isSelected = isSelected,
                                                isFrontOrSelected = isSelected || isFrontInStack,
                                                onClick = onTap,
                                            )
                                        },
                                        idleHint = "Toque em um cartão para ver fatura e limite",
                                        detailPanel = { selectedCard ->
                                            CreditCardExpandedDetailsPanel(
                                                card = selectedCard,
                                                selectedPeriod = selectedPeriod,
                                                activeCardItems = if (activeCarouselCardId == selectedCard.id) {
                                                    activeCarouselCardItems
                                                } else {
                                                    emptyList()
                                                },
                                                isActivityLoading = isActiveCarouselCardLoading ||
                                                    activeCarouselCardId != selectedCard.id,
                                                hideValues = hideValues,
                                                onOpenCardDetails = { onCardClick(selectedCard) },
                                                onEditCard = {
                                                    onClearWalletEditorError()
                                                    editingCard = selectedCard
                                                    showCardEditor = true
                                                },
                                                onQuickCreateExpense = { onQuickCreateCardExpense(selectedCard) },
                                                onAdjustInvoice = {
                                                    onClearWalletEditorError()
                                                    onRequestActivePeople()
                                                    adjustInvoiceTargetCard = selectedCard
                                                },
                                                onAdjustInvoiceDates = {
                                                    onClearWalletEditorError()
                                                    invoiceDatesTargetCard = selectedCard
                                                },
                                                onTransactionClick = onTransactionClick,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (drilldown != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissDrilldown,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            DrilldownStatementSheet(
                state = drilldown,
                hideValues = hideValues,
                onTransactionClick = onTransactionClick,
                settlingTransactionId = settlingTransactionId,
                onToggleSettlement = onToggleSettlement,
                onPayInvoice = onPayInvoice,
                onUndoInvoicePayment = onUndoInvoicePayment,
                onReopenInvoice = onReopenInvoice,
            )
        }
    }

    if (showAccountEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!isSubmittingWalletEntity) showAccountEditor = false
            },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            AccountEditorSheetContent(
                editing = editingAccount,
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onSave = { payload ->
                    onSaveAccount(editingAccount?.id, payload) {
                        showAccountEditor = false
                    }
                },
                onDelete = editingAccount?.let { acc ->
                    {
                        onDeleteAccount(acc.id) {
                            showAccountEditor = false
                        }
                    }
                },
            )
        }
    }

    if (showCardEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!isSubmittingWalletEntity) showCardEditor = false
            },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            CardEditorSheetContent(
                editing = editingCard,
                accounts = bundle?.accounts.orEmpty(),
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onSave = { payload ->
                    onSaveCard(editingCard?.id, payload) {
                        showCardEditor = false
                    }
                },
                onDelete = editingCard?.let { card ->
                    {
                        onDeleteCard(card.id) {
                            showCardEditor = false
                        }
                    }
                },
            )
        }
    }

    val yieldAccount = yieldTargetAccount
    if (yieldAccount != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isSubmittingWalletEntity) yieldTargetAccount = null },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            AddAccountYieldSheetContent(
                account = yieldAccount,
                period = selectedPeriod,
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onSubmit = { payload ->
                    onAddAccountYield(yieldAccount.id, payload) {
                        yieldTargetAccount = null
                    }
                },
            )
        }
    }

    val adjustAccount = adjustBalanceTargetAccount
    if (adjustAccount != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isSubmittingWalletEntity) adjustBalanceTargetAccount = null },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            AdjustAccountBalanceSheetContent(
                account = adjustAccount,
                period = selectedPeriod,
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onPreview = { payload -> onPreviewAccountBalanceAdjustment(adjustAccount.id, payload) },
                onSubmit = { payload ->
                    onAdjustAccountBalance(adjustAccount.id, payload) {
                        adjustBalanceTargetAccount = null
                    }
                },
            )
        }
    }

    val adjustCard = adjustInvoiceTargetCard
    if (adjustCard != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isSubmittingWalletEntity) adjustInvoiceTargetCard = null },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            AdjustInvoiceSheetContent(
                card = adjustCard,
                period = selectedPeriod,
                people = activePeople,
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onSubmit = { payload ->
                    onAdjustCardInvoice(adjustCard.id, payload) {
                        adjustInvoiceTargetCard = null
                    }
                },
            )
        }
    }

    val datesCard = invoiceDatesTargetCard
    if (datesCard != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isSubmittingWalletEntity) invoiceDatesTargetCard = null },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            InvoiceDatesSheetContent(
                card = datesCard,
                isSubmitting = isSubmittingWalletEntity,
                errorMessage = walletEditorError,
                onSubmit = { payload ->
                    onUpdateCardInvoiceDates(datesCard.id, payload) {
                        invoiceDatesTargetCard = null
                    }
                },
            )
        }
    }
}

/**
 * Interactive Apple/Google Wallet-inspired stacked card deck:
 * - Default state: all accounts or cards stacked vertically with subtle 3D perspective depth and visible colored header lips.
 * - Selected state: interruptible zero-bounce spring physics glide the selected card to the top while non-selected cards
 *   part gently above/below and fade out softly, followed by a subtle semantic stagger of the details below.
 */
@Composable
private fun <T> WalletStackedDeckExperience(
    items: List<T>,
    selectedId: String?,
    idOf: (T) -> String,
    onSelect: (T?) -> Unit,
    cardFace: @Composable (item: T, index: Int, isSelected: Boolean, isFrontInStack: Boolean, onTap: () -> Unit) -> Unit,
    detailPanel: @Composable (selected: T) -> Unit,
    idleHint: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberPrefersReducedMotion()

    val selectedIndex = remember(items, selectedId) {
        if (selectedId == null) -1 else items.indexOfFirst { idOf(it) == selectedId }
    }
    val selectedItem = items.getOrNull(selectedIndex)
    val isExpanded = selectedItem != null

    val deckSpringDp = remember(reducedMotion) {
        if (reducedMotion) {
            snap<Dp>()
        } else {
            spring<Dp>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 340f,
            )
        }
    }
    val deckSpringFloat = remember(reducedMotion) {
        if (reducedMotion) {
            snap<Float>()
        } else {
            spring<Float>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 340f,
            )
        }
    }

    val stackedDeckHeight = WalletCardHeight + WalletStackPeekStep * (items.size - 1).coerceAtLeast(0)
    val animatedDeckHeight by animateDpAsState(
        targetValue = if (isExpanded) WalletCardHeight else stackedDeckHeight,
        animationSpec = deckSpringDp,
        label = "walletDeckContainerHeight",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        // Animated physical card deck (interruptible zero-bounce springs + gentle parting motion)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedDeckHeight),
        ) {
            val lastIndex = items.lastIndex
            items.forEachIndexed { index, item ->
                val itemId = idOf(item)
                val isItemSelected = itemId == selectedId
                val isFrontInStack = !isExpanded && index == lastIndex
                val stackedOffset = WalletStackPeekStep * index

                val targetOffsetY = when {
                    !isExpanded -> stackedOffset
                    isItemSelected -> 0.dp
                    // Subtle parting motion: cards above drift -10dp up, cards below settle +14dp down while fading out
                    index < selectedIndex -> (stackedOffset - 10.dp).coerceAtLeast(0.dp)
                    else -> stackedOffset + 14.dp
                }
                val targetScale = when {
                    !isExpanded -> 1f
                    isItemSelected -> 1f
                    else -> 0.96f
                }
                val targetAlpha = when {
                    !isExpanded -> 1f
                    isItemSelected -> 1f
                    else -> 0f
                }

                val animatedOffsetY by animateDpAsState(
                    targetValue = targetOffsetY,
                    animationSpec = deckSpringDp,
                    label = "walletCardOffsetY_$itemId",
                )
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = deckSpringFloat,
                    label = "walletCardScale_$itemId",
                )
                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else if (targetAlpha == 0f) {
                        tween(durationMillis = 140, easing = FastOutSlowInEasing)
                    } else {
                        tween(durationMillis = 220, delayMillis = 50, easing = FastOutSlowInEasing)
                    },
                    label = "walletCardAlpha_$itemId",
                )

                val cardZIndex = when {
                    isItemSelected -> 30f
                    !isExpanded -> index.toFloat()
                    else -> index.toFloat() * 0.1f
                }

                if (animatedAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(cardZIndex)
                            .offset(y = animatedOffsetY)
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                alpha = animatedAlpha
                            },
                    ) {
                        cardFace(item, index, isItemSelected, isFrontInStack) {
                            if (isItemSelected) {
                                onSelect(null)
                            } else {
                                onSelect(item)
                            }
                        }
                    }
                }
            }
        }

        // With nothing selected the space below the deck would read as empty: say what tapping does.
        if (idleHint != null) {
            AnimatedVisibility(
                visible = selectedItem == null,
                enter = fadeIn(tween(durationMillis = 180, delayMillis = 120)),
                exit = fadeOut(tween(durationMillis = 80)),
            ) {
                val hintColors = OpenMonetisTheme.colors
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, start = 8.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = hintColors.mutedForeground,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = idleHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = hintColors.mutedForeground,
                    )
                }
            }
        }

        // Smoothly revealed detail panel underneath the selected hero card (soft fade + subtle rise, fast exit)
        val detailRisePx = with(density) { 12.dp.roundToPx() }
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = fadeIn(tween(durationMillis = 220, delayMillis = 70, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(durationMillis = 240, delayMillis = 70, easing = FastOutSlowInEasing)) { detailRisePx },
            exit = fadeOut(tween(durationMillis = 100, easing = FastOutSlowInEasing)) +
                shrinkVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 340f),
                    shrinkTowards = Alignment.Top,
                ),
        ) {
            if (selectedItem != null) {
                AnimatedContent(
                    targetState = selectedItem,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(100))
                    },
                    label = "walletSelectedDetailContent",
                ) { currentSelected ->
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        detailPanel(currentSelected)
                    }
                }
            }
        }
    }
}

/**
 * Staggered semantic chunk entrance used for the 3 detail sections below a selected wallet card.
 */
@Composable
private fun StaggeredDetailChunk(
    index: Int,
    key: Any,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    var visible by remember(key) { mutableStateOf(reducedMotion) }

    LaunchedEffect(key, reducedMotion) {
        if (reducedMotion) {
            visible = true
        } else {
            visible = false
            if (index > 0) delay(index * 45L)
            visible = true
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "detailChunkAlpha_$index",
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 10.dp,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 360f),
        label = "detailChunkOffset_$index",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                translationY = with(density) { offsetY.toPx() }
            },
    ) {
        content()
    }
}

/**
 * Satin physical-card studio lighting (soft upper-left radial bloom + subtle lower-right depth, zero harsh polygon seams).
 */
private fun Modifier.walletCardMaterialFinish(isLightSurface: Boolean): Modifier = drawWithCache {
    val topLightBrush = Brush.radialGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isLightSurface) 0.24f else 0.14f),
            Color.White.copy(alpha = if (isLightSurface) 0.06f else 0.03f),
            Color.Transparent,
        ),
        center = Offset(size.width * 0.16f, size.height * 0.08f),
        radius = size.width * 0.85f,
    )
    val bottomDepthBrush = Brush.radialGradient(
        colors = listOf(
            Color.Black.copy(alpha = if (isLightSurface) 0.08f else 0.18f),
            Color.Transparent,
        ),
        center = Offset(size.width * 0.92f, size.height * 0.95f),
        radius = size.width * 0.72f,
    )

    onDrawBehind {
        drawRect(brush = topLightBrush)
        drawRect(brush = bottomDepthBrush)
    }
}

@Composable
private fun AccountWalletCardFace(
    account: AccountItem,
    colorVariantIndex: Int,
    hideValues: Boolean,
    isSelected: Boolean,
    isFrontOrSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "accountWalletFacePressScale",
    )
    val topPillAlpha by animateFloatAsState(
        targetValue = if (isFrontOrSelected) 0f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(180, easing = FastOutSlowInEasing),
        label = "accountTopPillAlpha",
    )
    val elevation by animateDpAsState(
        targetValue = if (isSelected) 18.dp else (6 + colorVariantIndex * 2).dp.coerceAtMost(14.dp),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 340f),
        label = "accountCardElevation",
    )
    val palette = remember(account.logo, account.name, colors, colorVariantIndex) {
        OpenMonetisWalletPalette.resolve(
            logo = account.logo,
            name = account.name,
            themeColors = colors,
            fallbackIndex = colorVariantIndex,
        )
    }
    val cardShape = RoundedCornerShape(24.dp)
    val rimBorderBrush = remember(palette.isLightSurface) {
        Brush.verticalGradient(
            colors = if (palette.isLightSurface) {
                listOf(Color.White.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.08f))
            } else {
                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.04f))
            },
        )
    }
    val isHiddenInBack = account.excludeFromBalance && !isSelected
    val blurModifier = if (isHiddenInBack && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(5.dp)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(WalletCardHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (isHiddenInBack) 0.88f else 1f
            }
            .shadow(
                elevation = elevation,
                shape = cardShape,
                ambientColor = palette.containerColor.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.30f),
            )
            .clip(cardShape)
            .then(blurModifier)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.highlightTone, palette.containerColor, palette.secondaryTone),
                ),
            )
            .walletCardMaterialFinish(palette.isLightSurface)
            .border(BorderStroke(1.dp, rimBorderBrush), cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Visible top lip even when stacked behind other cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OpenMonetisBrandLogo(
                    logo = account.logo,
                    fallbackIcon = Icons.Outlined.AccountBalance,
                    size = 38.dp,
                    cornerRadius = 19.dp,
                    fallbackTint = palette.contentColor,
                    fallbackBackground = palette.badgeBackground,
                    showBorder = false,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = accountTypeLabelPtBr(account.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedContentColor,
                        maxLines = 1,
                    )
                }
                // Show compact balance pill on the top lip ONLY when stacked behind another card (avoids repeating the bottom balance)
                if (topPillAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { alpha = topPillAlpha }
                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                            .background(palette.badgeBackground)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        OpenMonetisMoneyText(
                            amount = account.balance,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.contentColor,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                } else if (account.excludeFromBalance) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                            .background(palette.badgeBackground)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Oculta",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.contentColor,
                        )
                    }
                }
            }

            // Bottom card area: Balance + monthly flow summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saldo atual",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedContentColor,
                    )
                    OpenMonetisMoneyText(
                        amount = account.balance,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.contentColor,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Saldo do mês",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedContentColor,
                    )
                    OpenMonetisMoneyText(
                        amount = account.income - account.expenses,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.contentColor,
                        hideValues = hideValues,
                        showPlusSign = true,
                        animateChanges = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountExpandedDetailsPanel(
    account: AccountItem,
    selectedPeriod: YearMonthPeriod,
    recentItems: List<TransactionItem>,
    isActivityLoading: Boolean,
    hideValues: Boolean,
    onOpenFullStatement: () -> Unit,
    onQuickCreateTransaction: () -> Unit,
    onAddYield: () -> Unit,
    onAdjustBalance: () -> Unit,
    onEditAccount: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    settlingTransactionId: String? = null,
    onToggleSettlement: (TransactionItem) -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val currentPeriod = remember { YearMonthPeriod.current() }
    val canAdjustBalance = !account.isArchived && selectedPeriod.apiValue <= currentPeriod.apiValue
    val yieldFirst = account.type in setOf("savings", "investment")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Chunk 1: Monthly Inflow / Outflow summary card
        StaggeredDetailChunk(index = 0, key = account.id) {
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Entradas no mês",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedForeground,
                        )
                        OpenMonetisMoneyText(
                            amount = account.income,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.success,
                            hideValues = hideValues,
                            showPlusSign = account.income > 0.0,
                            animateChanges = false,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Saídas no mês",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedForeground,
                        )
                        OpenMonetisMoneyText(
                            amount = account.expenses,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                }
            }
        }

        // Chunk 2: Quick Actions (matching web AccountStatementPage)
        StaggeredDetailChunk(index = 1, key = account.id) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CardQuickActionTile(
                        icon = LucideIcons.Plus,
                        label = "Lançar",
                        tint = colors.brandStrong,
                        onClick = onQuickCreateTransaction,
                        modifier = Modifier.weight(1f),
                    )
                    CardQuickActionTile(
                        icon = LucideIcons.FileText,
                        label = "Extrato",
                        tint = colors.info,
                        onClick = onOpenFullStatement,
                        modifier = Modifier.weight(1f),
                    )
                    CardQuickActionTile(
                        icon = LucideIcons.Pencil,
                        label = "Editar",
                        tint = colors.mutedForeground,
                        onClick = onEditAccount,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!account.isArchived) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (yieldFirst) {
                            CardQuickActionTile(
                                icon = LucideIcons.TrendingUp,
                                label = "Rendimento",
                                tint = colors.success,
                                onClick = onAddYield,
                                modifier = Modifier.weight(1f),
                            )
                            if (canAdjustBalance) {
                                CardQuickActionTile(
                                    icon = LucideIcons.Scale,
                                    label = "Ajustar saldo",
                                    tint = colors.foreground,
                                    onClick = onAdjustBalance,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            if (canAdjustBalance) {
                                CardQuickActionTile(
                                    icon = LucideIcons.Scale,
                                    label = "Ajustar saldo",
                                    tint = colors.foreground,
                                    onClick = onAdjustBalance,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            CardQuickActionTile(
                                icon = LucideIcons.TrendingUp,
                                label = "Rendimento",
                                tint = colors.success,
                                onClick = onAddYield,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Chunk 3: Inline recent account activity
        StaggeredDetailChunk(index = 2, key = account.id) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Lançamentos da conta",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.foreground,
                    )
                    TextButton(onClick = onOpenFullStatement) {
                        Text(
                            text = "Ver tudo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.brandStrong,
                        )
                    }
                }

                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    when {
                        isActivityLoading && recentItems.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.brand,
                                )
                            }
                        }

                        recentItems.isEmpty() -> {
                            Text(
                                text = "Nenhum lançamento nesta conta no mês.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(16.dp),
                            )
                        }

                        else -> {
                            val preview = recentItems.take(8)
                            preview.forEachIndexed { idx, tx ->
                                TransactionListRow(
                                    item = tx,
                                    hideValues = hideValues,
                                    isSettling = settlingTransactionId == tx.id,
                                    onToggleSettlement = { onToggleSettlement(tx) },
                                    onClick = { onTransactionClick(tx) },
                                )
                                if (idx < preview.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                        color = colors.border,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditCardExpandedDetailsPanel(
    card: CardItem,
    selectedPeriod: YearMonthPeriod,
    activeCardItems: List<TransactionItem>,
    isActivityLoading: Boolean,
    hideValues: Boolean,
    onOpenCardDetails: () -> Unit,
    onEditCard: () -> Unit,
    onQuickCreateExpense: () -> Unit,
    onAdjustInvoice: () -> Unit,
    onAdjustInvoiceDates: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val summary = card.invoiceSummary
    val usageFraction = (summary.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val currentPeriod = remember { YearMonthPeriod.current() }
    val isActive = card.status == "active"
    val hasPayments = summary.paidAmount > 0.004
    val canAdjustInvoice = isActive && !hasPayments && selectedPeriod.apiValue <= currentPeriod.apiValue
    val canAdjustDates = isActive && !hasPayments && summary.status != "paid"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Chunk 1: Invoice Balance + Limit tick bar
        StaggeredDetailChunk(index = 0, key = card.id) {
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Fatura atual · vence ${MoneyFormatter.formatCompactDatePtBr(summary.dueDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisMoneyText(
                        amount = summary.amount,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.foreground,
                        hideValues = hideValues,
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    OpenMonetisTickProgressBar(
                        progress = usageFraction,
                        fillColor = when {
                            usageFraction >= 0.90f -> colors.destructive
                            usageFraction >= 0.70f -> colors.warning
                            else -> colors.brand
                        },
                        height = 10.dp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${summary.usagePercentage.toInt()}% do limite usado",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedForeground,
                        )
                        Text(
                            text = if (hideValues) "Disponível: ••••" else "Disponível ${MoneyFormatter.formatBrl(summary.availableLimit)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.success,
                        )
                    }
                }
            }
        }

        // Chunk 2: Quick Action Tiles (matching web CardInvoicesPage)
        StaggeredDetailChunk(index = 1, key = card.id) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CardQuickActionTile(
                        icon = LucideIcons.Wallet,
                        label = if (summary.status == "paid") "Pagamentos" else "Pagar",
                        tint = colors.brandStrong,
                        onClick = onOpenCardDetails,
                        modifier = Modifier.weight(1f),
                    )
                    CardQuickActionTile(
                        icon = LucideIcons.Plus,
                        label = "Novo gasto",
                        tint = colors.foreground,
                        onClick = onQuickCreateExpense,
                        modifier = Modifier.weight(1f),
                    )
                    CardQuickActionTile(
                        icon = LucideIcons.Receipt,
                        label = "Fatura",
                        tint = colors.info,
                        onClick = onOpenCardDetails,
                        modifier = Modifier.weight(1f),
                    )
                    CardQuickActionTile(
                        icon = LucideIcons.Pencil,
                        label = "Editar",
                        tint = colors.mutedForeground,
                        onClick = onEditCard,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (canAdjustInvoice || canAdjustDates) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (canAdjustInvoice) {
                            CardQuickActionTile(
                                icon = LucideIcons.Scale,
                                label = "Ajustar fatura",
                                tint = colors.foreground,
                                onClick = onAdjustInvoice,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (canAdjustDates) {
                            CardQuickActionTile(
                                icon = LucideIcons.CalendarClock,
                                label = "Ajustar datas",
                                tint = colors.info,
                                onClick = onAdjustInvoiceDates,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Chunk 3: Inline Card Activity
        StaggeredDetailChunk(index = 2, key = card.id) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Lançamentos da fatura",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.foreground,
                    )
                    TextButton(onClick = onOpenCardDetails) {
                        Text(
                            text = "Ver tudo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.brandStrong,
                        )
                    }
                }

                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    when {
                        isActivityLoading && activeCardItems.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.brand,
                                )
                            }
                        }

                        activeCardItems.isEmpty() -> {
                            Text(
                                text = "Nenhum lançamento nesta fatura.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(16.dp),
                            )
                        }

                        else -> {
                            val preview = activeCardItems.take(8)
                            preview.forEachIndexed { idx, tx ->
                                TransactionListRow(
                                    item = tx,
                                    hideValues = hideValues,
                                    isSettling = false,
                                    onToggleSettlement = {},
                                    onClick = { onTransactionClick(tx) },
                                )
                                if (idx < preview.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                        color = colors.border,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualCreditCardFace(
    card: CardItem,
    colorVariantIndex: Int,
    hideValues: Boolean,
    isSelected: Boolean,
    @Suppress("UNUSED_PARAMETER") isFrontOrSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "creditCardFacePressScale",
    )
    val elevation by animateDpAsState(
        targetValue = if (isSelected) 18.dp else (6 + colorVariantIndex * 2).dp.coerceAtMost(14.dp),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 340f),
        label = "creditCardElevation",
    )
    val summary = card.invoiceSummary
    val statusLabel = when (summary.status) {
        "paid" -> "Paga"
        "overdue" -> "Vencida"
        "closed" -> "Fechada"
        "partial" -> "Parcial"
        else -> "Aberta"
    }
    val formattedBrand = remember(card.brand) { formatCardBrandLabelPtBr(card.brand) }

    val palette = remember(card.logo, card.name, card.brand, colors, colorVariantIndex) {
        OpenMonetisWalletPalette.resolve(
            logo = card.logo,
            name = card.name,
            brand = card.brand,
            themeColors = colors,
            fallbackIndex = colorVariantIndex,
        )
    }
    val cardShape = RoundedCornerShape(24.dp)
    val rimBorderBrush = remember(palette.isLightSurface) {
        Brush.verticalGradient(
            colors = if (palette.isLightSurface) {
                listOf(Color.White.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.08f))
            } else {
                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.04f))
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(WalletCardHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = elevation,
                shape = cardShape,
                ambientColor = palette.containerColor.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.30f),
            )
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.highlightTone, palette.containerColor, palette.secondaryTone),
                ),
            )
            .walletCardMaterialFinish(palette.isLightSurface)
            .border(BorderStroke(1.dp, rimBorderBrush), cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Visible top lip even when stacked behind other cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    OpenMonetisBrandLogo(
                        logo = card.logo,
                        fallbackIcon = Icons.Outlined.CreditCard,
                        size = 38.dp,
                        cornerRadius = 19.dp,
                        fallbackTint = palette.contentColor,
                        fallbackBackground = palette.badgeBackground,
                        showBorder = false,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = card.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (cardBrandAssetUri(card.brand) != null) {
                            OpenMonetisCardBrandBadge(brand = card.brand, height = 18.dp)
                        } else if (formattedBrand != null) {
                            Text(
                                text = formattedBrand,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = palette.mutedContentColor,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(palette.badgeBackground)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (hideValues) statusLabel else MoneyFormatter.formatBrl(summary.amount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.contentColor,
                    )
                }
            }

            // Bottom row: Clean dates, status & Total Limit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "$statusLabel · Fecha dia ${card.closingDay ?: "-"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedContentColor,
                    )
                    Text(
                        text = "Vence dia ${card.dueDay}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.contentColor,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Limite total",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedContentColor,
                    )
                    OpenMonetisMoneyText(
                        amount = summary.totalLimit,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.contentColor,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                }
            }
        }
    }
}

private fun formatCardBrandLabelPtBr(brand: String): String? = when (brand.trim().lowercase()) {
    "visa" -> "VISA"
    "mastercard" -> "MASTERCARD"
    "elo" -> "ELO"
    "amex", "american_express" -> "AMEX"
    "hipercard" -> "HIPERCARD"
    "diners" -> "DINERS"
    "", "other" -> null
    else -> brand.trim().uppercase()
}

@Composable
private fun CardQuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "cardActionTileScale",
    )
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DrilldownStatementSheet(
    state: DrilldownStatementState,
    hideValues: Boolean,
    onTransactionClick: (TransactionItem) -> Unit,
    settlingTransactionId: String? = null,
    onToggleSettlement: (TransactionItem) -> Unit = {},
    onPayInvoice: (CreateInvoicePaymentPayload) -> Unit,
    onUndoInvoicePayment: (paymentId: String) -> Unit,
    onReopenInvoice: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = state.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.brand)
                }
            }

            else -> {
                if (!state.errorMessage.isNullOrBlank()) {
                    OpenMonetisStatusBanner(message = state.errorMessage, tone = BannerTone.ERROR)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.invoice != null) {
                        item(key = "invoice_summary_header") {
                            InvoiceSummaryHeaderCard(
                                invoice = state.invoice,
                                accounts = state.paymentAccounts,
                                hideValues = hideValues,
                                isSubmittingPayment = state.isSubmittingPayment,
                                onPayInvoice = onPayInvoice,
                                onUndoPayment = onUndoInvoicePayment,
                                onReopenInvoice = onReopenInvoice,
                            )
                        }
                    }

                    if (state.items.isEmpty()) {
                        item(key = "drilldown_empty") {
                            Text(
                                text = "Sem lançamentos neste período.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    } else {
                        items(items = state.items, key = { it.id }) { tx ->
                            TransactionListRow(
                                item = tx,
                                hideValues = hideValues,
                                isSettling = settlingTransactionId == tx.id,
                                onToggleSettlement = { onToggleSettlement(tx) },
                                onClick = { onTransactionClick(tx) },
                            )
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }
    }
}

private fun accountTypeLabelPtBr(type: String): String = when (type) {
    "checking" -> "Conta corrente"
    "savings" -> "Poupança"
    "investment" -> "Investimentos"
    "cash" -> "Dinheiro"
    "benefit", "benefits" -> "Benefício"
    "other" -> "Outro"
    else -> "Conta"
}
