package com.openmonetis.feature.home.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.DueDateRuleItem
import com.openmonetis.core.model.DueDateRuleOptions
import com.openmonetis.core.model.DueDateRulesConfig
import java.time.LocalDate
import java.util.UUID

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

private val HOLIDAY_LABELS = mapOf(
    "new_years_day" to "Confraternização Universal",
    "good_friday" to "Sexta-feira Santa",
    "tiradentes" to "Tiradentes",
    "labor_day" to "Dia do Trabalho",
    "independence_day" to "Independência do Brasil",
    "our_lady_aparecida" to "Nossa Senhora Aparecida",
    "all_souls_day" to "Finados",
    "republic_proclamation" to "Proclamação da República",
    "black_consciousness_day" to "Dia da Consciência Negra",
    "christmas" to "Natal",
)

private fun formatIsoDateBr(iso: String): String {
    val parts = iso.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
}

private fun formatMonthDayBr(mmDd: String): String {
    val parts = mmDd.split("-")
    return if (parts.size == 2) "${parts[1]}/${parts[0]}" else mmDd
}

private fun parseBrOrIsoDate(raw: String): String? {
    val trimmed = raw.trim()
    if (ISO_DATE_REGEX.matches(trimmed)) {
        return runCatching { LocalDate.parse(trimmed).toString() }.getOrNull()
    }
    val brParts = trimmed.split("/")
    if (brParts.size == 3) {
        val day = brParts[0].toIntOrNull() ?: return null
        val month = brParts[1].toIntOrNull() ?: return null
        val year = brParts[2].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(year, month, day).toString() }.getOrNull()
    }
    return null
}

