package com.openmonetis.feature.home.notes

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.swipeBetweenTabs
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisOfflinePill
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.NoteDraftPayload
import com.openmonetis.core.model.NoteItem
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }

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
            isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
            onRefresh = { viewModel.loadNotes() },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .swipeBetweenTabs(
                        currentIndex = NotesStatusFilter.entries.indexOf(uiState.statusFilter),
                        tabCount = NotesStatusFilter.entries.size,
                    ) { viewModel.selectStatus(NotesStatusFilter.entries[it]) },
                contentPadding = PaddingValues(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 100.dp + extraBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Status toggle + Search + Kind chips
                item(key = "notes_filters") {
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
                            NotesStatusFilter.entries.forEach { status ->
                                val selected = status == uiState.statusFilter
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
                                        .clickable { viewModel.selectStatus(status) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }

                        OpenMonetisTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChanged,
                            label = "",
                            placeholder = "Buscar notas ou tarefas...",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = colors.mutedForeground,
                                )
                            },
                            trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Limpar",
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
                        ) {
                            NotesKindFilter.entries.forEach { kind ->
                                val selected = kind == uiState.kindFilter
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
                                        text = kind.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.items.isEmpty() && uiState.isLoading) {
                    item(key = "notes_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.brand)
                        }
                    }
                } else if (uiState.items.isEmpty() && uiState.errorMessage != null) {
                    item(key = "notes_error") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OpenMonetisStatusBanner(message = uiState.errorMessage.orEmpty(), tone = BannerTone.ERROR)
                            OpenMonetisSecondaryButton(
                                text = "Tentar novamente",
                                onClick = { viewModel.loadNotes() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else if (uiState.items.isEmpty()) {
                    item(key = "notes_empty") {
                        OpenMonetisSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = colors.mutedForeground,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = "Nenhuma nota encontrada",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = "Use o botão + para criar lembretes, listas ou anotações.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                    }
                } else {
                    items(items = uiState.items, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = {
                                editingNote = note
                                showEditor = true
                            },
                            onToggleTask = { viewModel.toggleTaskCompletion(note) },
                            onToggleChecklistItem = { itemId, completed ->
                                viewModel.toggleChecklistItem(note, itemId, completed)
                            },
                        )
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Notas e tarefas",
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
                editingNote = null
                showEditor = true
            },
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 20.dp + extraBottomPadding),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Nova nota",
                modifier = Modifier.size(24.dp),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 16.dp + extraBottomPadding),
        )
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            NoteEditorSheetContent(
                editingNote = editingNote,
                isSubmitting = uiState.isSubmitting,
                onSave = { draft ->
                    viewModel.saveNote(editingNote, draft) {
                        showEditor = false
                    }
                },
                onArchiveToggle = { note ->
                    viewModel.setArchived(note, !note.isArchived) {
                        showEditor = false
                    }
                },
                onDelete = { note ->
                    viewModel.deleteNote(note) {
                        showEditor = false
                    }
                },
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteItem,
    onClick: () -> Unit,
    onToggleTask: () -> Unit,
    onToggleChecklistItem: (itemId: String, currentCompleted: Boolean) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val isOverdueTask = remember(note.kind, note.dueDate, note.isCompleted) {
        if (note.kind != "task" || note.isCompleted || note.dueDate.isNullOrBlank()) return@remember false
        val parsed = runCatching { LocalDate.parse(note.dueDate) }.getOrNull() ?: return@remember false
        parsed.isBefore(LocalDate.now())
    }

    OpenMonetisSurfaceCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (note.kind) {
                "task" -> {
                    IconButton(
                        onClick = onToggleTask,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = if (note.isCompleted) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "Alternar tarefa",
                            tint = if (note.isCompleted) colors.success else colors.brandStrong,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                "checklist" -> {
                    Icon(
                        imageVector = Icons.Outlined.Checklist,
                        contentDescription = null,
                        tint = colors.brandStrong,
                        modifier = Modifier.size(22.dp),
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = colors.info,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (note.kind == "task" && note.isCompleted) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                    ),
                    color = if (note.kind == "task" && note.isCompleted) colors.mutedForeground else colors.foreground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (note.kind == "task" && !note.dueDate.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Event,
                            contentDescription = null,
                            tint = if (isOverdueTask) colors.destructive else colors.mutedForeground,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = MoneyFormatter.formatCompactDatePtBr(note.dueDate!!),
                            style = MaterialTheme.typography.labelSmall.asTabularMono(),
                            color = if (isOverdueTask) colors.destructive else colors.mutedForeground,
                        )
                    }
                }
            }

            if (note.kind == "checklist" && note.totalItemCount > 0) {
                Text(
                    text = "${note.completedItemCount}/${note.totalItemCount}",
                    style = MaterialTheme.typography.labelSmall.asTabularMono(),
                    color = colors.mutedForeground,
                )
            }
        }

        if (note.kind == "text" && !note.content.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = note.content.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        } else if (note.kind == "task" && !note.content.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = note.content.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else if (note.kind == "checklist" && note.items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            val fraction = (note.completionPercentage / 100f).coerceIn(0f, 1f)
            val animated by animateFloatAsState(
                targetValue = fraction,
                animationSpec = OpenMonetisMotion.gentleSpring(),
                label = "checklistProgress",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(colors.secondary),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(6.dp)
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(if (fraction >= 1f) colors.success else colors.brand),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                note.items.take(5).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklistItem(item.id, item.isCompleted) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.isCompleted) colors.success else colors.mutedForeground,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (item.isCompleted) colors.mutedForeground else colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (note.items.size > 5) {
                    Text(
                        text = "+${note.items.size - 5} itens",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(start = 28.dp, top = 2.dp),
                    )
                }
            }
        }
    }
}

