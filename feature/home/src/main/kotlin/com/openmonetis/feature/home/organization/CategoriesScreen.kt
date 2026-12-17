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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.BudgetItem
import com.openmonetis.core.model.CategoryItem
import com.openmonetis.core.model.CategoryTrendEntry
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.UpsertCategoryPayload
import com.openmonetis.core.model.YearMonthPeriod
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

data class CategoriesUiState(
    val period: YearMonthPeriod = YearMonthPeriod.current(),
    val selectedType: String = "expense",
    val query: String = "",
    val categories: List<CategoryItem> = emptyList(),
    val people: List<PersonItem> = emptyList(),
    val monthAmountByCategoryId: Map<String, Double> = emptyMap(),
    val budgetByCategoryId: Map<String, BudgetItem> = emptyMap(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,

    // Internal category detail panel
    val selectedCategory: CategoryItem? = null,
    val selectedPersonScope: String = "admin",
    val selectedCategoryTrend: CategoryTrendEntry? = null,
    val selectedCategoryTransactions: List<TransactionItem> = emptyList(),
    val isLoadingDetail: Boolean = false,
    val detailErrorMessage: String? = null,
)

class CategoriesViewModel(
    private val organizationRepository: OrganizationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    private var detailJob: Job? = null

    init {
        loadCategories()
    }

    fun selectType(type: String) = _uiState.update { it.copy(selectedType = type) }
    fun onQueryChanged(query: String) = _uiState.update { it.copy(query = query) }
    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun previousMonth() {
        val nextPeriod = _uiState.value.period.previous()
        _uiState.update { it.copy(period = nextPeriod) }
        loadCategories(period = nextPeriod)
        _uiState.value.selectedCategory?.let { cat ->
            loadCategoryDetail(cat, nextPeriod, _uiState.value.selectedPersonScope)
        }
    }

    fun nextMonth() {
        val nextPeriod = _uiState.value.period.next()
        _uiState.update { it.copy(period = nextPeriod) }
        loadCategories(period = nextPeriod)
        _uiState.value.selectedCategory?.let { cat ->
            loadCategoryDetail(cat, nextPeriod, _uiState.value.selectedPersonScope)
        }
    }

    fun syncPeriodAndType(period: YearMonthPeriod?, type: String?) {
        val targetPeriod = period ?: _uiState.value.period
        val targetType = type ?: _uiState.value.selectedType
        if (_uiState.value.period != targetPeriod || _uiState.value.selectedType != targetType) {
            _uiState.update { it.copy(period = targetPeriod, selectedType = targetType) }
            if (period != null) loadCategories(period = targetPeriod)
        }
    }

    fun loadCategories(period: YearMonthPeriod = _uiState.value.period) {
        viewModelScope.launch {
            val cached = organizationRepository.readCachedCategories()
            val cachedPeople = organizationRepository.readCachedPeople()
            if (cached != null || cachedPeople != null) {
                _uiState.update {
                    it.copy(
                        categories = cached ?: it.categories,
                        people = cachedPeople ?: it.people,
                    )
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val (categoriesResult, breakdownResult, budgetsResult, peopleResult) = coroutineScope {
                val catDef = async { organizationRepository.refreshCategories() }
                val breakdownDef = async { organizationRepository.fetchCategoryMonthBreakdown(period.apiValue) }
                val budgetsDef = async { organizationRepository.fetchCategoryBudgets(period.apiValue) }
                val peopleDef = async { organizationRepository.refreshPeople() }
                Quad(catDef.await(), breakdownDef.await(), budgetsDef.await(), peopleDef.await())
            }

            val breakdown = (breakdownResult as? AppResult.Success)?.data
            val amountMap = buildMap<String, Double> {
                breakdown?.expenses?.forEach { put(it.categoryId, it.amount) }
                breakdown?.income?.forEach { put(it.categoryId, it.amount) }
            }
            val budgetMap = (budgetsResult as? AppResult.Success)?.data?.items
                ?.associateBy { it.categoryId }
                ?: emptyMap()

            val error = categoriesResult.error
            _uiState.update { state ->
                val updatedCategories = categoriesResult.data ?: state.categories
                val refreshedSelected = state.selectedCategory?.let { current ->
                    updatedCategories.firstOrNull { it.id == current.id } ?: current
                }
                state.copy(
                    categories = updatedCategories,
                    people = peopleResult.data ?: state.people,
                    monthAmountByCategoryId = if (breakdown != null) amountMap else state.monthAmountByCategoryId,
                    budgetByCategoryId = if (budgetsResult is AppResult.Success) budgetMap else state.budgetByCategoryId,
                    selectedCategory = refreshedSelected,
                    isLoading = false,
                    isOffline = categoriesResult.fromCache && error != null,
                    errorMessage = if (categoriesResult.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun openCategoryDetail(category: CategoryItem) {
        val period = _uiState.value.period
        val scope = _uiState.value.selectedPersonScope
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedCategoryTrend = null,
                selectedCategoryTransactions = emptyList(),
                isLoadingDetail = true,
                detailErrorMessage = null,
            )
        }
        loadCategoryDetail(category, period, scope)
    }

    fun dismissCategoryDetail() {
        detailJob?.cancel()
        _uiState.update {
            it.copy(
                selectedCategory = null,
                selectedCategoryTrend = null,
                selectedCategoryTransactions = emptyList(),
                isLoadingDetail = false,
                detailErrorMessage = null,
            )
        }
    }

    fun selectDetailPersonScope(scope: String) {
        val cat = _uiState.value.selectedCategory ?: return
        _uiState.update { it.copy(selectedPersonScope = scope) }
        loadCategoryDetail(cat, _uiState.value.period, scope)
    }

    private fun loadCategoryDetail(
        category: CategoryItem,
        period: YearMonthPeriod,
        personScope: String,
    ) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, detailErrorMessage = null) }

            val people = _uiState.value.people.ifEmpty {
                organizationRepository.readCachedPeople().orEmpty()
            }
            val personIdFilter = when (personScope) {
                "all" -> null
                "admin" -> people.firstOrNull { it.isAdmin }?.id
                else -> personScope
            }

            val (trendsResult, txResult) = coroutineScope {
                val trendsDef = async {
                    organizationRepository.fetchCategoryTrends(
                        categoryId = category.id,
                        period = period.apiValue,
                        personScope = personScope,
                    )
                }
                val txDef = async {
                    organizationRepository.fetchCategoryTransactions(
                        categoryId = category.id,
                        period = period.apiValue,
                        personId = personIdFilter,
                    )
                }
                trendsDef.await() to txDef.await()
            }

            val trendEntry = (trendsResult as? AppResult.Success)?.data?.categories
                ?.firstOrNull { it.categoryId == category.id }
            val transactions = (txResult as? AppResult.Success)?.data?.items ?: emptyList()
            val error = (trendsResult as? AppResult.Failure)?.error
                ?: (txResult as? AppResult.Failure)?.error

            _uiState.update { state ->
                if (state.selectedCategory?.id != category.id) return@update state
                state.copy(
                    selectedCategoryTrend = trendEntry,
                    selectedCategoryTransactions = transactions,
                    isLoadingDetail = false,
                    detailErrorMessage = if (trendEntry == null && transactions.isEmpty() && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun saveCategory(editing: CategoryItem?, payload: UpsertCategoryPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (editing == null) {
                organizationRepository.createCategory(payload)
            } else {
                organizationRepository.updateCategory(editing.id, payload)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (editing == null) "Categoria criada." else "Categoria atualizada.",
                        )
                    }
                    onDone()
                    loadCategories()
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

    fun deleteCategory(category: CategoryItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = organizationRepository.deleteCategory(category.id)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            selectedCategory = if (state.selectedCategory?.id == category.id) null else state.selectedCategory,
                            feedbackMessage = "Categoria excluída.",
                        )
                    }
                    onDone()
                    loadCategories()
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

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit = {},
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
    focusCategoryId: String? = null,
    focusCategoryType: String? = null,
    focusPeriod: YearMonthPeriod? = null,
    onFocusCategoryConsumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var preselectedParentId by remember { mutableStateOf<String?>(null) }
    var expandedParentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryItem?>(null) }

    LaunchedEffect(focusCategoryId, uiState.categories) {
        val targetId = focusCategoryId ?: return@LaunchedEffect
        viewModel.syncPeriodAndType(focusPeriod, focusCategoryType)
        val match = uiState.categories.firstOrNull { it.id == targetId }
        if (match != null) {
            viewModel.openCategoryDetail(match)
            onFocusCategoryConsumed()
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val expenseCount = remember(uiState.categories) { uiState.categories.count { it.type == "expense" } }
    val incomeCount = remember(uiState.categories) { uiState.categories.count { it.type == "income" } }

    val filteredByType = remember(uiState.categories, uiState.selectedType, uiState.query) {
        val q = uiState.query.trim().lowercase()
        uiState.categories.filter { cat ->
            cat.type == uiState.selectedType &&
                (q.isEmpty() || cat.name.lowercase().contains(q) || (cat.parentName?.lowercase()?.contains(q) == true))
        }
    }

    val parentGroups = remember(filteredByType) {
        val roots = filteredByType.filter { it.parentId == null }.sortedBy { it.name.lowercase() }
        val childrenByParent = filteredByType.filter { it.parentId != null }.groupBy { it.parentId!! }
        val knownParentIds = roots.map { it.id }.toSet()
        val orphans = filteredByType.filter { it.parentId != null && it.parentId !in knownParentIds }
        roots.map { root -> root to (childrenByParent[root.id].orEmpty().sortedBy { it.name.lowercase() }) } +
            orphans.map { it to emptyList() }
    }

    val periodTotalForType = remember(parentGroups, uiState.monthAmountByCategoryId) {
        parentGroups.sumOf { (root, _) -> uiState.monthAmountByCategoryId[root.id] ?: 0.0 }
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
            isRefreshing = uiState.isLoading && uiState.categories.isNotEmpty(),
            onRefresh = { viewModel.loadCategories() },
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "categories_month_bar") {
                    OpenMonetisFullWidthMonthBar(
                        label = uiState.period.fullLabelPtBr(),
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
                    )
                }

                item(key = "categories_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                "expense" to "Despesas ($expenseCount)",
                                "income" to "Receitas ($incomeCount)",
                            ).forEach { (typeVal, label) ->
                                val selected = uiState.selectedType == typeVal
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(innerRadius))
                                        .background(if (selected) colors.card else colors.secondary)
                                        .then(
                                            if (selected) {
                                                Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { viewModel.selectType(typeVal) }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }

                        OpenMonetisTextField(
                            value = uiState.query,
                            onValueChange = viewModel::onQueryChanged,
                            label = "",
                            placeholder = "Buscar categorias...",
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.mutedForeground)
                            },
                            trailingIcon = if (uiState.query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.onQueryChanged("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Limpar", tint = colors.mutedForeground)
                                    }
                                }
                            } else {
                                null
                            },
                        )

                        if (parentGroups.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (uiState.selectedType == "expense") {
                                        "Total gasto em ${uiState.period.shortLabelPtBr()}"
                                    } else {
                                        "Total recebido em ${uiState.period.shortLabelPtBr()}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                                OpenMonetisMoneyText(
                                    amount = periodTotalForType,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (uiState.selectedType == "income") colors.success else colors.foreground,
                                    animateChanges = false,
                                )
                            }
                        }
                    }
                }

                if (uiState.categories.isEmpty() && uiState.isLoading) {
                    item(key = "cat_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (uiState.categories.isEmpty() && uiState.errorMessage != null) {
                    item(key = "cat_error") {
                        OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                    }
                } else if (parentGroups.isEmpty()) {
                    item(key = "cat_empty") {
                        val isSearching = uiState.query.isNotBlank()
                        OpenMonetisEmptyState(
                            icon = Icons.Outlined.Sell,
                            title = if (isSearching) "Nenhuma categoria encontrada" else "Nenhuma categoria nesta lista",
                            message = if (isSearching) {
                                "Confira a grafia ou busque por outro nome."
                            } else {
                                "Categorias organizam seus gastos e receitas e alimentam os orçamentos."
                            },
                            actionLabel = if (isSearching) null else "Criar categoria",
                            actionIcon = Icons.Outlined.Add,
                            onAction = {
                                editingCategory = null
                                preselectedParentId = null
                                showEditor = true
                            },
                        )
                    }
                } else {
                    items(items = parentGroups, key = { it.first.id }) { (root, children) ->
                        val isExpanded = uiState.query.isNotBlank() || root.id in expandedParentIds
                        val monthAmount = uiState.monthAmountByCategoryId[root.id] ?: 0.0
                        val budget = uiState.budgetByCategoryId[root.id]

                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                            CategoryGroupRow(
                                category = root,
                                childrenCount = children.size,
                                isExpanded = isExpanded,
                                monthAmount = monthAmount,
                                budget = budget,
                                onToggleExpand = {
                                    expandedParentIds = if (root.id in expandedParentIds) {
                                        expandedParentIds - root.id
                                    } else {
                                        expandedParentIds + root.id
                                    }
                                },
                                onClick = { viewModel.openCategoryDetail(root) },
                                onEdit = {
                                    editingCategory = root
                                    preselectedParentId = null
                                    showEditor = true
                                },
                                onAddSubcategory = {
                                    editingCategory = null
                                    preselectedParentId = root.id
                                    showEditor = true
                                },
                                onDelete = { pendingDeleteCategory = root },
                            )

                            AnimatedVisibility(visible = isExpanded && children.isNotEmpty()) {
                                Column {
                                    children.forEach { child ->
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 54.dp, end = 16.dp),
                                            color = colors.border,
                                        )
                                        SubcategoryRow(
                                            category = child,
                                            onClick = { viewModel.openCategoryDetail(child) },
                                            onEdit = {
                                                editingCategory = child
                                                preselectedParentId = null
                                                showEditor = true
                                            },
                                            onDelete = { pendingDeleteCategory = child },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Categorias",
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
            actions = { if (uiState.isOffline) OpenMonetisOfflinePill() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        FloatingActionButton(
            onClick = {
                editingCategory = null
                preselectedParentId = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Nova categoria", modifier = Modifier.size(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    // Internal Category Detail Panel (Summary, Trend, Person Scope, Subcategories, Transactions)
    val selectedCategory = uiState.selectedCategory
    if (selectedCategory != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissCategoryDetail,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            CategoryDetailSheetContent(
                category = selectedCategory,
                allCategories = uiState.categories,
                period = uiState.period,
                people = uiState.people,
                personScope = uiState.selectedPersonScope,
                trend = uiState.selectedCategoryTrend,
                budget = uiState.budgetByCategoryId[selectedCategory.id],
                transactions = uiState.selectedCategoryTransactions,
                isLoading = uiState.isLoadingDetail,
                errorMessage = uiState.detailErrorMessage,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onSelectPersonScope = viewModel::selectDetailPersonScope,
                onSelectSubcategory = { subId ->
                    uiState.categories.firstOrNull { it.id == subId }?.let { sub ->
                        viewModel.openCategoryDetail(sub)
                    }
                },
                onTransactionClick = { tx ->
                    viewModel.dismissCategoryDetail()
                    onTransactionClick(tx)
                },
                onEdit = {
                    viewModel.dismissCategoryDetail()
                    editingCategory = selectedCategory
                    preselectedParentId = null
                    showEditor = true
                },
                onAddSubcategory = if (selectedCategory.parentId == null && !selectedCategory.isSystem) {
                    {
                        viewModel.dismissCategoryDetail()
                        editingCategory = null
                        preselectedParentId = selectedCategory.id
                        showEditor = true
                    }
                } else {
                    null
                },
                onDelete = if (!selectedCategory.isSystem) {
                    { pendingDeleteCategory = selectedCategory }
                } else {
                    null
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
            CategoryEditorSheet(
                editing = editingCategory,
                preselectedParentId = preselectedParentId,
                defaultType = uiState.selectedType,
                availableParents = uiState.categories.filter {
                    it.parentId == null && it.id != editingCategory?.id
                },
                isSubmitting = uiState.isSubmitting,
                onSave = { payload ->
                    viewModel.saveCategory(editingCategory, payload) {
                        showEditor = false
                        preselectedParentId = null
                    }
                },
                onDelete = { category ->
                    viewModel.deleteCategory(category) {
                        showEditor = false
                    }
                },
            )
        }
    }

    val toDelete = pendingDeleteCategory
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            containerColor = colors.card,
            title = { Text(if (toDelete.parentId != null) "Excluir subcategoria?" else "Excluir categoria?") },
            text = {
                Text("\"${toDelete.name}\" será excluída se não possuir subcategorias, orçamentos ou lançamentos vinculados.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCategory = null
                        viewModel.deleteCategory(toDelete) {}
                    },
                ) {
                    Text("Excluir", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

@Composable
private fun CategoryGroupRow(
    category: CategoryItem,
    childrenCount: Int,
    isExpanded: Boolean,
    monthAmount: Double,
    budget: BudgetItem?,
    onToggleExpand: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onAddSubcategory: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sell,
                    contentDescription = null,
                    tint = colors.brandStrong,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (childrenCount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                            .clickable(onClick = onToggleExpand)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "$childrenCount ${if (childrenCount == 1) "subcategoria" else "subcategorias"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isExpanded) "Recolher" else "Expandir",
                            tint = colors.mutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                when {
                    budget != null -> {
                        OpenMonetisMoneyText(
                            amount = budget.committedAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = when (budget.status) {
                                "exceeded" -> colors.destructive
                                "warning" -> colors.warning
                                else -> colors.foreground
                            },
                            animateChanges = false,
                        )
                        Text(
                            text = "de ${MoneyFormatter.formatBrl(budget.amount)}",
                            style = MaterialTheme.typography.labelSmall.asTabularMono(),
                            color = colors.mutedForeground,
                        )
                    }
                    monthAmount > 0.004 -> {
                        OpenMonetisMoneyText(
                            amount = monthAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (category.type == "income") colors.success else colors.foreground,
                            animateChanges = false,
                        )
                    }
                    else -> {
                        Text(
                            text = "Sem movimento",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
            }

            if (category.isSystem) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Categoria do sistema",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Ações da categoria",
                            tint = colors.mutedForeground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.card,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Nova subcategoria") },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onAddSubcategory()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Excluir", color = colors.destructive) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.destructive,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }

        if (budget != null) {
            OpenMonetisTickProgressBar(
                progress = (budget.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f),
                fillColor = when (budget.status) {
                    "exceeded" -> colors.destructive
                    "warning" -> colors.warning
                    else -> colors.brand
                },
                height = 7.dp,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun SubcategoryRow(
    category: CategoryItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 32.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.SubdirectoryArrowRight,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.foreground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (category.isSystem) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Categoria do sistema",
                tint = colors.mutedForeground,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(15.dp),
            )
        } else {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Ações da subcategoria",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.card,
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Excluir", color = colors.destructive) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.destructive,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDetailSheetContent(
    category: CategoryItem,
    allCategories: List<CategoryItem>,
    period: YearMonthPeriod,
    people: List<PersonItem>,
    personScope: String,
    trend: CategoryTrendEntry?,
    budget: BudgetItem?,
    transactions: List<TransactionItem>,
    isLoading: Boolean,
    errorMessage: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectPersonScope: (String) -> Unit,
    onSelectSubcategory: (String) -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    onEdit: () -> Unit,
    onAddSubcategory: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val colors = OpenMonetisTheme.colors
    val isIncome = category.type == "income"
    val periodTrend = trend?.values?.firstOrNull { it.period == period.apiValue }
        ?: trend?.values?.firstOrNull()
    val totalAmount = periodTrend?.totalAmount ?: trend?.totalAmount ?: 0.0
    val adminPerson = people.firstOrNull { it.isAdmin }
    val externalPeople = people.filterNot { it.isAdmin }
    val activeSubcategories = remember(trend, period) {
        trend?.subcategories.orEmpty()
            .map { sub ->
                val subAmount = sub.values.firstOrNull { it.period == period.apiValue }?.totalAmount
                    ?: sub.totalAmount
                sub to subAmount
            }
            .filter { it.second > 0.004 }
            .sortedByDescending { it.second }
    }
    val childCategoriesCount = remember(allCategories, category.id) {
        allCategories.count { it.parentId == category.id }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header: Category icon + name + parent/type + quick actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sell,
                    contentDescription = null,
                    tint = colors.brandStrong,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    if (!category.parentName.isNullOrBlank()) {
                        append("${category.parentName} · ")
                    }
                    append(if (isIncome) "Receita" else "Despesa")
                    if (category.parentId == null && childCategoriesCount > 0) {
                        append(" · $childCategoriesCount sub.")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            if (!category.isSystem) {
                if (onAddSubcategory != null) {
                    IconButton(onClick = onAddSubcategory, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = "Nova subcategoria", tint = colors.brandStrong)
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = colors.foreground)
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir", tint = colors.destructive)
                    }
                }
            }
        }

        // Month selector inside detail sheet
        OpenMonetisFullWidthMonthBar(
            label = period.fullLabelPtBr(),
            onPrevious = onPreviousMonth,
            onNext = onNextMonth,
        )

        // Person scope selector (Você | People... | Todas)
        if (people.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PersonScopeChip(
                    label = "Você",
                    avatarName = adminPerson?.name ?: "V",
                    avatarUrl = adminPerson?.effectiveAvatarUrl,
                    isAllOption = false,
                    selected = personScope == "admin",
                    onClick = { onSelectPersonScope("admin") },
                )
                externalPeople.forEach { person ->
                    PersonScopeChip(
                        label = person.name,
                        avatarName = person.name,
                        avatarUrl = person.effectiveAvatarUrl,
                        isAllOption = false,
                        selected = personScope == person.id,
                        onClick = { onSelectPersonScope(person.id) },
                    )
                }
                PersonScopeChip(
                    label = "Todas",
                    avatarName = "",
                    avatarUrl = null,
                    isAllOption = true,
                    selected = personScope == "all",
                    onClick = { onSelectPersonScope("all") },
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = errorMessage, tone = BannerTone.ERROR)
        }

        // Hero Summary Card: Period Sum + MoM Trend + Budget
        OpenMonetisSurfaceCard(
            containerColor = colors.background,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val scopeLabel = when (personScope) {
                    "admin" -> if (isIncome) "Suas receitas no período" else "Suas despesas no período"
                    "all" -> if (isIncome) "Total de receitas no período" else "Total de despesas no período"
                    else -> {
                        val name = people.firstOrNull { it.id == personScope }?.name ?: "pessoa"
                        "${if (isIncome) "Receitas" else "Despesas"} de $name"
                    }
                }
                Text(
                    text = scopeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )

                if (isLoading && trend == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.brand,
                        )
                    }
                } else {
                    OpenMonetisMoneyText(
                        amount = totalAmount,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isIncome) colors.success else colors.foreground,
                        animateChanges = false,
                    )
                }

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Vs. mês anterior",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        val trendText = if (periodTrend == null) {
                            "—"
                        } else {
                            formatTrendPercentagePtBr(periodTrend.changePercentage, periodTrend.changeKind)
                        }
                        val trendColor = when {
                            periodTrend == null -> colors.mutedForeground
                            periodTrend.changeKind == "started" -> colors.info
                            (periodTrend.changePercentage ?: 0.0) > 0.0 -> if (isIncome) colors.success else colors.destructive
                            (periodTrend.changePercentage ?: 0.0) < 0.0 -> if (isIncome) colors.destructive else colors.success
                            else -> colors.foreground
                        }
                        Text(
                            text = trendText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = trendColor,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Mês anterior",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        OpenMonetisMoneyText(
                            amount = periodTrend?.previousAmount ?: 0.0,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            animateChanges = false,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Lançamentos",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        Text(
                            text = "${transactions.size}",
                            style = MaterialTheme.typography.titleSmall.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                        )
                    }
                }

                if (budget != null && personScope == "admin") {
                    HorizontalDivider(color = colors.border)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Orçamento (${budget.usagePercentage.toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                            Text(
                                text = "${MoneyFormatter.formatBrl(budget.committedAmount)} de ${MoneyFormatter.formatBrl(budget.amount)}",
                                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                color = colors.foreground,
                            )
                        }
                        OpenMonetisTickProgressBar(
                            progress = (budget.usagePercentage / 100.0).toFloat().coerceIn(0f, 1f),
                            fillColor = when (budget.status) {
                                "exceeded" -> colors.destructive
                                "warning" -> colors.warning
                                else -> colors.brand
                            },
                            height = 8.dp,
                        )
                    }
                }
            }
        }

        // Subcategories breakdown (when viewing a parent category with subcategory totals)
        if (category.parentId == null && activeSubcategories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Por subcategoria",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                )
                OpenMonetisSurfaceCard(
                    containerColor = colors.background,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    activeSubcategories.forEachIndexed { idx, (sub, subAmount) ->
                        val share = if (totalAmount > 0.004) (subAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSubcategory(sub.categoryId) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = sub.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    OpenMonetisMoneyText(
                                        amount = subAmount,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.foreground,
                                        animateChanges = false,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.mutedForeground,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            OpenMonetisTickProgressBar(
                                progress = share,
                                fillColor = colors.brand,
                                height = 6.dp,
                            )
                        }
                        if (idx < activeSubcategories.lastIndex) {
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }

        // Transactions in this category for the selected period & person scope
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Lançamentos em ${period.shortLabelPtBr()}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
            )

            OpenMonetisSurfaceCard(
                containerColor = colors.background,
                contentPadding = PaddingValues(0.dp),
            ) {
                when {
                    isLoading && transactions.isEmpty() -> {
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

                    transactions.isEmpty() -> {
                        Text(
                            text = "Nenhum lançamento nesta categoria em ${period.shortLabelPtBr()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(16.dp),
                        )
                    }

                    else -> {
                        transactions.forEachIndexed { idx, tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTransactionClick(tx) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OpenMonetisEstablishmentLogo(
                                    name = tx.name,
                                    categoryIcon = tx.categoryIcon,
                                    size = 38.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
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
                                        suffixText = if (personScope == "all") tx.personName else null,
                                    )
                                }
                                OpenMonetisMoneyText(
                                    amount = if (tx.type == "expense") -abs(tx.displayAmount) else abs(tx.displayAmount),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (tx.type == "income") colors.success else colors.foreground,
                                    animateChanges = false,
                                )
                            }
                            if (idx < transactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                    color = colors.border,
                                )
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
private fun PersonScopeChip(
    label: String,
    avatarName: String,
    avatarUrl: String?,
    isAllOption: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.background)
            .border(
                width = 1.dp,
                color = if (selected) colors.primary else colors.border,
                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
            )
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isAllOption) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = null,
                    tint = if (selected) colors.brandStrong else colors.mutedForeground,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            OpenMonetisPersonAvatar(
                name = avatarName,
                avatarUrl = avatarUrl,
                size = 22.dp,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.brandStrong else colors.foreground,
            maxLines = 1,
        )
    }
}

private fun formatTrendPercentagePtBr(value: Double?, kind: String): String {
    if (kind == "started") return "Novo"
    if (value == null) return "Sem base"
    val symbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }
    val formatted = DecimalFormat("#,##0.#", symbols).format(value)
    val prefix = if (value > 0.0) "+" else ""
    return "$prefix$formatted%"
}

@Composable
private fun CategoryEditorSheet(
    editing: CategoryItem?,
    preselectedParentId: String? = null,
    defaultType: String,
    availableParents: List<CategoryItem>,
    isSubmitting: Boolean,
    onSave: (UpsertCategoryPayload) -> Unit,
    onDelete: (CategoryItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val preselectedParent = remember(preselectedParentId, availableParents) {
        availableParents.firstOrNull { it.id == preselectedParentId }
    }
    var name by remember(editing?.id, preselectedParentId) { mutableStateOf(editing?.name.orEmpty()) }
    var type by remember(editing?.id, preselectedParentId) {
        mutableStateOf(editing?.type ?: preselectedParent?.type ?: defaultType)
    }
    var parentId by remember(editing?.id, preselectedParentId) {
        mutableStateOf(editing?.parentId ?: preselectedParent?.id)
    }
    var localError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val matchingParents = remember(availableParents, type) {
        availableParents.filter { it.type == type }.sortedBy { it.name.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = when {
                editing != null -> "Editar categoria"
                preselectedParent != null -> "Nova subcategoria de ${preselectedParent.name}"
                else -> "Nova categoria"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )

        if (editing == null && preselectedParent == null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("expense" to "Despesa", "income" to "Receita").forEach { (value, label) ->
                    val selected = type == value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(if (selected) colors.accent else colors.background)
                            .border(
                                width = 1.dp,
                                color = if (selected) colors.brandStrong else colors.border,
                                shape = RoundedCornerShape(OpenMonetisRadii.Control),
                            )
                            .clickable {
                                type = value
                                parentId = null
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.foreground else colors.mutedForeground)
                    }
                }
            }
        }

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = if (parentId != null) "Nome da subcategoria" else "Nome da categoria",
            placeholder = if (parentId != null) "Ex.: Supermercado, Delivery" else "Ex.: Alimentação, Saúde",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        if (matchingParents.isNotEmpty() && editing?.isSystem != true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categoria pai (opcional)", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isRoot = parentId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                            .background(if (isRoot) colors.accent else colors.background)
                            .border(1.dp, if (isRoot) colors.brandStrong else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                            .clickable { parentId = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Nenhuma (principal)", style = MaterialTheme.typography.labelMedium, color = colors.foreground)
                    }
                    matchingParents.forEach { parent ->
                        val selected = parentId == parent.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(if (selected) colors.accent else colors.background)
                                .border(1.dp, if (selected) colors.brandStrong else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                .clickable { parentId = parent.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(parent.name, style = MaterialTheme.typography.labelMedium, color = colors.foreground)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = if (isSubmitting) {
                "Salvando..."
            } else if (editing == null) {
                if (parentId != null) "Criar subcategoria" else "Criar categoria"
            } else {
                "Salvar alterações"
            },
            loading = isSubmitting,
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    localError = "Informe o nome da categoria."
                    return@OpenMonetisPrimaryButton
                }
                onSave(UpsertCategoryPayload(name = trimmed, type = type, icon = editing?.icon, parentId = parentId))
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (editing != null && !editing.isSystem) {
            OpenMonetisSecondaryButton(
                text = "Excluir categoria",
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
            containerColor = colors.card,
            title = { Text("Excluir categoria?") },
            text = { Text("\"${editing.name}\" será excluída se não tiver subcategorias nem lançamentos.") },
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