private fun summarizeRule(rule: DueDateRuleItem): String {
    val target = if (rule.target == "invoice") "Faturas de cartão" else "Contas a pagar"
    val adjustment = when (rule.adjustment) {
        "previous" -> "Dia útil anterior"
        "none" -> "Manter data original"
        else -> "Próximo dia útil"
    }
    val scope = if (rule.scope == "selected") {
        val count = rule.cardIds.size + rule.transactionIds.size + rule.seriesIds.size
        if (count == 1) "1 selecionado" else "$count selecionados"
    } else {
        if (rule.target == "invoice") "Todos os cartões" else "Todas as contas"
    }
    return "$target · $scope · $adjustment"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsDueDateRulesSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onRetry: () -> Unit,
    onUpdateDraft: ((DueDateRulesConfig) -> DueDateRulesConfig) -> Unit,
    onPreview: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val draft = uiState.dueDateRulesDraft
    val saved = uiState.dueDateRulesSaved
    val isDirty = draft != null && saved != null && draft != saved
    val busy = uiState.isPreviewingDueDateRules || uiState.isSavingDueDateRules

    var editingRule by remember { mutableStateOf<DueDateRuleItem?>(null) }
    var isNewRule by remember { mutableStateOf(false) }
    var showNationalHolidays by remember { mutableStateOf(false) }
    var newHolidayInput by remember { mutableStateOf("") }
    var repeatYearly by remember { mutableStateOf(false) }
    var holidayInputError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.isLoadingDueDateRules && draft == null) {
            item(key = "ddr_loading") {
                SettingsLoadingCard("Carregando regras de vencimento...")
            }
        } else if (uiState.dueDateRulesError != null && draft == null) {
            item(key = "ddr_error") {
                SettingsErrorRetryCard(
                    message = uiState.dueDateRulesError,
                    onRetry = onRetry,
                )
            }
        }

        if (draft != null) {
            // 1. Personalizações e exceções
            item(key = "ddr_rules") {
                SettingsSectionBlock(
                    icon = LucideIcons.ListChecks,
                    title = "Personalizações e exceções",
                    description = "Por padrão, contas a pagar e faturas que vencem em fins de semana e feriados passam para o próximo dia útil.",
                ) {
                    Text(
                        text = "As regras valem para vencimentos de hoje em diante. Pagamentos confirmados mantêm suas datas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )

                    if (draft.rules.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "Nenhuma personalização cadastrada. Contas a pagar e faturas usam o próximo dia útil automaticamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            draft.rules.forEach { rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                        .background(colors.background)
                                        .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                        .clickable(enabled = !busy) {
                                            isNewRule = false
                                            editingRule = rule
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = rule.name.ifBlank { "Nova regra" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                            color = colors.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = summarizeRule(rule),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onUpdateDraft { current ->
                                                current.copy(rules = current.rules.filterNot { it.id == rule.id })
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Trash2,
                                            contentDescription = "Remover regra",
                                            tint = colors.mutedForeground,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OpenMonetisSecondaryButton(
                        text = "Adicionar personalização",
                        enabled = !busy && draft.rules.size < 50,
                        leadingIcon = LucideIcons.Plus,
                        onClick = {
                            isNewRule = true
                            editingRule = DueDateRuleItem(
                                id = UUID.randomUUID().toString(),
                                name = "",
                                target = "payable",
                                scope = "all",
                                adjustment = "next",
                                weekends = true,
                                holidays = true,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 2. Calendário e feriados
            item(key = "ddr_calendar") {
                SettingsSectionBlock(
                    icon = LucideIcons.CalendarDays,
                    title = "Calendário",
                    description = "Dias úteis: segunda a sexta, exceto os feriados considerados.",
                ) {
                    SettingsSwitchRow(
                        title = "Considerar feriados nacionais",
                        subtitle = "Aplica automaticamente o calendário nacional (${uiState.dueDateHolidaysYear}).",
                        checked = draft.calendar.includeNationalHolidays,
                        enabled = !busy,
                        onCheckedChange = { include ->
                            onUpdateDraft { current ->
                                current.copy(
                                    calendar = current.calendar.copy(includeNationalHolidays = include),
                                )
                            }
                        },
                    )

                    if (uiState.dueDateHolidays.isNotEmpty()) {
                        TextButton(
                            onClick = { showNationalHolidays = !showNationalHolidays },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Text(
                                text = if (showNationalHolidays) {
                                    "Ocultar feriados nacionais (${uiState.dueDateHolidays.size})"
                                } else {
                                    "Ver feriados nacionais de ${uiState.dueDateHolidaysYear} (${uiState.dueDateHolidays.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.brandStrong,
                            )
                        }
                        if (showNationalHolidays) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(colors.background)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                uiState.dueDateHolidays.forEach { holiday ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = HOLIDAY_LABELS[holiday.id] ?: holiday.id,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.foreground,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = formatIsoDateBr(holiday.date),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Feriados adicionais",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.foreground,
                        )
                        Text(
                            text = "Inclua feriados estaduais e municipais (DD/MM/AAAA ou AAAA-MM-DD).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                        OpenMonetisTextField(
                            value = newHolidayInput,
                            onValueChange = {
                                newHolidayInput = it
                                holidayInputError = null
                            },
                            label = "Data do feriado",
                            placeholder = "Ex.: 09/07/2026",
                            enabled = !busy,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.clickable(enabled = !busy) { repeatYearly = !repeatYearly },
                        ) {
                            Checkbox(
                                checked = repeatYearly,
                                enabled = !busy,
                                onCheckedChange = { repeatYearly = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                            )
                            Text(
                                text = "Repetir todo ano",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.foreground,
                            )
                        }
                        if (!holidayInputError.isNullOrBlank()) {
                            OpenMonetisStatusBanner(message = holidayInputError.orEmpty(), tone = BannerTone.ERROR)
                        }
                        OpenMonetisSecondaryButton(
                            text = "Adicionar feriado",
                            enabled = !busy && newHolidayInput.isNotBlank(),
                            leadingIcon = LucideIcons.Plus,
                            onClick = {
                                val parsed = parseBrOrIsoDate(newHolidayInput)
                                if (parsed == null) {
                                    holidayInputError = "Informe uma data válida no formato DD/MM/AAAA."
                                    return@OpenMonetisSecondaryButton
                                }
                                if (repeatYearly) {
                                    val mmDd = parsed.substring(5)
                                    if (mmDd in draft.calendar.recurringHolidays) {
                                        holidayInputError = "Este feriado anual já foi adicionado."
                                        return@OpenMonetisSecondaryButton
                                    }
                                    onUpdateDraft { current ->
                                        current.copy(
                                            calendar = current.calendar.copy(
                                                recurringHolidays = (current.calendar.recurringHolidays + mmDd).sorted(),
                                            ),
                                        )
                                    }
                                } else {
                                    if (parsed in draft.calendar.holidays) {
                                        holidayInputError = "Esta data já foi adicionada."
                                        return@OpenMonetisSecondaryButton
                                    }
                                    onUpdateDraft { current ->
                                        current.copy(
                                            calendar = current.calendar.copy(
                                                holidays = (current.calendar.holidays + parsed).sorted(),
                                            ),
                                        )
                                    }
                                }
                                newHolidayInput = ""
                                holidayInputError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (draft.calendar.recurringHolidays.isNotEmpty()) {
                            Text(
                                text = "Todo ano",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                draft.calendar.recurringHolidays.forEach { mmDd ->
                                    HolidayRemovableChip(
                                        label = formatMonthDayBr(mmDd),
                                        enabled = !busy,
                                        onRemove = {
                                            onUpdateDraft { current ->
                                                current.copy(
                                                    calendar = current.calendar.copy(
                                                        recurringHolidays = current.calendar.recurringHolidays.filterNot { it == mmDd },
                                                    ),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (draft.calendar.holidays.isNotEmpty()) {
                            Text(
                                text = "Somente na data",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                draft.calendar.holidays.forEach { iso ->
                                    HolidayRemovableChip(
                                        label = formatIsoDateBr(iso),
                                        enabled = !busy,
                                        onRemove = {
                                            onUpdateDraft { current ->
                                                current.copy(
                                                    calendar = current.calendar.copy(
                                                        holidays = current.calendar.holidays.filterNot { it == iso },
                                                    ),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Preview card (after Revisar alterações)
            val preview = uiState.dueDatePreview
            if (uiState.dueDatePreviewMatchesDraft && preview != null) {
                item(key = "ddr_preview") {
                    SettingsSectionBlock(
                        icon = LucideIcons.Eye,
                        title = "Prévia dos vencimentos",
                        description = "De ${formatIsoDateBr(preview.from)} a ${formatIsoDateBr(preview.through)} · " +
                            if (preview.items.size == 1) "1 vencimento será alterado." else "${preview.items.size} vencimentos serão alterados.",
                    ) {
                        if (preview.items.isEmpty()) {
                            Text(
                                text = "Nenhum vencimento pendente será alterado neste período. As regras também valerão para os próximos cadastros.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                preview.items.take(25).forEachIndexed { idx, item ->
                                    if (idx > 0) HorizontalDivider(color = colors.border)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                            color = colors.foreground,
                                        )
                                        Text(
                                            text = "${formatIsoDateBr(item.currentDueDate)} → ${formatIsoDateBr(item.dueDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.brandStrong,
                                        )
                                        Text(
                                            text = buildString {
                                                append("Original: ${formatIsoDateBr(item.originalDueDate)}")
                                                append(
                                                    when {
                                                        !item.ruleName.isNullOrBlank() -> " · ${item.ruleName}"
                                                        item.dueDate == item.originalDueDate -> " · data original"
                                                        else -> " · ajuste automático"
                                                    },
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Review / Save / Discard actions
            item(key = "ddr_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.dueDatePreviewMatchesDraft) {
                        OpenMonetisPrimaryButton(
                            text = "Salvar regras",
                            enabled = isDirty && !busy,
                            loading = uiState.isSavingDueDateRules,
                            onClick = onSave,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OpenMonetisPrimaryButton(
                            text = "Revisar alterações",
                            enabled = isDirty && !busy,
                            loading = uiState.isPreviewingDueDateRules,
                            onClick = onPreview,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (isDirty) {
                        OpenMonetisSecondaryButton(
                            text = "Descartar alterações",
                            enabled = !busy,
                            onClick = onDiscard,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    val ruleToEdit = editingRule
    if (ruleToEdit != null) {
        DueDateRuleEditorModalSheet(
            initial = ruleToEdit,
            isNew = isNewRule,
            options = uiState.dueDateRuleOptions,
            onSave = { updated ->
                onUpdateDraft { current ->
                    val nextRules = if (isNewRule) {
                        current.rules + updated
                    } else {
                        current.rules.map { if (it.id == updated.id) updated else it }
                    }
                    current.copy(rules = nextRules)
                }
                editingRule = null
            },
            onDismiss = { editingRule = null },
        )
    }
}

@Composable
private fun HolidayRemovableChip(
    label: String,
    enabled: Boolean,
    onRemove: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(colors.secondary)
            .clickable(enabled = enabled, onClick = onRemove)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.foreground,
        )
        Icon(
            imageVector = LucideIcons.X,
            contentDescription = "Remover",
            tint = colors.mutedForeground,
            modifier = Modifier.size(13.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDateRuleEditorModalSheet(
    initial: DueDateRuleItem,
    isNew: Boolean,
    options: DueDateRuleOptions,
    onSave: (DueDateRuleItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var target by remember(initial.id) { mutableStateOf(initial.target) }
    var scope by remember(initial.id) { mutableStateOf(initial.scope) }
    var adjustment by remember(initial.id) { mutableStateOf(initial.adjustment) }
    var weekends by remember(initial.id) { mutableStateOf(initial.weekends) }
    var holidays by remember(initial.id) { mutableStateOf(initial.holidays) }
    var cardIds by remember(initial.id) { mutableStateOf(initial.cardIds.toSet()) }
    var transactionIds by remember(initial.id) { mutableStateOf(initial.transactionIds.toSet()) }
    var seriesIds by remember(initial.id) { mutableStateOf(initial.seriesIds.toSet()) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.foreground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isNew) "Nova regra de vencimento" else "Editar regra",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
            )

            if (!error.isNullOrBlank()) {
                OpenMonetisStatusBanner(message = error.orEmpty(), tone = BannerTone.ERROR)
            }

            OpenMonetisTextField(
                value = name,
                onValueChange = {
                    name = it.take(100)
                    error = null
                },
                label = "Nome da regra",
                placeholder = "Ex.: Cartões antecipam para dia útil anterior",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aplicar a", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                SettingsSegmentedControl(
                    options = listOf("payable" to "Contas a pagar", "invoice" to "Faturas de cartão"),
                    selected = target,
                    onSelected = {
                        target = it
                        scope = "all"
                        cardIds = emptySet()
                        transactionIds = emptySet()
                        seriesIds = emptySet()
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Abrangência", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                SettingsSegmentedControl(
                    options = listOf(
                        "all" to if (target == "invoice") "Todos os cartões" else "Todas as contas",
                        "selected" to "Selecionados",
                    ),
                    selected = scope,
                    onSelected = {
                        scope = it
                        if (it == "all") {
                            cardIds = emptySet()
                            transactionIds = emptySet()
                            seriesIds = emptySet()
                        }
                    },
                )
            }

            if (scope == "selected") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (target == "invoice") "Selecione os cartões" else "Selecione as contas a pagar",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.foreground,
                    )
                    if (target == "invoice") {
                        if (options.cards.isEmpty()) {
                            Text(
                                text = "Nenhum cartão disponível.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        } else {
                            options.cards.forEach { card ->
                                val checked = card.id in cardIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            cardIds = if (checked) cardIds - card.id else cardIds + card.id
                                            error = null
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            cardIds = if (it) cardIds + card.id else cardIds - card.id
                                            error = null
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                                    )
                                    Text(card.name, style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                                }
                            }
                        }
                    } else {
                        if (options.payables.isEmpty()) {
                            Text(
                                text = "Nenhuma conta a pagar disponível.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        } else {
                            options.payables.forEach { item ->
                                val checked = if (item.kind == "series") item.id in seriesIds else item.id in transactionIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (item.kind == "series") {
                                                seriesIds = if (checked) seriesIds - item.id else seriesIds + item.id
                                            } else {
                                                transactionIds = if (checked) transactionIds - item.id else transactionIds + item.id
                                            }
                                            error = null
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if (item.kind == "series") {
                                                seriesIds = if (it) seriesIds + item.id else seriesIds - item.id
                                            } else {
                                                transactionIds = if (it) transactionIds + item.id else transactionIds - item.id
                                            }
                                            error = null
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                                    )
                                    Text(item.name, style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ajustar para", style = MaterialTheme.typography.labelLarge, color = colors.foreground)
                SettingsSegmentedControl(
                    options = listOf(
                        "next" to "Próximo útil",
                        "previous" to "Útil anterior",
                        "none" to "Original",
                    ),
                    selected = adjustment,
                    onSelected = { adjustment = it },
                )
            }

            if (adjustment != "none") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quando o vencimento cair em",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.foreground,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { weekends = !weekends; error = null },
                        ) {
                            Checkbox(
                                checked = weekends,
                                onCheckedChange = { weekends = it; error = null },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                            )
                            Text("Final de semana", style = MaterialTheme.typography.bodySmall, color = colors.foreground)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { holidays = !holidays; error = null },
                        ) {
                            Checkbox(
                                checked = holidays,
                                onCheckedChange = { holidays = it; error = null },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                            )
                            Text("Feriado", style = MaterialTheme.typography.bodySmall, color = colors.foreground)
                        }
                    }
                }
            }

            OpenMonetisPrimaryButton(
                text = if (isNew) "Adicionar regra" else "Aplicar alterações",
                onClick = {
                    val trimmed = name.trim()
                    when {
                        trimmed.isEmpty() -> error = "Informe um nome para a regra."
                        adjustment != "none" && !weekends && !holidays ->
                            error = "Selecione ao menos um gatilho (final de semana ou feriado)."
                        scope == "selected" && cardIds.isEmpty() && transactionIds.isEmpty() && seriesIds.isEmpty() ->
                            error = "Selecione ao menos um item."
                        else -> onSave(
                            DueDateRuleItem(
                                id = initial.id,
                                name = trimmed,
                                target = target,
                                scope = scope,
                                cardIds = if (target == "invoice" && scope == "selected") cardIds.toList() else emptyList(),
                                transactionIds = if (target == "payable" && scope == "selected") transactionIds.toList() else emptyList(),
                                seriesIds = if (target == "payable" && scope == "selected") seriesIds.toList() else emptyList(),
                                adjustment = adjustment,
                                weekends = weekends,
                                holidays = holidays,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