private data class DraftChecklistRow(
    val id: String?,
    val text: String,
    val isCompleted: Boolean,
)

@Composable
internal fun NoteEditorSheetContent(
    editingNote: NoteItem?,
    isSubmitting: Boolean,
    onSave: (NoteDraftPayload) -> Unit,
    onArchiveToggle: (NoteItem) -> Unit,
    onDelete: (NoteItem) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var kind by remember(editingNote?.id) { mutableStateOf(editingNote?.kind ?: "task") }
    var title by remember(editingNote?.id) { mutableStateOf(editingNote?.title.orEmpty()) }
    var content by remember(editingNote?.id) { mutableStateOf(editingNote?.content.orEmpty()) }
    var dueDate by remember(editingNote?.id) {
        mutableStateOf(editingNote?.dueDate ?: LocalDate.now().plusDays(1).toString())
    }
    val checklistRows = remember(editingNote?.id) {
        mutableStateListOf<DraftChecklistRow>().apply {
            if (editingNote != null && editingNote.items.isNotEmpty()) {
                addAll(editingNote.items.map { DraftChecklistRow(it.id, it.text, it.isCompleted) })
            } else {
                add(DraftChecklistRow(null, "", false))
            }
        }
    }
    var localError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = if (editingNote == null) "Nova anotação" else "Editar anotação",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )

        // Kind selector (editable on create, locked on edit)
        if (editingNote == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "task" to ("Tarefa" to Icons.Outlined.TaskAlt),
                    "checklist" to ("Checklist" to Icons.Outlined.Checklist),
                    "text" to ("Texto" to Icons.Outlined.Description),
                ).forEach { (value, labelAndIcon) ->
                    val selected = kind == value
                    Row(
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
                                kind = value
                                localError = null
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = labelAndIcon.first,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.foreground else colors.mutedForeground,
                        )
                    }
                }
            }
        }

        OpenMonetisTextField(
            value = title,
            onValueChange = {
                title = it
                localError = null
            },
            label = "Título",
            placeholder = when (kind) {
                "task" -> "Ex.: Revisar seguro do carro"
                "checklist" -> "Ex.: Compras do mês"
                else -> "Ex.: Metas de viagem"
            },
        )

        when (kind) {
            "text" -> {
                OpenMonetisTextField(
                    value = content,
                    onValueChange = {
                        content = it
                        localError = null
                    },
                    label = "Conteúdo",
                    placeholder = "Escreva sua anotação...",
                    singleLine = false,
                )
            }

            "task" -> {
                OpenMonetisDatePickerField(
                    label = "Data limite",
                    isoDate = dueDate,
                    onDateSelected = {
                        dueDate = it
                        localError = null
                    },
                    placeholder = "Escolher data limite",
                )
                OpenMonetisTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Detalhes (opcional)",
                    placeholder = "Observações da tarefa",
                    singleLine = false,
                )
            }

            "checklist" -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Itens da lista",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.mutedForeground,
                    )
                    checklistRows.forEachIndexed { index, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OpenMonetisTextField(
                                    value = row.text,
                                    onValueChange = { next ->
                                        checklistRows[index] = row.copy(text = next)
                                        localError = null
                                    },
                                    label = "",
                                    placeholder = "Item ${index + 1}",
                                )
                            }
                            if (checklistRows.size > 1) {
                                IconButton(onClick = { checklistRows.removeAt(index) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remover item",
                                        tint = colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    }
                    OpenMonetisSecondaryButton(
                        text = "Adicionar item",
                        onClick = { checklistRows.add(DraftChecklistRow(null, "", false)) },
                        leadingIcon = Icons.Outlined.Add,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (!localError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
        }

        OpenMonetisPrimaryButton(
            text = if (isSubmitting) "Salvando..." else if (editingNote == null) "Criar" else "Salvar alterações",
            loading = isSubmitting,
            onClick = {
                val trimmedTitle = title.trim()
                if (trimmedTitle.isEmpty()) {
                    localError = "Informe um título."
                    return@OpenMonetisPrimaryButton
                }
                val draft: NoteDraftPayload = when (kind) {
                    "text" -> {
                        if (content.trim().isEmpty()) {
                            localError = "Informe o conteúdo da anotação."
                            return@OpenMonetisPrimaryButton
                        }
                        NoteDraftPayload.TextNote(title = trimmedTitle, content = content.trim())
                    }
                    "task" -> {
                        val date = dueDate.trim()
                        if (runCatching { LocalDate.parse(date) }.isFailure) {
                            localError = "Use a data no formato AAAA-MM-DD."
                            return@OpenMonetisPrimaryButton
                        }
                        NoteDraftPayload.TaskNote(
                            title = trimmedTitle,
                            content = content.trim().takeIf { it.isNotEmpty() },
                            dueDate = date,
                            isCompleted = editingNote?.isCompleted ?: false,
                        )
                    }
                    else -> {
                        val validItems = checklistRows.mapNotNull { r ->
                            val t = r.text.trim()
                            if (t.isEmpty()) null else r.id to (t to r.isCompleted)
                        }
                        if (validItems.isEmpty()) {
                            localError = "Adicione pelo menos um item à lista."
                            return@OpenMonetisPrimaryButton
                        }
                        NotesViewModel.buildChecklistDraft(trimmedTitle, validItems)
                    }
                }
                onSave(draft)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (editingNote != null) {
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OpenMonetisSecondaryButton(
                    text = if (editingNote.isArchived) "Restaurar" else "Arquivar",
                    onClick = { onArchiveToggle(editingNote) },
                    enabled = !isSubmitting,
                    leadingIcon = if (editingNote.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                    modifier = Modifier.weight(1f),
                )
                OpenMonetisSecondaryButton(
                    text = "Excluir",
                    onClick = { confirmDelete = true },
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Outlined.DeleteOutline,
                    contentColor = colors.destructive,
                    borderColor = colors.destructive.copy(alpha = 0.36f),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (confirmDelete && editingNote != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir anotação?") },
            text = { Text("\"${editingNote.title}\" será removida permanentemente.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(editingNote)
                    },
                ) {
                    Text("Excluir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
