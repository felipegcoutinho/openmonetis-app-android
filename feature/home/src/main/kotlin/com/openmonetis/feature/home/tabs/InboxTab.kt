package com.openmonetis.feature.home.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import com.openmonetis.core.designsystem.components.OpenMonetisSuccessCheck
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.InboxAppliedRule
import com.openmonetis.core.model.InboxItem
import com.openmonetis.core.model.InboxPage
import com.openmonetis.core.model.InboxRuleSuggestion
import com.openmonetis.core.model.InboxSourceMatch
import com.openmonetis.core.model.InboxSourceMatcher
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.PersonItem
import com.openmonetis.feature.home.InboxDetailState
import com.openmonetis.feature.home.InboxStatusFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InboxTab(
    page: InboxPage?,
    statusFilter: InboxStatusFilter,
    accounts: List<AccountItem> = emptyList(),
    cards: List<CardItem> = emptyList(),
    ruleSuggestions: Map<String, InboxRuleSuggestion> = emptyMap(),
    peopleByRuleId: Map<String, PersonItem> = emptyMap(),
    isLoading: Boolean,
    isBatchSubmitting: Boolean = false,
    errorMessage: String?,
    hideValues: Boolean,
    detail: InboxDetailState?,
    contentPadding: PaddingValues,
    onSelectFilter: (InboxStatusFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (InboxItem) -> Unit,
    onDismissDetail: () -> Unit,
    onReconcile: (inboxId: String, transactionId: String) -> Unit,
    onConfirmAsNewTransaction: (InboxItem, InboxRuleSuggestion?) -> Unit,
    onDiscard: (inboxId: String) -> Unit,
    onDiscardBatch: (List<String>) -> Unit = {},
    onRestore: (inboxId: String) -> Unit,
    onEdgeSwipe: ((direction: Int) -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    var searchQuery by remember { mutableStateOf("") }
    var selectedSourceApp by remember(statusFilter) { mutableStateOf<String?>(null) }
    var selectedIds by remember(statusFilter) { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember(statusFilter) { mutableStateOf(false) }
    var pendingSwipeDiscardItem by remember { mutableStateOf<InboxItem?>(null) }

    // Cache last known page per status filter so the outgoing/incoming pages never flash wrong items during slide transition
    val cachedPagesByFilter = remember { mutableStateMapOf<InboxStatusFilter, InboxPage>() }
    val pageMatchesCurrentFilter = page != null &&
        (page.items.isEmpty() || page.items.all { it.status == statusFilter.apiValue })
    if (pageMatchesCurrentFilter && page != null) {
        cachedPagesByFilter[statusFilter] = page
    }

    val activeFilterPage = if (pageMatchesCurrentFilter) page else cachedPagesByFilter[statusFilter]
    val activeFilteredItems = remember(activeFilterPage?.items, searchQuery, selectedSourceApp) {
        val q = searchQuery.trim().lowercase()
        activeFilterPage?.items.orEmpty().filter { item ->
            val matchesApp = selectedSourceApp == null || item.sourceAppName.equals(selectedSourceApp, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                (item.parsedName?.lowercase()?.contains(q) == true) ||
                item.originalText.lowercase().contains(q) ||
                (item.sourceAppName?.lowercase()?.contains(q) == true)
            matchesApp && matchesQuery
        }
    }

    LaunchedEffect(activeFilteredItems) {
        val validIds = activeFilteredItems.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(validIds)
        if (validIds.isEmpty()) selectionMode = false
    }

    val listContentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 2.dp,
        bottom = contentPadding.calculateBottomPadding(),
    )

    OpenMonetisPullToRefreshBox(
        indicatorTopPadding = contentPadding.calculateTopPadding(),
        isRefreshing = isLoading && page != null,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .swipeBetweenTabs(
                    currentIndex = InboxStatusFilter.entries.indexOf(statusFilter),
                    tabCount = InboxStatusFilter.entries.size,
                    enabled = !selectionMode,
                    onEdgeSwipe = onEdgeSwipe,
                ) { onSelectFilter(InboxStatusFilter.entries[it]) },
        ) {
            // Status filter segmented bar (pinned cleanly while page content slides horizontally)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 12.dp,
                    )
                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                    .background(colors.secondary)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
                InboxStatusFilter.entries.forEach { filter ->
                    val isSelected = filter == statusFilter
                    val count = when (filter) {
                        InboxStatusFilter.PENDING -> page?.counts?.pending
                        InboxStatusFilter.PROCESSED -> page?.counts?.processed
                        InboxStatusFilter.DISCARDED -> page?.counts?.discarded
                    }
                    // The count sits beside the label in a lighter, tabular style instead of
                    // "(130)", so "Processados" keeps its full width on narrow phones.
                    val countText = when {
                        count == null || count <= 0 -> null
                        count > 99 -> "99+"
                        else -> count.toString()
                    }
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
                            .clickable { onSelectFilter(filter) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) colors.foreground else colors.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (countText != null) {
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                    color = colors.mutedForeground,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Smooth horizontal page transition matching Accounts/Cards (WalletTab)
            AnimatedContent(
                targetState = statusFilter,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        val movingForward = targetState.ordinal > initialState.ordinal
                        val slideSpec = tween<IntOffset>(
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
                label = "inboxStatusSmoothPageTransition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { activeFilter ->
                val tabPage = if (activeFilter == statusFilter && pageMatchesCurrentFilter) {
                    page
                } else {
                    cachedPagesByFilter[activeFilter]
                }
                val tabAvailableApps = remember(tabPage?.items) {
                    tabPage?.items.orEmpty()
                        .mapNotNull { it.sourceAppName?.trim()?.takeIf { app -> app.isNotEmpty() } }
                        .distinct()
                        .sorted()
                }
                val tabSourceFilter = if (activeFilter == statusFilter) selectedSourceApp else null
                val filteredItems = remember(tabPage?.items, searchQuery, tabSourceFilter) {
                    val q = searchQuery.trim().lowercase()
                    tabPage?.items.orEmpty().filter { item ->
                        val matchesApp = tabSourceFilter == null || item.sourceAppName.equals(tabSourceFilter, ignoreCase = true)
                        val matchesQuery = q.isEmpty() ||
                            (item.parsedName?.lowercase()?.contains(q) == true) ||
                            item.originalText.lowercase().contains(q) ||
                            (item.sourceAppName?.lowercase()?.contains(q) == true)
                        matchesApp && matchesQuery
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = listContentPadding,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Search + Source App filter chips (web Inbox parity)
                    item(key = "inbox_search_apps") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OpenMonetisTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "",
                                placeholder = "Buscar notificações...",
                                leadingIcon = {
                                    Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.mutedForeground)
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Limpar", tint = colors.mutedForeground)
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                            if (tabAvailableApps.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val appOptions = listOf<String?>(null) + tabAvailableApps
                                    appOptions.forEach { app ->
                                        val isSelected = app == tabSourceFilter
                                        val activeBg = if (colors.isDark) colors.primary else colors.foreground
                                        val activeFg = if (colors.isDark) colors.primaryForeground else colors.card
                                        val sourceMatch = remember(app, accounts, cards) {
                                            InboxSourceMatcher.resolve(app, accounts, cards)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                .background(if (isSelected) activeBg else colors.card)
                                                .then(
                                                    if (!isSelected) {
                                                        Modifier.border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .clickable { selectedSourceApp = app }
                                                .padding(
                                                    start = if (sourceMatch != null) 8.dp else 14.dp,
                                                    end = 14.dp,
                                                    top = 7.dp,
                                                    bottom = 7.dp,
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (sourceMatch != null) {
                                                OpenMonetisBrandLogo(
                                                    logo = sourceMatch.logo,
                                                    fallbackIcon = if (sourceMatch.isCard) Icons.Outlined.CreditCard else Icons.Outlined.AccountBalance,
                                                    size = 18.dp,
                                                    showBorder = false,
                                                )
                                            }
                                            Text(
                                                text = app ?: "Todos os apps",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) activeFg else colors.mutedForeground,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeFilter == InboxStatusFilter.PENDING && tabPage != null && tabPage.counts.pending > 0) {
                        item(key = "inbox_pending_summary") {
                            if (selectionMode) {
                                val allVisibleIds = filteredItems.map { it.id }.toSet()
                                val allSelected = allVisibleIds.isNotEmpty() && selectedIds.containsAll(allVisibleIds)
                                OpenMonetisSurfaceCard(
                                    containerColor = colors.secondary,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "${selectedIds.size} selecionado(s)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                .background(colors.card)
                                                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                                .clickable(enabled = !isBatchSubmitting) {
                                                    selectedIds = if (allSelected) emptySet() else allVisibleIds
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = if (allSelected) "Nenhum" else "Todos",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.foreground,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                .background(
                                                    if (selectedIds.isNotEmpty()) colors.destructive else colors.border,
                                                )
                                                .clickable(enabled = selectedIds.isNotEmpty() && !isBatchSubmitting) {
                                                    val idsToDiscard = selectedIds.toList()
                                                    selectedIds = emptySet()
                                                    selectionMode = false
                                                    onDiscardBatch(idsToDiscard)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (isBatchSubmitting) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.card,
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = colors.card,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                            Text(
                                                text = "Descartar",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.card,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                selectionMode = false
                                                selectedIds = emptySet()
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Cancelar seleção",
                                                tint = colors.mutedForeground,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${tabPage.counts.pending} para revisar",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.mutedForeground,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (tabPage.pendingTotalAmount > 0.0) {
                                            OpenMonetisMoneyText(
                                                amount = tabPage.pendingTotalAmount,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.foreground,
                                                hideValues = hideValues,
                                                animateChanges = false,
                                            )
                                        }
                                        if (filteredItems.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                    .background(colors.secondary)
                                                    .clickable { selectionMode = true }
                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Checklist,
                                                    contentDescription = null,
                                                    tint = colors.foreground,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = "Selecionar",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.foreground,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (tabPage == null && isLoading) {
                        item(key = "inbox_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colors.brand)
                            }
                        }
                    } else if (tabPage == null && errorMessage != null) {
                        item(key = "inbox_error") {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
                                OpenMonetisSecondaryButton(
                                    text = "Tentar novamente",
                                    onClick = onRefresh,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else if (tabPage != null && filteredItems.isEmpty()) {
                        item(key = "inbox_empty") {
                            OpenMonetisSurfaceCard(
                                contentPadding = PaddingValues(28.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val isAllCaughtUp = activeFilter == InboxStatusFilter.PENDING && tabPage.items.isEmpty()
                                    if (isAllCaughtUp) {
                                        // Clearing the inbox is the payoff of triage: celebrate it a little.
                                        OpenMonetisSuccessCheck(size = 48.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Inbox,
                                            contentDescription = null,
                                            tint = colors.mutedForeground,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    }
                                    Text(
                                        text = if (tabPage.items.isNotEmpty()) {
                                            "Nenhum resultado encontrado"
                                        } else {
                                            when (activeFilter) {
                                                InboxStatusFilter.PENDING -> "Tudo em dia"
                                                InboxStatusFilter.PROCESSED -> "Nenhum item processado"
                                                InboxStatusFilter.DISCARDED -> "Nenhum item descartado"
                                            }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.foreground,
                                    )
                                    Text(
                                        text = if (tabPage.items.isNotEmpty()) {
                                            "Tente ajustar a busca ou o filtro de aplicativo."
                                        } else if (activeFilter == InboxStatusFilter.PENDING) {
                                            val processedCount = tabPage.counts.processed
                                            when {
                                                processedCount == 1 -> "Nenhuma captura pendente. 1 já foi revisada por você."
                                                processedCount > 1 -> "Nenhuma captura pendente. $processedCount já foram revisadas por você."
                                                else -> "Sem capturas pendentes agora."
                                            }
                                        } else {
                                            "Nada por aqui."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    } else if (tabPage != null) {
                        items(
                            items = filteredItems,
                            key = { it.id },
                        ) { item ->
                            if (activeFilter == InboxStatusFilter.PENDING && !selectionMode) {
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            pendingSwipeDiscardItem = item
                                        }
                                        false
                                    },
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(OpenMonetisRadii.Card))
                                                .background(colors.destructive.copy(alpha = 0.16f))
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = Alignment.CenterEnd,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Descartar",
                                                tint = colors.destructive,
                                            )
                                        }
                                    },
                                    modifier = Modifier.animateItem(),
                                ) {
                                    val sourceMatch = remember(item.sourceAppName, accounts, cards) {
                                        InboxSourceMatcher.resolve(item.sourceAppName, accounts, cards)
                                    }
                                    val appliedRules = ruleSuggestions[item.id]?.appliedRules.orEmpty()
                                    InboxItemCard(
                                        item = item,
                                        sourceMatch = sourceMatch,
                                        appliedRules = appliedRules,
                                        peopleByRuleId = peopleByRuleId,
                                        hideValues = hideValues,
                                        selectionMode = false,
                                        isSelected = false,
                                        onClick = { onOpenDetail(item) },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedIds = setOf(item.id)
                                        },
                                    )
                                }
                            } else {
                                val sourceMatch = remember(item.sourceAppName, accounts, cards) {
                                    InboxSourceMatcher.resolve(item.sourceAppName, accounts, cards)
                                }
                                val appliedRules = if (item.status == "pending") {
                                    ruleSuggestions[item.id]?.appliedRules.orEmpty()
                                } else {
                                    emptyList()
                                }
                                val isSelected = item.id in selectedIds
                                InboxItemCard(
                                    item = item,
                                    sourceMatch = sourceMatch,
                                    appliedRules = appliedRules,
                                    peopleByRuleId = peopleByRuleId,
                                    hideValues = hideValues,
                                    selectionMode = selectionMode && activeFilter == InboxStatusFilter.PENDING,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (selectionMode && activeFilter == InboxStatusFilter.PENDING) {
                                            val next = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                            selectedIds = next
                                            if (next.isEmpty()) selectionMode = false
                                        } else {
                                            onOpenDetail(item)
                                        }
                                    },
                                    onLongClick = if (activeFilter == InboxStatusFilter.PENDING) {
                                        {
                                            val next = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                            selectedIds = next
                                            selectionMode = next.isNotEmpty()
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = pendingSwipeDiscardItem
    if (confirmTarget != null) {
        val targetTitle = confirmTarget.parsedName?.takeIf { it.isNotBlank() } ?: confirmTarget.originalText
        AlertDialog(
            onDismissRequest = { pendingSwipeDiscardItem = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Descartar notificação?") },
            text = {
                Text("Deseja descartar \"$targetTitle\"? Você poderá restaurá-la depois na aba Descartados.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingSwipeDiscardItem = null
                        onDiscard(confirmTarget.id)
                    },
                ) {
                    Text("Descartar", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwipeDiscardItem = null }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissDetail,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            InboxDetailSheetContent(
                detail = detail,
                sourceMatch = InboxSourceMatcher.resolve(detail.item.sourceAppName, accounts, cards),
                peopleByRuleId = peopleByRuleId,
                hideValues = hideValues,
                onReconcile = onReconcile,
                onConfirmAsNewTransaction = {
                    val suggestion = detail.ruleSuggestion ?: ruleSuggestions[detail.item.id]
                    onDismissDetail()
                    onConfirmAsNewTransaction(detail.item, suggestion)
                },
                onDiscard = onDiscard,
                onRestore = onRestore,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun InboxItemCard(
    item: InboxItem,
    sourceMatch: InboxSourceMatch?,
    appliedRules: List<InboxAppliedRule> = emptyList(),
    peopleByRuleId: Map<String, PersonItem> = emptyMap(),
    hideValues: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val rulePeople = remember(appliedRules, peopleByRuleId) {
        appliedRules.mapNotNull { peopleByRuleId[it.id] }.distinctBy { it.id }
    }
    OpenMonetisSurfaceCard(
        modifier = modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        ),
        containerColor = if (isSelected) colors.brand.copy(alpha = 0.08f) else colors.card,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.primary else colors.card)
                        .border(
                            width = 1.5.dp,
                            color = if (isSelected) colors.primary else colors.border,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selecionado",
                            tint = colors.primaryForeground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.parsedName?.takeIf { it.isNotBlank() } ?: item.originalText,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    rulePeople.forEach { person ->
                        OpenMonetisPersonAvatar(
                            name = person.name,
                            avatarUrl = person.effectiveAvatarUrl,
                            size = 20.dp,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (sourceMatch != null) {
                        OpenMonetisBrandLogo(
                            logo = sourceMatch.logo,
                            fallbackIcon = if (sourceMatch.isCard) Icons.Outlined.CreditCard else Icons.Outlined.AccountBalance,
                            size = 16.dp,
                            showBorder = false,
                        )
                    }
                    Text(
                        text = listOfNotNull(
                            sourceMatch?.name ?: item.sourceAppName?.takeIf { it.isNotBlank() },
                            MoneyFormatter.formatCompactDateTimePtBr(item.notificationTimestamp),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.parsedAmount != null) {
                OpenMonetisMoneyText(
                    amount = item.parsedAmount!!,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.foreground,
                    hideValues = hideValues,
                    animateChanges = false,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InboxAppliedRulesRow(
    rules: List<InboxAppliedRule>,
    peopleByRuleId: Map<String, PersonItem>,
) {
    val colors = OpenMonetisTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rules.forEach { rule ->
            val person = peopleByRuleId[rule.id]
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(colors.secondary)
                    .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = LucideIcons.Workflow,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (person != null) {
                    OpenMonetisPersonAvatar(
                        name = person.name,
                        avatarUrl = person.effectiveAvatarUrl,
                        size = 16.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxDetailSheetContent(
    detail: InboxDetailState,
    sourceMatch: InboxSourceMatch?,
    peopleByRuleId: Map<String, PersonItem>,
    hideValues: Boolean,
    onReconcile: (inboxId: String, transactionId: String) -> Unit,
    onConfirmAsNewTransaction: () -> Unit,
    onDiscard: (inboxId: String) -> Unit,
    onRestore: (inboxId: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val item = detail.item

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = item.parsedName?.takeIf { it.isNotBlank() } ?: "Notificação capturada",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )

        if (item.parsedAmount != null) {
            OpenMonetisMoneyText(
                amount = item.parsedAmount!!,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.foreground,
                hideValues = hideValues,
                animateChanges = false,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val sourceLabel = sourceMatch?.name ?: item.sourceAppName?.takeIf { it.isNotBlank() }
            val timestampLabel = MoneyFormatter.formatCompactDateTimePtBr(item.notificationTimestamp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (sourceMatch != null) {
                    OpenMonetisBrandLogo(
                        logo = sourceMatch.logo,
                        fallbackIcon = if (sourceMatch.isCard) Icons.Outlined.CreditCard else Icons.Outlined.AccountBalance,
                        size = 18.dp,
                        showBorder = false,
                    )
                }
                Text(
                    text = listOfNotNull(sourceLabel, timestampLabel.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.foreground,
                )
            }
            Text(
                text = item.originalText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
            val appliedRules = detail.ruleSuggestion?.appliedRules.orEmpty()
            if (appliedRules.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                InboxAppliedRulesRow(
                    rules = appliedRules,
                    peopleByRuleId = peopleByRuleId,
                )
            }
        }

        if (!detail.errorMessage.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = detail.errorMessage, tone = BannerTone.ERROR)
        }

        if (item.status == "pending") {
            when {
                detail.isLoadingMatches -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.brand)
                        Text(
                            text = "Buscando lançamentos correspondentes...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                        )
                    }
                }

                detail.matches != null && detail.matches.candidates.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Possível conciliação",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.foreground,
                        )
                        detail.matches.candidates.take(3).forEach { candidate ->
                            OpenMonetisSurfaceCard(
                                contentPadding = PaddingValues(16.dp),
                                containerColor = colors.background,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                candidate.cardName ?: candidate.accountName,
                                                MoneyFormatter.formatCompactDatePtBr(candidate.purchaseDate),
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                    OpenMonetisMoneyText(
                                        amount = candidate.amount,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        hideValues = hideValues,
                                        animateChanges = false,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OpenMonetisPrimaryButton(
                                    text = "Conciliar com este",
                                    onClick = { onReconcile(item.id, candidate.transactionId) },
                                    loading = detail.isSubmitting,
                                    leadingIcon = Icons.Outlined.Link,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            OpenMonetisPrimaryButton(
                text = "Confirmar como lançamento",
                onClick = onConfirmAsNewTransaction,
                enabled = !detail.isSubmitting,
                leadingIcon = Icons.Outlined.AddCircleOutline,
                modifier = Modifier.fillMaxWidth(),
            )

            OpenMonetisSecondaryButton(
                text = "Descartar notificação",
                onClick = { onDiscard(item.id) },
                enabled = !detail.isSubmitting,
                leadingIcon = Icons.Outlined.DeleteOutline,
                contentColor = colors.destructive,
                borderColor = colors.destructive.copy(alpha = 0.36f),
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (item.status == "discarded") {
            OpenMonetisPrimaryButton(
                text = "Restaurar para pendentes",
                onClick = { onRestore(item.id) },
                leadingIcon = Icons.Outlined.Restore,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
