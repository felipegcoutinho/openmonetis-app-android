package com.openmonetis.feature.home.organization

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.openmonetis.core.designsystem.components.OpenMonetisPullToRefreshBox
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
import androidx.compose.ui.platform.LocalContext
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
import com.openmonetis.core.designsystem.components.OpenMonetisFullWidthMonthBar
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AppResult
import com.openmonetis.core.model.AttachmentCounts
import com.openmonetis.core.model.AttachmentGalleryItem
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.YearMonthPeriod
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class AttachmentKindFilter(val apiValue: String?, val label: String) {
    ALL(null, "Todos"),
    IMAGE("image", "Imagens"),
    PDF("pdf", "PDFs"),
}

data class AttachmentsUiState(
    val instanceBaseUrl: String? = null,
    val period: YearMonthPeriod = YearMonthPeriod.current(),
    val kindFilter: AttachmentKindFilter = AttachmentKindFilter.ALL,
    val query: String = "",
    val items: List<AttachmentGalleryItem> = emptyList(),
    val counts: AttachmentCounts = AttachmentCounts(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
)

class AttachmentsViewModel(
    private val organizationRepository: OrganizationRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttachmentsUiState())
    val uiState: StateFlow<AttachmentsUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.sessionSnapshot.collect { snap ->
                _uiState.update { it.copy(instanceBaseUrl = snap.instanceConfig?.baseUrl) }
            }
        }
        loadAttachments()
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun previousMonth() {
        val next = _uiState.value.period.previous()
        _uiState.update { it.copy(period = next) }
        loadAttachments(period = next)
    }

    fun nextMonth() {
        val next = _uiState.value.period.next()
        _uiState.update { it.copy(period = next) }
        loadAttachments(period = next)
    }

    fun selectKind(kind: AttachmentKindFilter) {
        _uiState.update { it.copy(kindFilter = kind) }
        loadAttachments(kind = kind)
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadAttachments()
        }
    }

    fun loadAttachments(
        period: YearMonthPeriod = _uiState.value.period,
        kind: AttachmentKindFilter = _uiState.value.kindFilter,
    ) {
        viewModelScope.launch {
            val query = _uiState.value.query.trim().takeIf { it.isNotEmpty() }
            if (kind == AttachmentKindFilter.ALL && query == null) {
                val cached = organizationRepository.readCachedAttachments(period.apiValue)
                if (cached != null) {
                    _uiState.update { it.copy(items = cached.items, counts = cached.counts) }
                }
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val result = organizationRepository.refreshAttachments(
                period = period.apiValue,
                kind = kind.apiValue,
                query = query,
            )
            val error = result.error
            _uiState.update {
                it.copy(
                    items = result.data?.items ?: it.items,
                    counts = result.data?.counts ?: it.counts,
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

    fun openAttachment(item: AttachmentGalleryItem, onUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = organizationRepository.fetchAttachmentDownloadUrl(item.id)) {
                is AppResult.Success -> onUrlReady(result.data.url)
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = UserMessageMapper.mapAppError(result.error)) }
                }
            }
        }
    }

    fun deleteAttachment(item: AttachmentGalleryItem) {
        viewModelScope.launch {
            when (val result = organizationRepository.deleteAttachment(item.id)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Anexo excluído.") }
                    loadAttachments()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = UserMessageMapper.mapAppError(result.error)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsScreen(
    viewModel: AttachmentsViewModel,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDelete by remember { mutableStateOf<AttachmentGalleryItem?>(null) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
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
                isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
                onRefresh = { viewModel.loadAttachments() },
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .swipeBetweenTabs(
                            currentIndex = AttachmentKindFilter.entries.indexOf(uiState.kindFilter),
                            tabCount = AttachmentKindFilter.entries.size,
                        ) { viewModel.selectKind(AttachmentKindFilter.entries[it]) },
                    contentPadding = PaddingValues(
                        top = statusTop + 76.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = navBottom + 36.dp + extraBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "att_month_bar") {
                        OpenMonetisFullWidthMonthBar(
                            label = uiState.period.fullLabelPtBr(),
                            onPrevious = viewModel::previousMonth,
                            onNext = viewModel::nextMonth,
                        )
                    }

                    item(key = "att_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OpenMonetisTextField(
                                value = uiState.query,
                                onValueChange = viewModel::onQueryChanged,
                                label = "",
                                placeholder = "Buscar comprovante ou lançamento...",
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AttachmentKindFilter.entries.forEach { kind ->
                                    val selected = uiState.kindFilter == kind
                                    val count = when (kind) {
                                        AttachmentKindFilter.ALL -> uiState.counts.all
                                        AttachmentKindFilter.IMAGE -> uiState.counts.images
                                        AttachmentKindFilter.PDF -> uiState.counts.pdfs
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(if (selected) colors.accent else colors.card)
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) colors.brandStrong else colors.border,
                                                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                            )
                                            .clickable { viewModel.selectKind(kind) }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = if (count > 0) "${kind.label} ($count)" else kind.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.foreground else colors.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.items.isEmpty() && uiState.isLoading) {
                        item(key = "att_loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.brand)
                            }
                        }
                    } else if (uiState.items.isEmpty() && uiState.errorMessage != null) {
                        item(key = "att_error") {
                            OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                        }
                    } else if (uiState.items.isEmpty()) {
                        item(key = "att_empty") {
                            OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(34.dp))
                                    Text("Nenhum anexo neste mês", style = MaterialTheme.typography.titleMedium, color = colors.foreground)
                                    Text("Comprovantes enviados nos lançamentos aparecem aqui.", style = MaterialTheme.typography.bodyMedium, color = colors.mutedForeground)
                                }
                            }
                        }
                    } else {
                        items(items = uiState.items, key = { it.id }) { item ->
                            val isPdf = item.mimeType.contains("pdf", ignoreCase = true)
                            OpenMonetisSurfaceCard(
                                modifier = Modifier.clickable {
                                    viewModel.openAttachment(item) { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.brandStrong.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Image,
                                            contentDescription = null,
                                            tint = colors.brandStrong,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.transactionName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.fileName} · ${formatFileSize(item.fileSize)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            OpenMonetisPersonAvatar(
                                                name = item.personName,
                                                avatarUrl = item.personAvatarUrl,
                                                size = 18.dp,
                                            )
                                            Text(
                                                text = "${item.personName} · ${MoneyFormatter.formatCompactDatePtBr(item.purchaseDate)}",
                                                style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                                color = colors.mutedForeground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        OpenMonetisMoneyText(
                                            amount = if (item.transactionType == "expense") -abs(item.transactionAmount) else abs(item.transactionAmount),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (item.transactionType == "income") colors.success else colors.foreground,
                                            animateChanges = false,
                                        )
                                        IconButton(
                                            onClick = { pendingDelete = item },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Excluir anexo",
                                                tint = colors.destructive,
                                                modifier = Modifier.size(18.dp),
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
                title = "Anexos",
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

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + 16.dp + extraBottomPadding),
            )
        }

        val toDelete = pendingDelete
        if (toDelete != null) {
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Excluir anexo?") },
                text = { Text("\"${toDelete.fileName}\" será removido de todos os lançamentos vinculados.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDelete = null
                            viewModel.deleteAttachment(toDelete)
                        },
                    ) {
                        Text("Excluir", color = colors.destructive)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
                },
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(Locale.forLanguageTag("pt-BR"), bytes / 1_048_576.0)
    bytes >= 1_024L -> "${bytes / 1_024L} KB"
    else -> "$bytes B"
}
