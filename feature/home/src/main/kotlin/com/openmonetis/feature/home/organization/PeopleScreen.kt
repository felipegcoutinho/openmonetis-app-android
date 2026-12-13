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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.openmonetis.core.data.error.UserMessageMapper
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.repository.OrganizationRepository
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LocalInstanceBaseUrl
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisEstablishmentLogo
import com.openmonetis.core.designsystem.components.OpenMonetisTransactionSubline
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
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
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.components.OpenMonetisTickProgressBar
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.CreatePersonSettlementPayload
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.OpenMonetisAvatarCatalog
import com.openmonetis.core.model.PersonFinancialSummary
import com.openmonetis.core.model.PersonItem
import com.openmonetis.core.model.PersonSettlementSnapshot
import com.openmonetis.core.model.PersonSettlementSummaryEntry
import com.openmonetis.core.model.PersonSettlementsSummary
import com.openmonetis.core.model.TransactionItem
import com.openmonetis.core.model.UpsertPersonPayload
import com.openmonetis.core.model.YearMonthPeriod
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
import java.util.Locale
import kotlin.math.abs

enum class PeopleStatusFilter(val label: String) {
    ACTIVE("Ativas"),
    INACTIVE("Inativas"),
}

data class PeopleUiState(
    val instanceBaseUrl: String? = null,
    val period: YearMonthPeriod = YearMonthPeriod.current(),
    val statusFilter: PeopleStatusFilter = PeopleStatusFilter.ACTIVE,
    val query: String = "",
    val people: List<PersonItem> = emptyList(),
    val settlementsSummary: PersonSettlementsSummary? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val selectedPerson: PersonItem? = null,
    val selectedSummary: PersonFinancialSummary? = null,
    val selectedSettlementSnapshot: PersonSettlementSnapshot? = null,
    val selectedPersonTransactions: List<TransactionItem> = emptyList(),
    val isLoadingDetail: Boolean = false,
) {
    val settlementByPersonId: Map<String, PersonSettlementSummaryEntry>
        get() = settlementsSummary?.items?.associateBy { it.personId }.orEmpty()
}

