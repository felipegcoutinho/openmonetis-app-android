package com.openmonetis.feature.home.organization

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.OrganizationRepository
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisTransactionSubline
import com.openmonetis.core.designsystem.components.OpenMonetisFullWidthMonthBar
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.TagItem
import com.openmonetis.core.model.TagReportEntry
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.UpdateTagPayload
import com.openmonetis.core.model.YearMonthPeriod
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

data class TagsUiState(
    val period: YearMonthPeriod = YearMonthPeriod.current(),
    val tags: List<TagItem> = emptyList(),
    val reportByTagId: Map<String, TagReportEntry> = emptyMap(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val selectedTag: TagItem? = null,
    val selectedTagTransactions: List<TransactionItem> = emptyList(),
    val isLoadingDetail: Boolean = false,
)

class TagsViewModel(
    private val organizationRepository: OrganizationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TagsUiState())
    val uiState: StateFlow<TagsUiState> = _uiState.asStateFlow()

    private var detailJob: Job? = null

    init {
        loadTags()
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun previousMonth() {
        val next = _uiState.value.period.previous()
        _uiState.update { it.copy(period = next) }
        loadTags(next)
        _uiState.value.selectedTag?.let { loadTagTransactions(it, next) }
    }

    fun nextMonth() {
        val next = _uiState.value.period.next()
        _uiState.update { it.copy(period = next) }
        loadTags(next)
        _uiState.value.selectedTag?.let { loadTagTransactions(it, next) }
    }

    fun openTagDetail(tag: TagItem) {
        _uiState.update {
            it.copy(
                selectedTag = tag,
                selectedTagTransactions = emptyList(),
                isLoadingDetail = true,
            )
        }
        loadTagTransactions(tag, _uiState.value.period)
    }

    fun dismissTagDetail() {
        detailJob?.cancel()
        _uiState.update {
            it.copy(selectedTag = null, selectedTagTransactions = emptyList(), isLoadingDetail = false)
        }
    }

    private fun loadTagTransactions(tag: TagItem, period: YearMonthPeriod) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true) }
            val result = organizationRepository.fetchTagTransactions(tag.id, period.apiValue)
            _uiState.update { state ->
                if (state.selectedTag?.id != tag.id) return@update state
                state.copy(
                    selectedTagTransactions = (result as? AppResult.Success)?.data?.items ?: emptyList(),
                    isLoadingDetail = false,
                )
            }
        }
    }

    fun loadTags(period: YearMonthPeriod = _uiState.value.period) {
        viewModelScope.launch {
            val cached = organizationRepository.readCachedTagsBundle(period.apiValue)
            if (cached != null) {
                _uiState.update {
                    it.copy(
                        tags = cached.tags,
                        reportByTagId = cached.report.items.associateBy { entry -> entry.tagId },
                    )
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val result = organizationRepository.refreshTagsWithReport(period.apiValue)
            val error = result.error
            _uiState.update {
                it.copy(
                    tags = result.data?.tags ?: it.tags,
                    reportByTagId = result.data?.report?.items?.associateBy { entry -> entry.tagId }
                        ?: it.reportByTagId,
                    isLoading = false,
                    isOffline = result.fromCache && error != null,
                    errorMessage = if (result.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun saveTag(
        editing: TagItem?,
        name: String,
        color: String,
        status: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (editing == null) {
                organizationRepository.createTag(name, color)
            } else {
                organizationRepository.updateTag(
                    editing.id,
                    UpdateTagPayload(name = name, color = color, status = status),
                )
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (editing == null) "Etiqueta criada." else "Etiqueta atualizada.",
                        )
                    }
                    onDone()
                    loadTags()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteTag(tag: TagItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = organizationRepository.deleteTag(tag.id)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Etiqueta excluída.") }
                    onDone()
                    loadTags()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(result.error),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
    viewModel: TagsViewModel,
    onBack: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit = {},
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<TagItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedColorFilter by remember { mutableStateOf<String?>(null) }

    val availableColors = remember(uiState.tags) {
        uiState.tags.mapNotNull { it.color?.takeIf { c -> c.isNotBlank() } }.distinct()
    }
    val filteredTags = remember(uiState.tags, searchQuery, selectedColorFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.tags.filter { tag ->
            val matchesColor = selectedColorFilter == null || tag.color == selectedColorFilter
            val matchesQuery = q.isEmpty() || tag.name.lowercase().contains(q)
            matchesColor && matchesQuery
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
            isRefreshing = uiState.isLoading && uiState.tags.isNotEmpty(),
            onRefresh = { viewModel.loadTags() },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 96.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "tags_month_bar") {
                    OpenMonetisFullWidthMonthBar(
                        label = uiState.period.fullLabelPtBr(),
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
                    )
                }

                item(key = "tags_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OpenMonetisTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "",
                            placeholder = "Buscar etiquetas...",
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
                        if (availableColors.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val allSelected = selectedColorFilter == null
                                val activeBg = if (colors.isDark) colors.primary else colors.foreground
                                val activeFg = if (colors.isDark) colors.primaryForeground else colors.card
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(if (allSelected) activeBg else colors.card)
                                        .then(
                                            if (!allSelected) {
                                                Modifier.border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { selectedColorFilter = null }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "Todas",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (allSelected) activeFg else colors.mutedForeground,
                                    )
                                }
                                availableColors.forEach { colorKey ->
                                    val chosen = selectedColorFilter == colorKey
                                    val dot = tagColorValue(colorKey)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(if (chosen) dot.copy(alpha = 0.22f) else colors.card)
                                            .border(
                                                width = if (chosen) 1.5.dp else 1.dp,
                                                color = if (chosen) dot else colors.border,
                                                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                            )
                                            .clickable { selectedColorFilter = if (chosen) null else colorKey }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dot))
                                        Text(
                                            text = tagColorLabelPtBr(colorKey),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.foreground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.tags.isEmpty() && uiState.isLoading) {
                    item(key = "tags_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (uiState.tags.isEmpty() && uiState.errorMessage != null) {
                    item(key = "tags_error") {
                        OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                    }
                } else if (filteredTags.isEmpty()) {
                    item(key = "tags_empty") {
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (uiState.tags.isNotEmpty()) "Nenhuma etiqueta encontrada" else "Nenhuma etiqueta criada",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.foreground,
                                )
                                Text("Agrupe lançamentos por viagem, projeto ou assunto.", style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground)
                            }
                        }
                    }
                } else {
                    items(items = filteredTags, key = { it.id }) { tag ->
                        val report = uiState.reportByTagId[tag.id]
                        val dotColor = tagColorValue(tag.color)
                        OpenMonetisSurfaceCard(
                            modifier = Modifier.clickable { viewModel.openTagDetail(tag) },
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(dotColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tag.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            val count = report?.transactionCount ?: 0
                                            append(if (count == 1) "1 lançamento" else "$count lançamentos")
                                            if (tag.status != "active") append(" · Inativa")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedForeground,
                                    )
                                }
                                if (report != null && (report.expenses > 0 || report.income > 0)) {
                                    OpenMonetisMoneyText(
                                        amount = if (report.expenses > 0 && report.income == 0.0) -report.expenses else report.balance,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (report.balance >= 0 && report.income > 0) colors.success else colors.foreground,
                                        animateChanges = false,
                                    )
                                }
                            }
                            if (report != null && report.income > 0 && report.expenses > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = colors.border)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Entradas: ${com.openmonetis.core.model.MoneyFormatter.formatBrl(report.income)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.success,
                                    )
                                    Text(
                                        text = "Saídas: ${com.openmonetis.core.model.MoneyFormatter.formatBrl(report.expenses)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.destructive,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Etiquetas",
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
            actions = {
                if (uiState.isOffline) OpenMonetisOfflinePill()
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        FloatingActionButton(
            onClick = {
                editingTag = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Nova etiqueta", modifier = Modifier.size(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    val selectedTag = uiState.selectedTag
    if (selectedTag != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissTagDetail,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            TagDetailSheetContent(
                tag = selectedTag,
                period = uiState.period,
                report = uiState.reportByTagId[selectedTag.id],
                transactions = uiState.selectedTagTransactions,
                isLoading = uiState.isLoadingDetail,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onEdit = {
                    viewModel.dismissTagDetail()
                    editingTag = selectedTag
                    showEditor = true
                },
                onTransactionClick = { tx ->
                    viewModel.dismissTagDetail()
                    onTransactionClick(tx)
                },
            )
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            TagEditorSheet(
                editing = editingTag,
                isSubmitting = uiState.isSubmitting,
                onSave = { name, color, status ->
                    viewModel.saveTag(editingTag, name, color, status) {
                        showEditor = false
                    }
                },
                onDelete = { tag ->
                    viewModel.deleteTag(tag) {
                        showEditor = false
                    }
                },
            )
        }
    }
}

@Composable
private fun TagDetailSheetContent(
    tag: TagItem,
    period: YearMonthPeriod,
    report: TagReportEntry?,
    transactions: List<TransactionItem>,
    isLoading: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEdit: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val dotColor = tagColorValue(tag.color)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(dotColor))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "#${tag.name}",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (tag.status == "active") "Etiqueta ativa" else "Etiqueta inativa",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar etiqueta", tint = colors.foreground)
            }
        }

        OpenMonetisFullWidthMonthBar(
            label = period.fullLabelPtBr(),
            onPrevious = onPreviousMonth,
            onNext = onNextMonth,
        )

        OpenMonetisSurfaceCard(
            containerColor = colors.background,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Receitas", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = report?.income ?: 0.0,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.success,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Despesas", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    OpenMonetisMoneyText(
                        amount = report?.expenses ?: 0.0,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.destructive,
                        animateChanges = false,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Saldo", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    val bal = report?.balance ?: 0.0
                    OpenMonetisMoneyText(
                        amount = bal,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (bal >= 0.0) colors.success else colors.foreground,
                        animateChanges = false,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Lançamentos em ${period.shortLabelPtBr()} (${transactions.size})",
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            OpenMonetisSurfaceCard(
                containerColor = colors.background,
                contentPadding = PaddingValues(0.dp),
            ) {
                when {
                    isLoading && transactions.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.brand)
                        }
                    }
                    transactions.isEmpty() -> {
                        Text(
                            text = "Nenhum lançamento com esta etiqueta em ${period.shortLabelPtBr()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                    else -> {
                        transactions.forEachIndexed { idx, tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTransactionClick(tx) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OpenMonetisEstablishmentLogo(
                                    name = tx.name,
                                    categoryIcon = tx.categoryIcon,
                                    size = 38.dp,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tx.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    OpenMonetisTransactionSubline(
                                        prefixText = MoneyFormatter.formatCompactDatePtBr(tx.purchaseDate),
                                        sourceName = tx.cardName ?: tx.accountName,
                                        sourceLogo = tx.cardLogo ?: tx.accountLogo ?: tx.sourceAccountLogo,
                                        isCardSource = tx.cardId != null || tx.cardName != null,
                                    )
                                }
                                OpenMonetisMoneyText(
                                    amount = if (tx.type == "expense") -abs(tx.displayAmount) else abs(tx.displayAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (tx.type == "income") colors.success else colors.foreground,
                                    animateChanges = false,
                                )
                            }
                            if (idx < transactions.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(start = 62.dp, end = 14.dp), color = colors.border)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TagEditorSheet(
    editing: TagItem?,
    isSubmitting: Boolean,
    onSave: (name: String, color: String, status: String) -> Unit,
    onDelete: (TagItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var color by remember(editing?.id) { mutableStateOf(editing?.color ?: "neutral") }
    var isActive by remember(editing?.id) { mutableStateOf(editing?.status != "inactive") }
    var localError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val colorOptions = listOf("neutral", "green", "blue", "purple", "orange", "yellow", "red")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = if (editing == null) "Nova etiqueta" else "Editar etiqueta",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = "Nome",
            placeholder = "Ex.: Viagem, Reforma, Trabalho",
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cor", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                colorOptions.forEach { key ->
                    val swatch = tagColorValue(key)
                    val selected = color == key
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) colors.foreground else colors.border,
                                shape = CircleShape,
                            )
                            .clickable { color = key }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(swatch),
                        )
                    }
                }
            }
        }

        if (editing != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Etiqueta ativa", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.primaryForeground,
                        checkedTrackColor = colors.primary,
                    ),
                )
            }
        }

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = if (isSubmitting) "Salvando..." else if (editing == null) "Criar etiqueta" else "Salvar alterações",
            loading = isSubmitting,
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    localError = "Informe o nome da etiqueta."
                    return@OpenMonetisPrimaryButton
                }
                onSave(trimmed, color, if (isActive) "active" else "inactive")
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (editing != null) {
            OpenMonetisSecondaryButton(
                text = "Excluir etiqueta",
                onClick = { confirmDelete = true },
                enabled = !isSubmitting,
                leadingIcon = Icons.Outlined.DeleteOutline,
                contentColor = colors.destructive,
                borderColor = colors.destructive.copy(alpha = 0.36f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }

    if (confirmDelete && editing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir etiqueta?") },
            text = { Text("\"${editing.name}\" será removida de todos os lançamentos vinculados.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(editing)
                    },
                ) {
                    Text("Excluir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            },
        )
    }
}

private fun tagColorValue(key: String): Color = when (key) {
    "orange" -> Color(0xFFEA580C)
    "blue" -> Color(0xFF2563EB)
    "green" -> Color(0xFF16A34A)
    "purple" -> Color(0xFF9333EA)
    "yellow" -> Color(0xFFCA8A04)
    "red" -> Color(0xFFDC2626)
    else -> Color(0xFF6B7280)
}

private fun tagColorLabelPtBr(key: String): String = when (key) {
    "orange" -> "Laranja"
    "blue" -> "Azul"
    "green" -> "Verde"
    "purple" -> "Roxo"
    "yellow" -> "Amarelo"
    "red" -> "Vermelho"
    else -> "Cinza"
}
