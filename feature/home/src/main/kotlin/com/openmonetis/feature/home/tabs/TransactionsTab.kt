package com.openmonetis.feature.home.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisFullWidthMonthBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.OpenMonetisTransactionSubline
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.feature.home.TransactionAdvancedFilters
import com.openmonetis.feature.home.TransactionConditionFilter
import com.openmonetis.feature.home.TransactionPaymentMethodFilter
import com.openmonetis.feature.home.TransactionSettlementFilter
import com.openmonetis.feature.home.TransactionSortOption
import com.openmonetis.feature.home.TransactionTypeFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionsTab(
    periodLabel: String,
    items: List<TransactionItem>,
    query: String,
    filter: TransactionSettlementFilter,
    advancedFilters: TransactionAdvancedFilters = TransactionAdvancedFilters(),
    isLoading: Boolean,
    isBatchSubmitting: Boolean = false,
    errorMessage: String?,
    hideValues: Boolean,
    settlingTransactionId: String?,
    contentPadding: PaddingValues,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onSelectFilter: (TransactionSettlementFilter) -> Unit,
    onUpdateAdvancedFilters: (TransactionAdvancedFilters) -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onRefresh: () -> Unit,
    onToggleSettlement: (TransactionItem) -> Unit,
    onSettleBatch: (List<TransactionItem>, Boolean) -> Unit = { _, _ -> },
    onOpenDetail: (TransactionItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val today = remember { LocalDate.now() }
    val flatRows = remember(items, today) {
        val grouped = items.groupBy { it.purchaseDate }
        val entries = grouped.entries.toList()
        buildList {
            entries.forEachIndexed { groupIdx, (date, dayItems) ->
                add(
                    TxLazyEntry.DateHeader(
                        key = "hdr_$date",
                        label = formatRelativeDayHeaderPtBr(date, today),
                        isFirstInCard = groupIdx == 0,
                    ),
                )
                dayItems.forEachIndexed { itemIdx, tx ->
                    val isLastInGroup = itemIdx == dayItems.lastIndex
                    val isLastInCard = groupIdx == entries.lastIndex && isLastInGroup
                    add(
                        TxLazyEntry.Row(
                            item = tx,
                            showBottomDivider = !isLastInGroup,
                            isLastInCard = isLastInCard,
                        ),
                    )
                }
            }
        }
    }
    val settleableItems = remember(items) { items.filter { it.canToggleSettlement } }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var selectionMode by remember(periodLabel, filter, advancedFilters, query) { mutableStateOf(false) }
    var selectedIds by remember(periodLabel, filter, advancedFilters, query) { mutableStateOf<Set<String>>(emptySet()) }
    val hasAnyFilter = filter != TransactionSettlementFilter.ALL || !advancedFilters.isDefault || query.isNotBlank()

    LaunchedEffect(settleableItems) {
        val validIds = settleableItems.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(validIds)
        if (validIds.isEmpty()) selectionMode = false
    }

    OpenMonetisPullToRefreshBox(
        indicatorTopPadding = contentPadding.calculateTopPadding(),
        isRefreshing = isLoading && items.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.Top,
        ) {
            item(key = "transactions_month_bar") {
                OpenMonetisFullWidthMonthBar(
                    label = periodLabel,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }

            // Search & settlement filter
            item(key = "transactions_search_filter") {
                Column(
                    modifier = Modifier.padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OpenMonetisTextField(
                        value = query,
                        onValueChange = onQueryChanged,
                        label = "",
                        placeholder = "Buscar lançamentos...",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.mutedForeground,
                            )
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { onQueryChanged("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Limpar busca",
                                        tint = colors.mutedForeground,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Advanced Filters button with active count badge (web parity)
                        val advActive = advancedFilters.activeCount > 0
                        val advBg = if (advActive) {
                            if (colors.isDark) colors.primary else colors.foreground
                        } else {
                            colors.card
                        }
                        val advFg = if (advActive) {
                            if (colors.isDark) colors.primaryForeground else colors.card
                        } else {
                            colors.foreground
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(advBg)
                                .then(
                                    if (!advActive) {
                                        Modifier.border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { showFiltersSheet = true }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Filtros",
                                tint = advFg,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (advActive) "Filtros (${advancedFilters.activeCount})" else "Filtros",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = advFg,
                            )
                        }

                        TransactionSettlementFilter.entries.forEach { option ->
                            val isSelected = option == filter
                            val activeBg = if (colors.isDark) colors.primary else colors.foreground
                            val activeText = if (colors.isDark) colors.primaryForeground else colors.card
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(if (isSelected) activeBg else colors.card)
                                    .then(
                                        if (!isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = colors.border,
                                                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectFilter(option) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) activeText else colors.mutedForeground,
                                )
                            }
                        }

                        if (settleableItems.isNotEmpty() && !selectionMode) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(colors.secondary)
                                    .clickable { selectionMode = true }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Checklist,
                                    contentDescription = "Selecionar em lote",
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

                        if (hasAnyFilter) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(colors.secondary)
                                    .clickable(onClick = onClearAllFilters)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = "Limpar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.destructive,
                                )
                            }
                        }
                    }
                }
            }

            if (selectionMode && settleableItems.isNotEmpty()) {
                item(key = "tx_batch_selection_bar") {
                    val selectedItems = settleableItems.filter { it.id in selectedIds }
                    val allSelected = selectedIds.size == settleableItems.size
                    OpenMonetisSurfaceCard(
                        modifier = Modifier.padding(bottom = 14.dp),
                        containerColor = colors.secondary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${selectedItems.size} selecionado(s)",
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
                                            selectedIds = if (allSelected) {
                                                emptySet()
                                            } else {
                                                settleableItems.map { it.id }.toSet()
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = if (allSelected) "Nenhum" else "Todos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.foreground,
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                        .background(if (selectedItems.isNotEmpty()) colors.success else colors.border)
                                        .clickable(enabled = selectedItems.isNotEmpty() && !isBatchSubmitting) {
                                            val targets = selectedItems
                                            selectedIds = emptySet()
                                            selectionMode = false
                                            onSettleBatch(targets, true)
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isBatchSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.card,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colors.card,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = "Dar baixa",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.card,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                        .background(colors.card)
                                        .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                        .clickable(enabled = selectedItems.isNotEmpty() && !isBatchSubmitting) {
                                            val targets = selectedItems
                                            selectedIds = emptySet()
                                            selectionMode = false
                                            onSettleBatch(targets, false)
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = if (selectedItems.isNotEmpty()) colors.foreground else colors.mutedForeground,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Pendente",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selectedItems.isNotEmpty()) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (items.isEmpty() && isLoading) {
                item(key = "tx_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.brand)
                    }
                }
            } else if (items.isEmpty() && errorMessage != null) {
                item(key = "tx_error") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
                        OpenMonetisSecondaryButton(
                            text = "Tentar novamente",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (items.isEmpty()) {
                item(key = "tx_empty") {
                    OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = colors.mutedForeground,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = "Nenhum lançamento",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.foreground,
                            )
                            Text(
                                text = if (query.isNotBlank()) "Sem resultados para \"$query\"." else "Sem movimentações neste mês.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedForeground,
                            )
                        }
                    }
                }
            } else {
                // Truly lazy unified card: only visible rows are composed while keeping seamless rounded card chrome
                val cardRadius = OpenMonetisRadii.Card
                val topShape = RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
                val bottomShape = RoundedCornerShape(bottomStart = cardRadius, bottomEnd = cardRadius)
                items(
                    items = flatRows,
                    key = { entry ->
                        when (entry) {
                            is TxLazyEntry.DateHeader -> entry.key
                            is TxLazyEntry.Row -> entry.item.id
                        }
                    },
                    contentType = { entry ->
                        when (entry) {
                            is TxLazyEntry.DateHeader -> "tx_date_header"
                            is TxLazyEntry.Row -> "tx_row"
                        }
                    },
                ) { entry ->
                    when (entry) {
                        is TxLazyEntry.DateHeader -> {
                            val shape = if (entry.isFirstInCard) topShape else androidx.compose.ui.graphics.RectangleShape
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(colors.card)
                                    .lazyGroupedCardBorder(
                                        isFirst = entry.isFirstInCard,
                                        isLast = false,
                                        cornerRadius = cardRadius,
                                        borderColor = colors.border,
                                    )
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = if (entry.isFirstInCard) 16.dp else 18.dp,
                                        bottom = 4.dp,
                                    ),
                            ) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = colors.mutedForeground,
                                )
                            }
                        }

                        is TxLazyEntry.Row -> {
                            val tx = entry.item
                            val isSelected = tx.id in selectedIds
                            val shape = if (entry.isLastInCard) bottomShape else androidx.compose.ui.graphics.RectangleShape
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(colors.card)
                                    .lazyGroupedCardBorder(
                                        isFirst = false,
                                        isLast = entry.isLastInCard,
                                        cornerRadius = cardRadius,
                                        borderColor = colors.border,
                                    )
                                    .padding(bottom = if (entry.isLastInCard) 8.dp else 0.dp),
                            ) {
                                TransactionListRow(
                                    item = tx,
                                    hideValues = hideValues,
                                    isSettling = settlingTransactionId == tx.id,
                                    selectionMode = selectionMode,
                                    isSelected = isSelected,
                                    onToggleSettlement = { onToggleSettlement(tx) },
                                    onClick = {
                                        if (selectionMode) {
                                            if (tx.canToggleSettlement) {
                                                val next = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                                selectedIds = next
                                                if (next.isEmpty()) selectionMode = false
                                            }
                                        } else {
                                            onOpenDetail(tx)
                                        }
                                    },
                                    onLongClick = if (tx.canToggleSettlement) {
                                        {
                                            val next = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                            selectedIds = next
                                            selectionMode = next.isNotEmpty()
                                        }
                                    } else {
                                        null
                                    },
                                )
                                if (entry.showBottomDivider) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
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

    if (showFiltersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFiltersSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            TransactionsFilterSheetContent(
                initial = advancedFilters,
                onApply = { next ->
                    showFiltersSheet = false
                    onUpdateAdvancedFilters(next)
                },
                onReset = {
                    showFiltersSheet = false
                    onClearAllFilters()
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionsFilterSheetContent(
    initial: TransactionAdvancedFilters,
    onApply: (TransactionAdvancedFilters) -> Unit,
    onReset: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var draft by remember(initial) { mutableStateOf(initial) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Filtros", style = MaterialTheme.typography.headlineSmall, color = colors.foreground)
            if (!draft.isDefault) {
                TextButton(onClick = onReset) {
                    Text("Limpar tudo", color = colors.destructive)
                }
            }
        }

        // Tipo
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tipo", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransactionTypeFilter.entries.forEach { opt ->
                    FilterOptionPill(
                        label = opt.label,
                        selected = draft.type == opt,
                        onClick = { draft = draft.copy(type = opt) },
                    )
                }
            }
        }

        // Condição
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Condição", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransactionConditionFilter.entries.forEach { opt ->
                    FilterOptionPill(
                        label = opt.label,
                        selected = draft.condition == opt,
                        onClick = { draft = draft.copy(condition = opt) },
                    )
                }
            }
        }

        // Meio de pagamento
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Meio de pagamento", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransactionPaymentMethodFilter.entries.forEach { opt ->
                    FilterOptionPill(
                        label = opt.label,
                        selected = draft.paymentMethod == opt,
                        onClick = { draft = draft.copy(paymentMethod = opt) },
                    )
                }
            }
        }

        // Ordenação
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ordenar por", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransactionSortOption.entries.forEach { opt ->
                    FilterOptionPill(
                        label = opt.label,
                        selected = draft.sort == opt,
                        onClick = { draft = draft.copy(sort = opt) },
                    )
                }
            }
        }

        // Flags extras (Divididos / Com anexo)
        OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Apenas lançamentos divididos", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Switch(
                    checked = draft.isDivided,
                    onCheckedChange = { draft = draft.copy(isDivided = it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.primaryForeground,
                        checkedTrackColor = colors.primary,
                    ),
                )
            }
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Apenas com comprovante", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Switch(
                    checked = draft.hasAttachments,
                    onCheckedChange = { draft = draft.copy(hasAttachments = it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.primaryForeground,
                        checkedTrackColor = colors.primary,
                    ),
                )
            }
        }

        OpenMonetisPrimaryButton(
            text = "Aplicar filtros",
            onClick = { onApply(draft) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun FilterOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val activeBg = if (colors.isDark) colors.primary else colors.foreground
    val activeFg = if (colors.isDark) colors.primaryForeground else colors.card
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(if (selected) activeBg else colors.background)
            .then(
                if (!selected) {
                    Modifier.border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) activeFg else colors.mutedForeground,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionListRow(
    item: TransactionItem,
    hideValues: Boolean,
    isSettling: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSettlement: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val isSettled = item.isSettled == true
    val amountColor = when (item.type) {
        "income" -> colors.success
        "transfer" -> colors.info
        else -> colors.foreground
    }
    val signedAmount = when (item.type) {
        "income" -> kotlin.math.abs(item.displayAmount)
        "expense" -> -kotlin.math.abs(item.displayAmount)
        else -> kotlin.math.abs(item.displayAmount)
    }

    val sourceName = item.cardName
        ?: item.accountName
        ?: if (item.sourceAccountName != null && item.destinationAccountName != null) {
            "${item.sourceAccountName} → ${item.destinationAccountName}"
        } else {
            null
        }
    val sourceLogo = item.cardLogo ?: item.accountLogo ?: item.sourceAccountLogo ?: item.destinationAccountLogo
    val installmentSuffix = if (item.currentInstallment != null && item.installmentCount != null) {
        "${item.currentInstallment}/${item.installmentCount}"
    } else {
        null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) Modifier.background(colors.brand.copy(alpha = 0.08f)) else Modifier,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selectionMode && item.canToggleSettlement) {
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
        if (item.canToggleSettlement && !selectionMode) {
            EstablishmentWithSettlementBadge(
                name = item.name,
                categoryIcon = item.categoryIcon,
                isSettled = isSettled,
                isSettling = isSettling,
                onClick = {
                    onToggleSettlement()
                },
            )
        } else {
            OpenMonetisEstablishmentLogo(
                name = item.name,
                categoryIcon = item.categoryIcon,
                size = 40.dp,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OpenMonetisTransactionSubline(
                prefixText = item.categoryName,
                sourceName = sourceName,
                sourceLogo = sourceLogo,
                isCardSource = item.cardId != null || item.cardName != null,
                suffixText = installmentSuffix,
            )
        }

        OpenMonetisMoneyText(
            amount = signedAmount,
            style = MaterialTheme.typography.titleSmall,
            color = amountColor,
            hideValues = hideValues,
            showPlusSign = item.type == "income",
            animateChanges = false,
        )
    }
}

@Composable
private fun EstablishmentWithSettlementBadge(
    name: String,
    categoryIcon: String?,
    isSettled: Boolean,
    isSettling: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val badgeBg = when {
        isSettling -> colors.card
        isSettled -> colors.success
        else -> colors.warning
    }

    Box(
        modifier = Modifier
            .size(42.dp)
            .clickable(
                enabled = !isSettling,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        OpenMonetisEstablishmentLogo(
            name = name,
            categoryIcon = categoryIcon,
            size = 40.dp,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(18.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(1.dp, colors.card, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isSettling -> CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.6.dp,
                    color = colors.brand,
                )
                isSettled -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Pago",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
                else -> Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Em aberto",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

private fun Modifier.lazyGroupedCardBorder(
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp,
    borderColor: Color,
    strokeWidth: Dp = 1.dp,
): Modifier = this.drawWithCache {
    val strokePx = strokeWidth.toPx()
    val half = strokePx / 2f
    val w = size.width
    val h = size.height
    val r = cornerRadius.toPx().coerceAtMost(minOf(w / 2f, h))
    val stroke = Stroke(width = strokePx)

    val path = if (isFirst || isLast) {
        Path().apply {
            when {
                isFirst && isLast -> {
                    val safeR = cornerRadius.toPx().coerceAtMost(minOf(w / 2f, h / 2f))
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = half,
                            top = half,
                            right = w - half,
                            bottom = h - half,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(safeR, safeR),
                        ),
                    )
                }
                isFirst -> {
                    moveTo(half, h)
                    lineTo(half, r)
                    arcTo(
                        rect = Rect(half, half, 2 * r - half, 2 * r - half),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                    lineTo(w - r, half)
                    arcTo(
                        rect = Rect(w - 2 * r + half, half, w - half, 2 * r - half),
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                    lineTo(w - half, h)
                }
                else -> {
                    moveTo(half, 0f)
                    lineTo(half, h - r)
                    arcTo(
                        rect = Rect(half, h - 2 * r + half, 2 * r - half, h - half),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                    lineTo(w - r, h - half)
                    arcTo(
                        rect = Rect(w - 2 * r + half, h - 2 * r + half, w - half, h - half),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                    lineTo(w - half, 0f)
                }
            }
        }
    } else {
        null
    }

    onDrawWithContent {
        drawContent()
        if (path != null) {
            drawPath(path = path, color = borderColor, style = stroke)
        } else {
            drawLine(
                color = borderColor,
                start = Offset(half, 0f),
                end = Offset(half, h),
                strokeWidth = strokePx,
            )
            drawLine(
                color = borderColor,
                start = Offset(w - half, 0f),
                end = Offset(w - half, h),
                strokeWidth = strokePx,
            )
        }
    }
}

private sealed interface TxLazyEntry {
    data class DateHeader(
        val key: String,
        val label: String,
        val isFirstInCard: Boolean,
    ) : TxLazyEntry

    data class Row(
        val item: TransactionItem,
        val showBottomDivider: Boolean,
        val isLastInCard: Boolean,
    ) : TxLazyEntry
}

private fun formatRelativeDayHeaderPtBr(
    isoDate: String,
    today: LocalDate = LocalDate.now(),
): String {
    val parsed = runCatching { LocalDate.parse(isoDate.take(10)) }.getOrNull()
        ?: return MoneyFormatter.formatCompactDatePtBr(isoDate).uppercase(Locale.forLanguageTag("pt-BR"))
    return when (parsed) {
        today -> "HOJE"
        today.minusDays(1) -> "ONTEM"
        else -> MoneyFormatter.formatCompactDatePtBr(isoDate).uppercase(Locale.forLanguageTag("pt-BR"))
    }
}