class PeopleViewModel(
    private val organizationRepository: OrganizationRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PeopleUiState())
    val uiState: StateFlow<PeopleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snap ->
                _uiState.update { it.copy(instanceBaseUrl = snap.instanceConfig?.baseUrl) }
            }
        }
        loadPeople()
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun onStatusFilterSelected(filter: PeopleStatusFilter) {
        _uiState.update { it.copy(statusFilter = filter) }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun previousMonth() {
        val next = _uiState.value.period.previous()
        _uiState.update { it.copy(period = next) }
        loadSettlementsSummary(next)
        _uiState.value.selectedPerson?.let { loadPersonDetail(it, next) }
    }

    fun nextMonth() {
        val next = _uiState.value.period.next()
        _uiState.update { it.copy(period = next) }
        loadSettlementsSummary(next)
        _uiState.value.selectedPerson?.let { loadPersonDetail(it, next) }
    }

    fun syncPeriod(period: YearMonthPeriod) {
        if (_uiState.value.period == period) return
        _uiState.update { it.copy(period = period) }
        loadSettlementsSummary(period)
    }

    fun loadPeople() {
        val period = _uiState.value.period
        viewModelScope.launch {
            val cached = organizationRepository.readCachedPeople()
            if (cached != null) _uiState.update { it.copy(people = cached) }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val (peopleResult, settlementsResult) = coroutineScope {
                val pDef = async { organizationRepository.refreshPeople() }
                val sDef = async { organizationRepository.fetchPersonSettlementsSummary(period.apiValue) }
                pDef.await() to sDef.await()
            }
            val error = peopleResult.error
            _uiState.update {
                it.copy(
                    people = peopleResult.data ?: it.people,
                    settlementsSummary = (settlementsResult as? AppResult.Success)?.data ?: it.settlementsSummary,
                    isLoading = false,
                    isOffline = peopleResult.fromCache && error != null,
                    errorMessage = if (peopleResult.data == null && error != null) {
                        UserMessageMapper.mapAppError(error)
                    } else {
                        null
                    },
                )
            }
        }
    }

    private fun loadSettlementsSummary(period: YearMonthPeriod) {
        viewModelScope.launch {
            val res = organizationRepository.fetchPersonSettlementsSummary(period.apiValue)
            if (res is AppResult.Success) {
                _uiState.update { it.copy(settlementsSummary = res.data) }
            }
        }
    }

    fun openPersonDetail(person: PersonItem) {
        _uiState.update {
            it.copy(
                selectedPerson = person,
                selectedSummary = null,
                selectedSettlementSnapshot = null,
                selectedPersonTransactions = emptyList(),
                isLoadingDetail = true,
            )
        }
        loadPersonDetail(person, _uiState.value.period)
    }

    fun dismissPersonDetail() {
        _uiState.update {
            it.copy(
                selectedPerson = null,
                selectedSummary = null,
                selectedSettlementSnapshot = null,
                selectedPersonTransactions = emptyList(),
                isLoadingDetail = false,
            )
        }
    }

    private fun loadPersonDetail(person: PersonItem, period: YearMonthPeriod) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true) }
            val (summaryRes, settlementRes, txRes) = coroutineScope {
                val sumDef = async { organizationRepository.fetchPersonSummary(person.id, period.apiValue) }
                val setDef = async { organizationRepository.fetchPersonSettlementSnapshot(person.id, period.apiValue) }
                val txDef = async { organizationRepository.fetchPersonTransactions(person.id, period.apiValue) }
                Triple(sumDef.await(), setDef.await(), txDef.await())
            }
            _uiState.update { state ->
                if (state.selectedPerson?.id != person.id) return@update state
                state.copy(
                    selectedSummary = (summaryRes as? AppResult.Success)?.data,
                    selectedSettlementSnapshot = (settlementRes as? AppResult.Success)?.data,
                    selectedPersonTransactions = (txRes as? AppResult.Success)?.data?.items ?: emptyList(),
                    isLoadingDetail = false,
                )
            }
        }
    }

    fun createSettlement(person: PersonItem, amount: Double, receivedAt: String, note: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val payload = CreatePersonSettlementPayload(
                personId = person.id,
                amount = amount,
                receivedAt = receivedAt,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
            )
            when (val res = organizationRepository.createPersonSettlement(payload)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = "Acerto registrado.")
                    }
                    loadPersonDetail(person, _uiState.value.period)
                    loadSettlementsSummary(_uiState.value.period)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(res.error),
                        )
                    }
                }
            }
        }
    }

    fun deleteSettlement(person: PersonItem, settlementId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = organizationRepository.deletePersonSettlement(settlementId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, feedbackMessage = "Acerto removido.")
                    }
                    loadPersonDetail(person, _uiState.value.period)
                    loadSettlementsSummary(_uiState.value.period)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = UserMessageMapper.mapAppError(res.error),
                        )
                    }
                }
            }
        }
    }

    fun savePerson(
        editing: PersonItem?,
        payload: UpsertPersonPayload,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = if (editing == null) {
                organizationRepository.createPerson(payload)
            } else {
                organizationRepository.updatePerson(editing.id, payload)
            }
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedPerson = if (it.selectedPerson?.id == result.data.id) result.data else it.selectedPerson,
                            feedbackMessage = if (editing == null) "Pessoa adicionada." else "Pessoa atualizada.",
                        )
                    }
                    onDone()
                    loadPeople()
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

    fun deletePerson(person: PersonItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val result = organizationRepository.deletePerson(person.id)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedPerson = null,
                            feedbackMessage = "Pessoa removida.",
                        )
                    }
                    onDone()
                    loadPeople()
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
fun PeopleScreen(
    viewModel: PeopleViewModel,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
    focusPersonId: String? = null,
    focusPeriod: YearMonthPeriod? = null,
    onFocusPersonConsumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingPerson by remember { mutableStateOf<PersonItem?>(null) }

    LaunchedEffect(focusPersonId, uiState.people) {
        val targetId = focusPersonId ?: return@LaunchedEffect
        if (focusPeriod != null) viewModel.syncPeriod(focusPeriod)
        val match = uiState.people.firstOrNull { it.id == targetId }
        if (match != null) {
            viewModel.openPersonDetail(match)
            onFocusPersonConsumed()
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val activeCount = remember(uiState.people) { uiState.people.count { it.status != "inactive" } }
    val inactiveCount = remember(uiState.people) { uiState.people.count { it.status == "inactive" } }
    val filteredPeople = remember(uiState.people, uiState.statusFilter, uiState.query) {
        val q = uiState.query.trim().lowercase()
        uiState.people.filter { person ->
            val matchesStatus = when (uiState.statusFilter) {
                PeopleStatusFilter.ACTIVE -> person.status != "inactive"
                PeopleStatusFilter.INACTIVE -> person.status == "inactive"
            }
            val matchesQuery = q.isEmpty() ||
                person.name.lowercase().contains(q) ||
                (person.email?.lowercase()?.contains(q) == true)
            matchesStatus && matchesQuery
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalInstanceBaseUrl provides uiState.instanceBaseUrl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            OpenMonetisPullToRefreshBox(
            indicatorTopPadding = statusTop + 62.dp,
                isRefreshing = uiState.isLoading && uiState.people.isNotEmpty(),
                onRefresh = viewModel::loadPeople,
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
                    item(key = "people_month_bar") {
                        OpenMonetisFullWidthMonthBar(
                            label = uiState.period.fullLabelPtBr(),
                            onPrevious = viewModel::previousMonth,
                            onNext = viewModel::nextMonth,
                        )
                    }

                    // Search + Active/Inactive tabs (exact parity with web people-page.tsx)
                    item(key = "people_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OpenMonetisTextField(
                                value = uiState.query,
                                onValueChange = viewModel::onQueryChanged,
                                label = "",
                                placeholder = "Buscar pessoas...",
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
                                    PeopleStatusFilter.ACTIVE to "Ativas ($activeCount)",
                                    PeopleStatusFilter.INACTIVE to "Inativas ($inactiveCount)",
                                ).forEach { (filter, label) ->
                                    val isSelected = filter == uiState.statusFilter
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
                                            .clickable { viewModel.onStatusFilterSelected(filter) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (isSelected) colors.foreground else colors.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Monthly settlements summary card when there are receivables
                    val settlements = uiState.settlementsSummary
                    if (settlements != null && (settlements.totalReceivableAmount > 0.004 || settlements.pendingCount > 0)) {
                        item(key = "people_settlements_banner") {
                            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "A receber em ${uiState.period.shortLabelPtBr()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                        OpenMonetisMoneyText(
                                            amount = settlements.totalReceivableAmount,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.brandStrong,
                                            animateChanges = false,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(colors.brand.copy(alpha = if (colors.isDark) 0.20f else 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = "${settlements.pendingCount} pendente(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.brandStrong,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.people.isEmpty() && uiState.isLoading) {
                        item(key = "people_loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colors.brand)
                            }
                        }
                    } else if (uiState.people.isEmpty() && uiState.errorMessage != null) {
                        item(key = "people_error") {
                            OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                        }
                    } else if (filteredPeople.isEmpty()) {
                        item(key = "people_empty") {
                            OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Outlined.Groups, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (uiState.query.isNotBlank()) {
                                            "Nenhuma pessoa encontrada"
                                        } else if (uiState.statusFilter == PeopleStatusFilter.INACTIVE) {
                                            "Nenhuma pessoa inativa"
                                        } else {
                                            "Nenhuma pessoa cadastrada"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.foreground,
                                    )
                                    Text(
                                        text = "Cadastre quem participa dos lançamentos e divisões.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    } else {
                        items(items = filteredPeople, key = { it.id }) { person ->
                            val settlementEntry = uiState.settlementByPersonId[person.id]
                            OpenMonetisSurfaceCard(
                                modifier = Modifier.clickable { viewModel.openPersonDetail(person) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    OpenMonetisPersonAvatar(
                                        name = person.name,
                                        avatarUrl = person.effectiveAvatarUrl,
                                        size = 44.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = person.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                color = colors.foreground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (person.isAdmin) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                        .background(colors.secondary)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = "Titular",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.mutedForeground,
                                                    )
                                                }
                                            }
                                        }
                                        val sub = person.email?.takeIf { it.isNotBlank() }
                                            ?: person.note?.takeIf { it.isNotBlank() }
                                            ?: if (person.isAdmin) "Conta principal" else "Toque para ver acertos e extrato"
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    // Monthly settlement balance indicator per person
                                    if (settlementEntry != null && !person.isAdmin) {
                                        val bal = settlementEntry.balance
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            when (bal.status) {
                                                "receivable" -> {
                                                    OpenMonetisMoneyText(
                                                        amount = bal.receivableAmount,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = colors.brandStrong,
                                                        animateChanges = false,
                                                    )
                                                    Text(
                                                        text = "A receber",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.brandStrong,
                                                    )
                                                }
                                                "credit" -> {
                                                    OpenMonetisMoneyText(
                                                        amount = bal.creditAmount,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = colors.info,
                                                        animateChanges = false,
                                                    )
                                                    Text(
                                                        text = "Crédito",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.info,
                                                    )
                                                }
                                                else -> if (bal.dueAmount > 0.004) {
                                                    Text(
                                                        text = "Quitado",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = colors.success,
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
            }

            OpenMonetisGlassTopBar(
                title = "Pessoas",
                hazeState = hazeState,
                navigationIcon = if (showBackButton) {
                    {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Voltar",
                                tint = colors.foreground,
                            )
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
                    editingPerson = null
                    showEditor = true
                },
                shape = CircleShape,
                containerColor = colors.primary,
                contentColor = colors.primaryForeground,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
            ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Nova pessoa", modifier = Modifier.size(24.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
            )
        }

        val selected = uiState.selectedPerson
        if (selected != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = viewModel::dismissPersonDetail,
                sheetState = sheetState,
                containerColor = colors.card,
                contentColor = colors.foreground,
            ) {
                PersonDetailSheet(
                    person = selected,
                    periodLabel = uiState.period.shortLabelPtBr(),
                    summary = uiState.selectedSummary,
                    settlementSnapshot = uiState.selectedSettlementSnapshot,
                    transactions = uiState.selectedPersonTransactions,
                    isLoading = uiState.isLoadingDetail,
                    isSubmitting = uiState.isSubmitting,
                    onEdit = {
                        viewModel.dismissPersonDetail()
                        editingPerson = selected
                        showEditor = true
                    },
                    onDelete = {
                        viewModel.deletePerson(selected) {}
                    },
                    onCreateSettlement = { amount, receivedAt, note ->
                        viewModel.createSettlement(selected, amount, receivedAt, note)
                    },
                    onDeleteSettlement = { settlementId ->
                        viewModel.deleteSettlement(selected, settlementId)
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
                PersonEditorSheet(
                    editing = editingPerson,
                    isSubmitting = uiState.isSubmitting,
                    onSave = { payload ->
                        viewModel.savePerson(editingPerson, payload) {
                            showEditor = false
                        }
                    },
                )
            }
        }
    }
}

private enum class PersonDetailTab(val label: String) {
    PANEL("Painel"),
    TRANSACTIONS("Lançamentos"),
}

@Composable
private fun PersonDetailSheet(
    person: PersonItem,
    periodLabel: String,
    summary: PersonFinancialSummary?,
    settlementSnapshot: PersonSettlementSnapshot?,
    transactions: List<TransactionItem>,
    isLoading: Boolean,
    isSubmitting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCreateSettlement: (amount: Double, receivedAt: String, note: String?) -> Unit,
    onDeleteSettlement: (settlementId: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var activeTab by remember(person.id) { mutableStateOf(PersonDetailTab.PANEL) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showSettlementDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .swipeBetweenTabs(
                currentIndex = PersonDetailTab.entries.indexOf(activeTab),
                tabCount = PersonDetailTab.entries.size,
            ) { activeTab = PersonDetailTab.entries[it] }
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header with avatar, name, role, and quick Edit/Delete icons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OpenMonetisPersonAvatar(
                name = person.name,
                avatarUrl = person.effectiveAvatarUrl,
                size = 54.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(person.name, style = MaterialTheme.typography.headlineSmall, color = colors.foreground)
                val roleLabel = buildString {
                    append(if (person.isAdmin) "Titular da conta" else "Pessoa externa")
                    if (person.status == "inactive") append(" · Inativa")
                }
                Text(roleLabel, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
            }
            IconButton(onClick = onEdit, enabled = !isSubmitting) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = colors.foreground)
            }
            if (!person.isAdmin) {
                IconButton(onClick = { confirmDelete = true }, enabled = !isSubmitting) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir", tint = colors.destructive)
                }
            }
        }

        // Internal tabs: Painel | Lançamentos (parity with web person-details-page.tsx)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.secondary)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
            PersonDetailTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val label = if (tab == PersonDetailTab.TRANSACTIONS && transactions.isNotEmpty()) {
                    "${tab.label} (${transactions.size})"
                } else {
                    tab.label
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(innerRadius))
                        .background(if (isSelected) colors.card else colors.secondary)
                        .clickable { activeTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) colors.foreground else colors.mutedForeground,
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = colors.brand)
            }
        } else if (activeTab == PersonDetailTab.PANEL) {
            // 1. Financial Summary Card
            OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Despesas em $periodLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                    if (summary != null) {
                        OpenMonetisMoneyText(
                            amount = summary.totalExpenses,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.foreground,
                            animateChanges = false,
                        )
                        if (summary.paymentMethods.isNotEmpty()) {
                            HorizontalDivider(color = colors.border)
                            val totalExp = summary.totalExpenses.coerceAtLeast(1.0)
                            summary.paymentMethods.take(5).forEach { pm ->
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = paymentMethodPtBr(pm.paymentMethod),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                        OpenMonetisMoneyText(
                                            amount = pm.amount,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                            animateChanges = false,
                                        )
                                    }
                                    OpenMonetisTickProgressBar(
                                        progress = (pm.amount / totalExp).toFloat().coerceIn(0f, 1f),
                                        fillColor = colors.brand,
                                        height = 7.dp,
                                    )
                                }
                            }
                        }
                    } else {
                        Text("Sem movimentações no período.", style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground)
                    }
                }
            }

            // 2. Person Settlements Card (Acertos e Pagamentos) — non-admin people
            if (!person.isAdmin && settlementSnapshot != null) {
                val bal = settlementSnapshot.balance
                OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Acertos em $periodLabel",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.foreground,
                            )
                            val (statusText, statusColor) = when (bal.status) {
                                "receivable" -> "A receber" to colors.brandStrong
                                "credit" -> "Crédito" to colors.info
                                else -> "Quitado" to colors.success
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = statusColor,
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Atribuído", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                OpenMonetisMoneyText(
                                    amount = bal.dueAmount,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                    animateChanges = false,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Recebido", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                OpenMonetisMoneyText(
                                    amount = bal.coveredAmount,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.success,
                                    animateChanges = false,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (bal.creditAmount > 0.004) "Crédito" else "Pendente",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mutedForeground,
                                )
                                OpenMonetisMoneyText(
                                    amount = if (bal.creditAmount > 0.004) bal.creditAmount else bal.receivableAmount,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (bal.receivableAmount > 0.004) colors.brandStrong else colors.success,
                                    animateChanges = false,
                                )
                            }
                        }

                        OpenMonetisPrimaryButton(
                            text = "Registrar acerto",
                            onClick = { showSettlementDialog = true },
                            enabled = !isSubmitting,
                            leadingIcon = Icons.Outlined.Payments,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (settlementSnapshot.settlements.isNotEmpty()) {
                            HorizontalDivider(color = colors.border)
                            settlementSnapshot.settlements.forEachIndexed { idx, record ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (record.source == "invoicePayment") "Pagamento de fatura" else (record.note ?: "Acerto manual"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = MoneyFormatter.formatCompactDatePtBr(record.receivedAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                    OpenMonetisMoneyText(
                                        amount = record.amount,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.success,
                                        animateChanges = false,
                                    )
                                    if (record.source == "manual") {
                                        IconButton(
                                            onClick = { onDeleteSettlement(record.id) },
                                            enabled = !isSubmitting,
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remover acerto",
                                                tint = colors.destructive,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                if (idx < settlementSnapshot.settlements.lastIndex) {
                                    HorizontalDivider(color = colors.border)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Contact & Note info
            if (!person.email.isNullOrBlank() || !person.note.isNullOrBlank()) {
                OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        person.email?.takeIf { it.isNotBlank() }?.let {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("E-mail", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                            }
                        }
                        person.note?.takeIf { it.isNotBlank() }?.let {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Observação", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                            }
                        }
                    }
                }
            }
        } else {
            // Transactions Tab for this person
            OpenMonetisSurfaceCard(containerColor = colors.background, contentPadding = PaddingValues(0.dp)) {
                if (transactions.isEmpty()) {
                    Text(
                        text = "Nenhum lançamento em $periodLabel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(18.dp),
                    )
                } else {
                    transactions.forEachIndexed { idx, tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OpenMonetisTransactionSubline(
                                    prefixText = listOfNotNull(
                                        MoneyFormatter.formatCompactDatePtBr(tx.purchaseDate),
                                        tx.categoryName,
                                    ).joinToString(" · "),
                                    sourceName = tx.cardName ?: tx.accountName,
                                    sourceLogo = tx.cardLogo ?: tx.accountLogo ?: tx.sourceAccountLogo,
                                    isCardSource = tx.cardId != null || tx.cardName != null,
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
                            HorizontalDivider(modifier = Modifier.padding(start = 64.dp), color = colors.border)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showSettlementDialog) {
        val suggestedAmount = settlementSnapshot?.balance?.receivableAmount?.takeIf { it > 0.004 } ?: 0.0
        RegisterSettlementDialog(
            personName = person.name,
            suggestedAmount = suggestedAmount,
            onDismiss = { showSettlementDialog = false },
            onConfirm = { amount, receivedAt, note ->
                showSettlementDialog = false
                onCreateSettlement(amount, receivedAt, note)
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir pessoa?") },
            text = { Text("\"${person.name}\" será removida se não possuir lançamentos vinculados.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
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

@Composable
private fun RegisterSettlementDialog(
    personName: String,
    suggestedAmount: Double,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, receivedAt: String, note: String?) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var amountInput by remember {
        mutableStateOf(
            if (suggestedAmount > 0.004) formatDoubleToBrlMask(suggestedAmount) else "",
        )
    }
    var dateInput by remember { mutableStateOf(LocalDate.now().toString()) }
    var noteInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Registrar acerto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Informe o valor recebido de $personName.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )
                OpenMonetisCurrencyField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        localError = null
                    },
                    label = "Valor do acerto",
                    placeholder = "0,00",
                )
                OpenMonetisDatePickerField(
                    label = "Data do pagamento",
                    isoDate = dateInput,
                    onDateSelected = { dateInput = it },
                )
                OpenMonetisTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = "Observação (opcional)",
                    placeholder = "Ex.: Pix recebido",
                )
                if (!localError.isNullOrBlank()) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = parseBrlCurrencyMask(amountInput)
                    if (parsed == null || parsed <= 0.0) {
                        localError = "Informe um valor válido."
                        return@TextButton
                    }
                    onConfirm(parsed, dateInput.trim().ifEmpty { LocalDate.now().toString() }, noteInput)
                },
            ) {
                Text("Registrar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun PersonEditorSheet(
    editing: PersonItem?,
    isSubmitting: Boolean,
    onSave: (UpsertPersonPayload) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var email by remember(editing?.id) { mutableStateOf(editing?.email.orEmpty()) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var selectedAvatar by remember(editing?.id) { mutableStateOf(editing?.avatarUrl) }
    var isActive by remember(editing?.id) { mutableStateOf(editing?.status != "inactive") }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = if (editing == null) "Nova pessoa" else "Editar pessoa",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )

        // Avatar gallery picker
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Avatar", style = MaterialTheme.typography.labelLarge, color = colors.mutedForeground)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OpenMonetisAvatarCatalog.presetAvatarPaths.forEach { path ->
                    val chosen = selectedAvatar == path
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) colors.brandStrong else colors.border,
                                shape = CircleShape,
                            )
                            .clickable { selectedAvatar = if (chosen) null else path }
                            .padding(3.dp),
                    ) {
                        OpenMonetisPersonAvatar(
                            name = name.ifBlank { "?" },
                            avatarUrl = path,
                            size = 44.dp,
                        )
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
            label = "Nome",
            placeholder = "Ex.: Ana, João",
        )
        OpenMonetisTextField(
            value = email,
            onValueChange = { email = it },
            label = "E-mail (opcional)",
            placeholder = "nome@exemplo.com",
        )
        OpenMonetisTextField(
            value = note,
            onValueChange = { note = it },
            label = "Observação (opcional)",
            placeholder = "Anotações sobre a pessoa",
            singleLine = false,
        )

        if (editing != null && !editing.isAdmin) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Pessoa ativa", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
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
            text = if (isSubmitting) "Salvando..." else if (editing == null) "Criar pessoa" else "Salvar alterações",
            loading = isSubmitting,
            onClick = {
                val trimmedName = name.trim()
                if (trimmedName.isEmpty()) {
                    localError = "Informe o nome."
                    return@OpenMonetisPrimaryButton
                }
                onSave(
                    UpsertPersonPayload(
                        name = trimmedName,
                        email = email.trim().takeIf { it.isNotEmpty() },
                        avatarUrl = selectedAvatar,
                        note = note.trim().takeIf { it.isNotEmpty() },
                        status = if (isActive) "active" else "inactive",
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun paymentMethodPtBr(raw: String): String = when (raw) {
    "pix" -> "Pix"
    "credit_card" -> "Cartão de crédito"
    "debit_card" -> "Cartão de débito"
    "bank_transfer" -> "Transferência"
    "boleto" -> "Boleto"
    "cash" -> "Dinheiro"
    "benefits" -> "Benefício"
    else -> raw
}
