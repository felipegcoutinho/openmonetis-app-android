package com.openmonetis.feature.home.planning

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Unarchive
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
import com.openmonetis.core.designsystem.components.OpenMonetisCelebrationDialog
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
import com.openmonetis.core.data.repository.PlanningRepository
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.formatPrettyDatePtBr
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreateGoalContributionPayload
import com.openmonetis.core.model.CreateGoalPayload
import com.openmonetis.core.model.GoalContributionsSnapshot
import com.openmonetis.core.model.GoalItem
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.UpdateGoalPayload
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

enum class GoalsStatusFilter(val apiValue: String, val label: String) {
    ACTIVE("active", "Ativas"),
    COMPLETED("completed", "Concluídas"),
    ARCHIVED("archived", "Arquivadas"),
}

data class GoalsUiState(
    val statusFilter: GoalsStatusFilter = GoalsStatusFilter.ACTIVE,
    val goals: List<GoalItem> = emptyList(),
    val accounts: List<AccountItem> = emptyList(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    /** Name of a goal that a deposit just completed: shown as a celebration, not a snackbar. */
    val celebratedGoalName: String? = null,

    // Detail sheet
    val selectedGoal: GoalItem? = null,
    val selectedContributions: GoalContributionsSnapshot? = null,
    val isLoadingDetail: Boolean = false,
)

class GoalsViewModel(
    private val planningRepository: PlanningRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoalsUiState())
    val uiState: StateFlow<GoalsUiState> = _uiState.asStateFlow()

    init {
        loadGoals()
    }

    fun selectStatusFilter(filter: GoalsStatusFilter) = _uiState.update { it.copy(statusFilter = filter) }
    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }
    fun clearCelebration() = _uiState.update { it.copy(celebratedGoalName = null) }

    /** Goal id and its progress before a deposit, checked against the server's value after reload. */
    private var pendingCompletionCheck: Pair<String, Double>? = null

    fun loadGoals() {
        viewModelScope.launch {
            val cached = planningRepository.readCachedGoals()
            if (cached != null) _uiState.update { it.copy(goals = cached) }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val (goalsRes, accounts) = coroutineScope {
                val gDef = async { planningRepository.refreshGoals() }
                val aDef = async { planningRepository.fetchActiveAccounts() }
                gDef.await() to aDef.await()
            }

            val error = goalsRes.error
            // Progress comes from the API: celebrate only when its own figure crosses 100%.
            val completedGoal = pendingCompletionCheck?.let { (goalId, _) ->
                goalsRes.data?.firstOrNull { it.id == goalId && it.progressPercentage >= 100.0 }
            }
            if (goalsRes.data != null) pendingCompletionCheck = null
            _uiState.update { state ->
                val updatedGoals = goalsRes.data ?: state.goals
                val updatedSelected = state.selectedGoal?.let { cur ->
                    updatedGoals.firstOrNull { it.id == cur.id } ?: cur
                }
                state.copy(
                    goals = updatedGoals,
                    celebratedGoalName = completedGoal?.name ?: state.celebratedGoalName,
                    accounts = accounts.ifEmpty { state.accounts },
                    selectedGoal = updatedSelected,
                    isLoading = false,
                    isOffline = goalsRes.fromCache && error != null,
                    errorMessage = if (goalsRes.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun openGoalDetail(goal: GoalItem) {
        _uiState.update {
            it.copy(
                selectedGoal = goal,
                selectedContributions = null,
                isLoadingDetail = goal.trackingType == "manual",
            )
        }
        if (goal.trackingType == "manual") {
            loadGoalContributions(goal.id)
        }
    }

    fun dismissGoalDetail() {
        _uiState.update { it.copy(selectedGoal = null, selectedContributions = null, isLoadingDetail = false) }
    }

    private fun loadGoalContributions(goalId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true) }
            val result = planningRepository.fetchGoalContributions(goalId)
            _uiState.update { state ->
                if (state.selectedGoal?.id != goalId) return@update state
                state.copy(
                    selectedContributions = (result as? AppResult.Success)?.data,
                    isLoadingDetail = false,
                )
            }
        }
    }

    fun createGoal(payload: CreateGoalPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.createGoal(payload)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Meta criada.") }
                    onDone()
                    loadGoals()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun updateGoal(goalId: String, payload: UpdateGoalPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.updateGoal(goalId, payload)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Meta atualizada.") }
                    onDone()
                    loadGoals()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun deleteGoal(goalId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.deleteGoal(goalId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedGoal = null,
                            selectedContributions = null,
                            feedbackMessage = "Meta removida.",
                        )
                    }
                    onDone()
                    loadGoals()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun addContribution(goalId: String, payload: CreateGoalContributionPayload, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val progressBefore = _uiState.value.goals.firstOrNull { it.id == goalId }?.progressPercentage
            when (val result = planningRepository.createGoalContribution(goalId, payload)) {
                is AppResult.Success -> {
                    if (payload.movement != "withdrawal" && progressBefore != null && progressBefore < 100.0) {
                        pendingCompletionCheck = goalId to progressBefore
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (payload.movement == "withdrawal") "Resgate registrado." else "Aporte registrado.",
                        )
                    }
                    onDone()
                    loadGoals()
                    loadGoalContributions(goalId)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }

    fun removeContribution(goalId: String, contributionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = planningRepository.deleteGoalContribution(goalId, contributionId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = "Movimento removido.") }
                    loadGoals()
                    loadGoalContributions(goalId)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = UserMessageMapper.mapAppError(result.error))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel,
    hideValues: Boolean = false,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalItem?>(null) }
    var showContributionDialogForGoal by remember { mutableStateOf<GoalItem?>(null) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    uiState.celebratedGoalName?.let { goalName ->
        OpenMonetisCelebrationDialog(
            title = "Meta atingida!",
            message = "Você completou \"$goalName\". Cada aporte contou.",
            icon = Icons.Outlined.EmojiEvents,
            onDismiss = viewModel::clearCelebration,
        )
    }

    val filteredGoals = remember(uiState.goals, uiState.statusFilter) {
        uiState.goals.filter { it.status == uiState.statusFilter.apiValue }
    }
    val activeGoals = remember(uiState.goals) { uiState.goals.filter { it.status == "active" } }
    val totalCurrent = remember(activeGoals) { activeGoals.sumOf { it.currentAmount } }
    val totalTarget = remember(activeGoals) { activeGoals.sumOf { it.targetAmount } }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
            isRefreshing = uiState.isLoading && uiState.goals.isNotEmpty(),
            onRefresh = viewModel::loadGoals,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .swipeBetweenTabs(
                        currentIndex = GoalsStatusFilter.entries.indexOf(uiState.statusFilter),
                        tabCount = GoalsStatusFilter.entries.size,
                    ) { viewModel.selectStatusFilter(GoalsStatusFilter.entries[it]) },
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 96.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "goals_status_segment") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(colors.secondary)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
                        GoalsStatusFilter.entries.forEach { filter ->
                            val selected = filter == uiState.statusFilter
                            val count = uiState.goals.count { it.status == filter.apiValue }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(innerRadius))
                                    .background(if (selected) colors.card else colors.secondary)
                                    .then(
                                        if (selected) Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius)) else Modifier,
                                    )
                                    .clickable { viewModel.selectStatusFilter(filter) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (count > 0) "${filter.label} ($count)" else filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.foreground else colors.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (uiState.statusFilter == GoalsStatusFilter.ACTIVE && activeGoals.isNotEmpty()) {
                    item(key = "goals_summary") {
                        val overallFraction = if (totalTarget > 0.004) (totalCurrent / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Acumulado em metas ativas", style = MaterialTheme.typography.labelMedium, color = colors.mutedForeground)
                                        OpenMonetisMoneyText(
                                            amount = totalCurrent,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.foreground,
                                            hideValues = hideValues,
                                            animateChanges = false,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(colors.brand.copy(alpha = 0.14f))
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "${(overallFraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.brandStrong,
                                        )
                                    }
                                }
                                OpenMonetisTickProgressBar(progress = overallFraction, fillColor = colors.brand, height = 9.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Objetivo total", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                    OpenMonetisMoneyText(
                                        amount = totalTarget,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.foreground,
                                        hideValues = hideValues,
                                        animateChanges = false,
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.goals.isEmpty() && uiState.isLoading) {
                    item(key = "goals_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (uiState.goals.isEmpty() && uiState.errorMessage != null) {
                    item(key = "goals_error") {
                        OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                    }
                } else if (filteredGoals.isEmpty()) {
                    item(key = "goals_empty") {
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(34.dp))
                                Text(
                                    text = "Nenhuma meta ${uiState.statusFilter.label.lowercase()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = "Crie metas financeiras e acompanhe seu progresso ou vincule a uma conta.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                    }
                } else {
                    items(items = filteredGoals, key = { it.id }) { goal ->
                        GoalCard(
                            goal = goal,
                            hideValues = hideValues,
                            onClick = { viewModel.openGoalDetail(goal) },
                        )
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Metas",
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
                editingGoal = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Nova meta", modifier = Modifier.size(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    val selected = uiState.selectedGoal
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissGoalDetail,
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            GoalDetailSheetContent(
                goal = selected,
                contributions = uiState.selectedContributions,
                isLoadingContributions = uiState.isLoadingDetail,
                isSubmitting = uiState.isSubmitting,
                hideValues = hideValues,
                onAddContribution = { showContributionDialogForGoal = selected },
                onEdit = {
                    viewModel.dismissGoalDetail()
                    editingGoal = selected
                    showEditor = true
                },
                onToggleStatus = { nextStatus ->
                    viewModel.updateGoal(selected.id, UpdateGoalPayload(status = nextStatus)) {}
                },
                onDelete = {
                    viewModel.deleteGoal(selected.id) {}
                },
                onDeleteContribution = { contributionId ->
                    viewModel.removeContribution(selected.id, contributionId)
                },
            )
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSubmitting) showEditor = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            GoalEditorSheetContent(
                editing = editingGoal,
                accounts = uiState.accounts,
                isSubmitting = uiState.isSubmitting,
                onCreate = { payload ->
                    viewModel.createGoal(payload) { showEditor = false }
                },
                onUpdate = { id, payload ->
                    viewModel.updateGoal(id, payload) { showEditor = false }
                },
            )
        }
    }

    val contribGoal = showContributionDialogForGoal
    if (contribGoal != null) {
        GoalContributionDialog(
            goalName = contribGoal.name,
            onDismiss = { showContributionDialogForGoal = null },
            onConfirm = { payload ->
                showContributionDialogForGoal = null
                viewModel.addContribution(contribGoal.id, payload) {}
            },
        )
    }
}

@Composable
private fun GoalCard(
    goal: GoalItem,
    hideValues: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val fraction = (goal.progressPercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val fillColor = when {
        goal.status == "completed" || fraction >= 1f -> colors.success
        goal.paceStatus == "behind" -> colors.destructive
        goal.paceStatus == "warning" -> colors.warning
        else -> colors.brand
    }

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (goal.trackingType == "account") {
                    OpenMonetisBrandLogo(
                        logo = goal.accountLogo,
                        fallbackIcon = Icons.Outlined.AccountBalance,
                        size = 36.dp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = colors.brandStrong, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        goal.accountName ?: "Acompanhamento manual",
                        goal.targetDate?.let { "até ${formatPrettyDatePtBr(it)}" },
                    ).joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(fillColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${goal.progressPercentage.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.asTabularMono().copy(fontWeight = FontWeight.SemiBold),
                        color = fillColor,
                    )
                }
            }

            OpenMonetisTickProgressBar(progress = fraction, fillColor = fillColor, height = 8.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OpenMonetisMoneyText(
                        amount = goal.currentAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        hideValues = hideValues,
                        animateChanges = false,
                    )
                    Text(
                        text = if (hideValues) "de ••••" else "de ${MoneyFormatter.formatBrl(goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall.asTabularMono(),
                        color = colors.mutedForeground,
                    )
                }
                goal.requiredMonthlyAmount?.takeIf { it > 0.004 && goal.status == "active" }?.let { monthly ->
                    Text(
                        text = if (hideValues) "••••/mês" else "${MoneyFormatter.formatBrl(monthly)}/mês",
                        style = MaterialTheme.typography.labelSmall.asTabularMono(),
                        color = colors.mutedForeground,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalDetailSheetContent(
    goal: GoalItem,
    contributions: GoalContributionsSnapshot?,
    isLoadingContributions: Boolean,
    isSubmitting: Boolean,
    hideValues: Boolean,
    onAddContribution: () -> Unit,
    onEdit: () -> Unit,
    onToggleStatus: (String) -> Unit,
    onDelete: () -> Unit,
    onDeleteContribution: (String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    val fraction = (goal.progressPercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val fillColor = when {
        goal.status == "completed" || fraction >= 1f -> colors.success
        goal.paceStatus == "behind" -> colors.destructive
        goal.paceStatus == "warning" -> colors.warning
        else -> colors.brand
    }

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
            if (goal.trackingType == "account") {
                OpenMonetisBrandLogo(logo = goal.accountLogo, fallbackIcon = Icons.Outlined.AccountBalance, size = 44.dp)
            } else {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, tint = colors.brandStrong, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(goal.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.foreground)
                Text(
                    text = listOfNotNull(
                        goal.accountName ?: "Meta manual",
                        goal.targetDate?.let { "Prazo: ${formatPrettyDatePtBr(it)}" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            IconButton(onClick = onEdit, enabled = !isSubmitting) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = colors.foreground)
            }
            IconButton(onClick = { confirmDelete = true }, enabled = !isSubmitting) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir", tint = colors.destructive)
            }
        }

        OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Saldo atual", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = goal.currentAmount,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    Text(
                        text = "${goal.progressPercentage.toInt()}%",
                        style = MaterialTheme.typography.titleMedium.asTabularMono().copy(fontWeight = FontWeight.Bold),
                        color = fillColor,
                    )
                }

                OpenMonetisTickProgressBar(progress = fraction, fillColor = fillColor, height = 9.dp)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Objetivo", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = goal.targetAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Faltam", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = goal.remainingAmount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (goal.remainingAmount <= 0.004) colors.success else colors.foreground,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                }

                goal.requiredMonthlyAmount?.takeIf { it > 0.004 }?.let { monthly ->
                    HorizontalDivider(color = colors.border)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Aporte mensal sugerido", style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                        OpenMonetisMoneyText(
                            amount = monthly,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.brandStrong,
                            hideValues = hideValues,
                            animateChanges = false,
                        )
                    }
                }
            }
        }

        if (goal.trackingType == "manual" && goal.status == "active") {
            OpenMonetisPrimaryButton(
                text = "Registrar aporte ou resgate",
                onClick = onAddContribution,
                loading = isSubmitting,
                leadingIcon = Icons.Outlined.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (goal.status == "active") {
                OpenMonetisSecondaryButton(
                    text = "Concluir",
                    onClick = { onToggleStatus("completed") },
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Outlined.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                OpenMonetisSecondaryButton(
                    text = "Arquivar",
                    onClick = { onToggleStatus("archived") },
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Outlined.Archive,
                    modifier = Modifier.weight(1f),
                )
            } else {
                OpenMonetisSecondaryButton(
                    text = "Reativar meta",
                    onClick = { onToggleStatus("active") },
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Outlined.Unarchive,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (goal.trackingType == "manual") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Histórico de aportes", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.foreground)
                OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(0.dp)) {
                    when {
                        isLoadingContributions && contributions == null -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.brand)
                            }
                        }
                        contributions == null || contributions.items.isEmpty() -> {
                            Text(
                                text = "Nenhum movimento registrado ainda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                        else -> {
                            contributions.items.forEachIndexed { idx, entry ->
                                val isNegative = entry.kind == "withdrawal" || entry.amount < 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = when (entry.kind) {
                                                "deposit" -> "Aporte"
                                                "withdrawal" -> "Resgate"
                                                "initial" -> "Saldo inicial"
                                                else -> "Ajuste"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                formatPrettyDatePtBr(entry.date),
                                                entry.note?.takeIf { it.isNotBlank() },
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    OpenMonetisMoneyText(
                                        amount = if (isNegative) -abs(entry.amount) else abs(entry.amount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isNegative) colors.destructive else colors.success,
                                        showPlusSign = !isNegative,
                                        hideValues = hideValues,
                                        animateChanges = false,
                                    )
                                    if (entry.kind == "deposit" || entry.kind == "withdrawal") {
                                        IconButton(
                                            onClick = { onDeleteContribution(entry.id) },
                                            enabled = !isSubmitting,
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remover movimento",
                                                tint = colors.mutedForeground,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                if (idx < contributions.items.lastIndex) {
                                    HorizontalDivider(color = colors.border)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.card,
            title = { Text("Excluir meta?") },
            text = { Text("A meta \"${goal.name}\" e seu histórico de aportes serão excluídos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) {
                    Text("Excluir", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun GoalEditorSheetContent(
    editing: GoalItem?,
    accounts: List<AccountItem>,
    isSubmitting: Boolean,
    onCreate: (CreateGoalPayload) -> Unit,
    onUpdate: (String, UpdateGoalPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val isEditing = editing != null

    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var trackingType by remember(editing?.id) { mutableStateOf(editing?.trackingType ?: "manual") }
    var selectedAccountId by remember(editing?.id, accounts) {
        mutableStateOf(editing?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    var targetMasked by remember(editing?.id) {
        mutableStateOf(editing?.targetAmount?.let { formatDoubleToBrlMask(it) }.orEmpty())
    }
    var currentMasked by remember(editing?.id) {
        mutableStateOf(editing?.currentAmount?.takeIf { it > 0.004 }?.let { formatDoubleToBrlMask(it) }.orEmpty())
    }
    var targetDate by remember(editing?.id) { mutableStateOf(editing?.targetDate.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (isEditing) "Editar meta" else "Nova meta",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.foreground,
        )

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = "Nome da meta",
            placeholder = "Ex.: Reserva de emergência, Viagem",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        if (!isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Acompanhamento", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("manual" to "Aportes manuais", "account" to "Vincular a conta").forEach { (value, label) ->
                        val selected = trackingType == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                .background(if (selected) colors.primary else colors.background)
                                .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                .clickable { trackingType = value }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.primaryForeground else colors.foreground,
                            )
                        }
                    }
                }
            }
        }

        if (!isEditing && trackingType == "account") {
            if (accounts.isEmpty()) {
                OpenMonetisStatusBanner(message = "Cadastre uma conta na Carteira para vincular a esta meta.", tone = BannerTone.WARNING)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Conta vinculada", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.forEach { acc ->
                            val selected = acc.id == selectedAccountId
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.background)
                                    .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OpenMonetisBrandLogo(logo = acc.logo, fallbackIcon = Icons.Outlined.AccountBalance, size = 20.dp)
                                Text(acc.name, style = MaterialTheme.typography.labelMedium, color = colors.foreground)
                            }
                        }
                    }
                }
            }
        }

        OpenMonetisCurrencyField(
            value = targetMasked,
            onValueChange = {
                targetMasked = it
                localError = null
            },
            label = "Valor objetivo",
        )

        if (trackingType == "manual") {
            OpenMonetisCurrencyField(
                value = currentMasked,
                onValueChange = { currentMasked = it },
                label = if (isEditing) "Saldo atual" else "Saldo inicial (opcional)",
            )
        }

        OpenMonetisDatePickerField(
            label = "Data alvo (opcional)",
            isoDate = targetDate,
            onDateSelected = { targetDate = it },
            placeholder = "Sem data definida",
            onClear = if (targetDate.isNotBlank()) ({ targetDate = "" }) else null,
        )

        AnimatedVisibility(visible = !localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = if (isEditing) "Salvar alterações" else "Criar meta",
            loading = isSubmitting,
            onClick = {
                val trimmed = name.trim()
                val target = parseBrlCurrencyMask(targetMasked)
                val current = parseBrlCurrencyMask(currentMasked) ?: 0.0
                when {
                    trimmed.isEmpty() -> localError = "Informe o nome da meta."
                    target == null || target <= 0.0 -> localError = "Informe um objetivo maior que zero."
                    !isEditing && trackingType == "account" && selectedAccountId.isBlank() ->
                        localError = "Selecione a conta vinculada."
                    else -> {
                        if (editing == null) {
                            onCreate(
                                CreateGoalPayload(
                                    name = trimmed,
                                    targetAmount = target,
                                    currentAmount = current,
                                    targetDate = targetDate.takeIf { it.length >= 10 },
                                    trackingType = trackingType,
                                    accountId = if (trackingType == "account") selectedAccountId else null,
                                ),
                            )
                        } else {
                            onUpdate(
                                editing.id,
                                UpdateGoalPayload(
                                    name = trimmed,
                                    targetAmount = target,
                                    currentAmount = if (editing.trackingType == "manual") current else null,
                                    targetDate = targetDate.takeIf { it.length >= 10 },
                                    clearTargetDate = targetDate.isBlank() && !editing.targetDate.isNullOrBlank(),
                                ),
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun GoalContributionDialog(
    goalName: String,
    onDismiss: () -> Unit,
    onConfirm: (CreateGoalContributionPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var movement by remember { mutableStateOf("deposit") }
    var amountMasked by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Movimentar meta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(goalName, style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("deposit" to "Aporte", "withdrawal" to "Resgate").forEach { (value, label) ->
                        val selected = movement == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                .background(if (selected) colors.primary else colors.background)
                                .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                .clickable { movement = value }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) colors.primaryForeground else colors.foreground,
                            )
                        }
                    }
                }
                OpenMonetisCurrencyField(
                    value = amountMasked,
                    onValueChange = {
                        amountMasked = it
                        localError = null
                    },
                    label = "Valor",
                )
                OpenMonetisDatePickerField(
                    label = "Data do movimento",
                    isoDate = date,
                    onDateSelected = { date = it },
                )
                OpenMonetisTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Observação (opcional)",
                    placeholder = "Ex.: Aporte mensal",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                if (!localError.isNullOrBlank()) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = parseBrlCurrencyMask(amountMasked)
                    if (parsed == null || parsed <= 0.0) {
                        localError = "Informe um valor maior que zero."
                        return@TextButton
                    }
                    onConfirm(
                        CreateGoalContributionPayload(
                            movement = movement,
                            amount = parsed,
                            date = date,
                            note = note.trim().takeIf { it.isNotEmpty() },
                        ),
                    )
                },
            ) {
                Text("Confirmar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
