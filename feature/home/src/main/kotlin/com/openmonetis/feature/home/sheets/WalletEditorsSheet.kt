package com.openmonetis.feature.home.sheets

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisCurrencyField
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.formatDoubleToBrlMask
import com.openmonetis.core.designsystem.components.parseBrlCurrencyMask
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AccountItem
import com.openmonetis.core.model.CardItem
import com.openmonetis.core.model.OpenMonetisLogoCatalog
import com.openmonetis.core.model.OpenMonetisLogoOption
import com.openmonetis.core.model.UpsertAccountPayload
import com.openmonetis.core.model.UpsertCardPayload
import java.text.Normalizer
import java.util.Locale

private val ACCOUNT_TYPE_OPTIONS = listOf(
    "checking" to "Conta corrente",
    "savings" to "Poupança",
    "investment" to "Investimentos",
    "cash" to "Dinheiro",
    "benefits" to "Benefício",
    "other" to "Outro",
)

private val CARD_BRAND_OPTIONS = listOf(
    "visa" to "Visa",
    "mastercard" to "Mastercard",
    "elo" to "Elo",
    "amex" to "Amex",
    "hipercard" to "Hipercard",
    "other" to "Outra",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorSheetContent(
    editing: AccountItem?,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSave: (UpsertAccountPayload) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val isEditing = editing != null

    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var type by remember(editing?.id) {
        mutableStateOf(
            when (editing?.type) {
                "benefit" -> "benefits"
                null, "" -> "checking"
                else -> editing.type
            },
        )
    }
    var selectedLogo by remember(editing?.id) { mutableStateOf(editing?.logo) }
    var excludeFromBalance by remember(editing?.id) { mutableStateOf(editing?.excludeFromBalance ?: false) }
    var allowNegativeBalance by remember(editing?.id) { mutableStateOf(editing?.allowNegativeBalance ?: false) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var localError by remember(editing?.id) { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLogoPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header centered
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OpenMonetisBrandLogo(
                logo = selectedLogo,
                fallbackIcon = LucideIcons.Landmark,
                size = 56.dp,
                showBorder = false,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showLogoPicker = true },
            )
            Text(
                text = if (isEditing) "Editar conta" else "Nova conta",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
            )
        }

        val bannerError = localError ?: errorMessage
        if (!bannerError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = bannerError, tone = BannerTone.ERROR)
        }

        LogoPickerField(
            selectedLogo = selectedLogo,
            fallbackIcon = LucideIcons.Landmark,
            onClick = { showLogoPicker = true },
        )

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = "Nome da conta",
            placeholder = "Ex.: Nubank, Itaú, Carteira",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tipo de conta",
                style = MaterialTheme.typography.labelLarge,
                color = colors.foreground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ACCOUNT_TYPE_OPTIONS.forEach { (value, label) ->
                    EditorOptionChip(
                        label = label,
                        selected = type == value,
                        onClick = { type = value },
                    )
                }
            }
        }

        OpenMonetisSurfaceCard(
            containerColor = colors.background,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        ) {
            EditorSwitchRow(
                title = "Excluir do saldo total",
                subtitle = "Não soma no patrimônio geral do painel",
                checked = excludeFromBalance,
                onCheckedChange = { excludeFromBalance = it },
            )
            HorizontalDivider(color = colors.border)
            EditorSwitchRow(
                title = "Permitir saldo negativo",
                subtitle = "Útil para cheque especial ou contas de acerto",
                checked = allowNegativeBalance,
                onCheckedChange = { allowNegativeBalance = it },
            )
        }

        OpenMonetisTextField(
            value = note,
            onValueChange = { note = it },
            label = "Observação (opcional)",
            placeholder = "Anotações sobre esta conta",
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        OpenMonetisPrimaryButton(
            text = if (isEditing) "Salvar alterações" else "Criar conta",
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    localError = "Informe o nome da conta."
                    return@OpenMonetisPrimaryButton
                }
                localError = null
                onSave(
                    UpsertAccountPayload(
                        name = trimmed,
                        type = type,
                        logo = selectedLogo,
                        note = note.trim().takeIf { it.isNotEmpty() },
                        excludeFromBalance = excludeFromBalance,
                        allowNegativeBalance = allowNegativeBalance,
                    ),
                )
            },
            loading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )

        if (isEditing && onDelete != null) {
            TextButton(
                onClick = { showDeleteConfirm = true },
                enabled = !isSubmitting,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = colors.destructive,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Excluir conta",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.destructive,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showLogoPicker) {
        LogoPickerModalSheet(
            selectedLogo = selectedLogo,
            fallbackIcon = LucideIcons.Landmark,
            onSelect = { logo ->
                selectedLogo = logo
                showLogoPicker = false
            },
            onDismiss = { showLogoPicker = false },
        )
    }

    if (showDeleteConfirm && editing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Excluir conta?") },
            text = {
                Text("Deseja remover \"${editing.name}\"? Contas com lançamentos vinculados podem exigir arquivamento na web.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editing.id)
                    },
                ) {
                    Text("Excluir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardEditorSheetContent(
    editing: CardItem?,
    accounts: List<AccountItem>,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSave: (UpsertCardPayload) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    val isEditing = editing != null

    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var accountId by remember(editing?.id, accounts) {
        mutableStateOf(editing?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    var brand by remember(editing?.id) { mutableStateOf(editing?.brand?.lowercase().orEmpty().ifBlank { "mastercard" }) }
    var selectedLogo by remember(editing?.id) { mutableStateOf(editing?.logo) }
    var limitMasked by remember(editing?.id) {
        mutableStateOf(editing?.limit?.let { formatDoubleToBrlMask(it) }.orEmpty())
    }
    var closingDayText by remember(editing?.id) {
        mutableStateOf((editing?.closingDay ?: 5).toString())
    }
    var dueDayText by remember(editing?.id) {
        mutableStateOf((editing?.dueDay ?: 12).toString())
    }
    var isActive by remember(editing?.id) {
        mutableStateOf(editing?.status != "inactive")
    }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var localError by remember(editing?.id) { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLogoPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OpenMonetisBrandLogo(
                logo = selectedLogo,
                fallbackIcon = LucideIcons.CreditCard,
                size = 56.dp,
                showBorder = false,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showLogoPicker = true },
            )
            Text(
                text = if (isEditing) "Editar cartão" else "Novo cartão",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.foreground,
            )
        }

        val bannerError = localError ?: errorMessage
        if (!bannerError.isNullOrBlank()) {
            OpenMonetisStatusBanner(message = bannerError, tone = BannerTone.ERROR)
        }

        if (accounts.isEmpty()) {
            OpenMonetisStatusBanner(
                message = "Crie uma conta primeiro para vincular o pagamento das faturas deste cartão.",
                tone = BannerTone.WARNING,
            )
        }

        LogoPickerField(
            selectedLogo = selectedLogo,
            fallbackIcon = LucideIcons.CreditCard,
            onClick = { showLogoPicker = true },
        )

        OpenMonetisTextField(
            value = name,
            onValueChange = {
                name = it
                localError = null
            },
            label = "Nome do cartão",
            placeholder = "Ex.: Nubank Ultravioleta, Itaú Black",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        if (accounts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Conta vinculada",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.foreground,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(accounts, key = { it.id }) { acc ->
                        val isSelected = acc.id == accountId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(if (isSelected) colors.primary.copy(alpha = 0.14f) else colors.background)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) colors.primary else colors.border,
                                    shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                )
                                .clickable {
                                    accountId = acc.id
                                    localError = null
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OpenMonetisBrandLogo(
                                logo = acc.logo,
                                fallbackIcon = LucideIcons.Landmark,
                                size = 20.dp,
                                showBorder = false,
                            )
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) colors.brandStrong else colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Bandeira",
                style = MaterialTheme.typography.labelLarge,
                color = colors.foreground,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CARD_BRAND_OPTIONS.forEach { (value, label) ->
                    EditorOptionChip(
                        label = label,
                        selected = brand == value,
                        onClick = { brand = value },
                    )
                }
            }
        }

        OpenMonetisCurrencyField(
            value = limitMasked,
            onValueChange = {
                limitMasked = it
                localError = null
            },
            label = "Limite total",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OpenMonetisTextField(
                value = closingDayText,
                onValueChange = { raw ->
                    closingDayText = raw.filter { it.isDigit() }.take(2)
                    localError = null
                },
                label = "Dia fechamento",
                placeholder = "1 a 31",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OpenMonetisTextField(
                value = dueDayText,
                onValueChange = { raw ->
                    dueDayText = raw.filter { it.isDigit() }.take(2)
                    localError = null
                },
                label = "Dia vencimento",
                placeholder = "1 a 31",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        if (isEditing) {
            OpenMonetisSurfaceCard(
                containerColor = colors.background,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                EditorSwitchRow(
                    title = "Cartão ativo",
                    subtitle = "Desative para pausar novos lançamentos neste cartão",
                    checked = isActive,
                    onCheckedChange = { isActive = it },
                )
            }
        }

        OpenMonetisTextField(
            value = note,
            onValueChange = { note = it },
            label = "Observação (opcional)",
            placeholder = "Anotações sobre este cartão",
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )

        OpenMonetisPrimaryButton(
            text = if (isEditing) "Salvar alterações" else "Criar cartão",
            enabled = accounts.isNotEmpty(),
            onClick = {
                val trimmed = name.trim()
                val parsedLimit = parseBrlCurrencyMask(limitMasked)
                val closingDay = closingDayText.toIntOrNull()
                val dueDay = dueDayText.toIntOrNull()

                when {
                    trimmed.isEmpty() -> localError = "Informe o nome do cartão."
                    accountId.isBlank() -> localError = "Selecione a conta vinculada."
                    parsedLimit == null || parsedLimit <= 0.0 -> localError = "Informe um limite maior que zero."
                    closingDay == null || closingDay !in 1..31 -> localError = "Dia de fechamento inválido (1 a 31)."
                    dueDay == null || dueDay !in 1..31 -> localError = "Dia de vencimento inválido (1 a 31)."
                    else -> {
                        localError = null
                        onSave(
                            UpsertCardPayload(
                                accountId = accountId,
                                name = trimmed,
                                brand = brand,
                                status = if (isActive) "active" else "inactive",
                                closingRuleType = "fixedDay",
                                closingDay = closingDay,
                                dueDay = dueDay,
                                limit = parsedLimit,
                                logo = selectedLogo,
                                note = note.trim().takeIf { it.isNotEmpty() },
                            ),
                        )
                    }
                }
            },
            loading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )

        if (isEditing && onDelete != null) {
            TextButton(
                onClick = { showDeleteConfirm = true },
                enabled = !isSubmitting,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = colors.destructive,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Excluir cartão",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.destructive,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showLogoPicker) {
        LogoPickerModalSheet(
            selectedLogo = selectedLogo,
            fallbackIcon = LucideIcons.CreditCard,
            onSelect = { logo ->
                selectedLogo = logo
                showLogoPicker = false
            },
            onDismiss = { showLogoPicker = false },
        )
    }

    if (showDeleteConfirm && editing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Excluir cartão?") },
            text = {
                Text("Deseja remover o cartão \"${editing.name}\"?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editing.id)
                    },
                ) {
                    Text("Excluir", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

private data class IndexedLogoOption(
    val option: OpenMonetisLogoOption,
    val searchKey: String,
)

private val DIACRITICS_REGEX = Regex("\\p{Mn}+")
private val PT_BR_LOCALE = Locale.forLanguageTag("pt-BR")

private fun normalizeLogoSearch(text: String): String {
    if (text.isBlank()) return ""
    val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "").lowercase(PT_BR_LOCALE).trim()
}

private val INDEXED_LOGO_CATALOG: List<IndexedLogoOption> by lazy {
    OpenMonetisLogoCatalog.entries.map { option ->
        IndexedLogoOption(
            option = option,
            searchKey = normalizeLogoSearch(option.label),
        )
    }
}

@Composable
private fun LogoPickerField(
    selectedLogo: String?,
    fallbackIcon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val selectedLabel = remember(selectedLogo) { OpenMonetisLogoCatalog.labelFor(selectedLogo) }
    val shape = RoundedCornerShape(OpenMonetisRadii.Control)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.background)
            .border(width = 1.dp, color = colors.border, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!selectedLogo.isNullOrBlank()) {
            OpenMonetisBrandLogo(
                logo = selectedLogo,
                fallbackIcon = fallbackIcon,
                size = 40.dp,
                showBorder = false,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Logo / Instituição",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
                maxLines = 1,
            )
            Text(
                text = selectedLabel ?: "Selecionar instituição",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selectedLabel != null) FontWeight.Medium else FontWeight.Normal,
                ),
                color = if (selectedLabel != null) colors.foreground else colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = LucideIcons.ChevronsUpDown,
            contentDescription = "Escolher instituição",
            tint = colors.mutedForeground,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogoPickerModalSheet(
    selectedLogo: String?,
    fallbackIcon: ImageVector,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchText by remember { mutableStateOf("") }
    val normalizedQuery = remember(searchText) { normalizeLogoSearch(searchText) }

    val filteredOptions = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            emptyList()
        } else {
            INDEXED_LOGO_CATALOG.mapNotNull { entry ->
                entry.option.takeIf { entry.searchKey.contains(normalizedQuery) }
            }
        }
    }

    val gridState = rememberLazyGridState()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val gridHeight = remember(screenHeightDp) { (screenHeightDp * 0.56f).dp.coerceIn(300.dp, 480.dp) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.foreground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Selecionar instituição",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = "Fechar",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            OpenMonetisTextField(
                value = searchText,
                onValueChange = { searchText = it },
                label = "",
                placeholder = "Buscar instituição",
                leadingIcon = {
                    Icon(
                        imageVector = LucideIcons.Search,
                        contentDescription = null,
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = if (searchText.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchText = "" },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = LucideIcons.X,
                                contentDescription = "Limpar busca",
                                tint = colors.mutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (normalizedQuery.isNotEmpty() && filteredOptions.isNotEmpty()) {
                            onSelect(filteredOptions.first().path)
                        }
                    },
                ),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight),
            ) {
                if (normalizedQuery.isNotEmpty() && filteredOptions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Nenhuma instituição encontrada para \"${searchText.trim()}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                            textAlign = TextAlign.Center,
                        )
                        OpenMonetisSecondaryButton(
                            text = "Limpar busca",
                            onClick = { searchText = "" },
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        state = gridState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (normalizedQuery.isNotEmpty()) {
                            item(
                                key = "header_search",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = "section_header",
                            ) {
                                LogoSectionHeading(
                                    text = if (filteredOptions.size == 1) {
                                        "1 resultado"
                                    } else {
                                        "${filteredOptions.size} resultados"
                                    },
                                )
                            }
                            items(
                                items = filteredOptions,
                                key = { it.path },
                                contentType = { "logo_tile" },
                            ) { option ->
                                LogoGridTile(
                                    label = option.label,
                                    logoPath = option.path,
                                    fallbackIcon = fallbackIcon,
                                    selected = selectedLogo == option.path,
                                    onClick = { onSelect(option.path) },
                                )
                            }
                        } else {
                            item(
                                key = "header_featured",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = "section_header",
                            ) {
                                LogoSectionHeading(text = "Mais usadas")
                            }
                            item(
                                key = "logo_none",
                                contentType = "empty_logo_tile",
                            ) {
                                EmptyLogoGridTile(
                                    fallbackIcon = fallbackIcon,
                                    selected = selectedLogo.isNullOrBlank(),
                                    onClick = { onSelect(null) },
                                )
                            }
                            items(
                                items = OpenMonetisLogoCatalog.featuredEntries,
                                key = { it.path },
                                contentType = { "logo_tile" },
                            ) { option ->
                                LogoGridTile(
                                    label = option.label,
                                    logoPath = option.path,
                                    fallbackIcon = fallbackIcon,
                                    selected = selectedLogo == option.path,
                                    onClick = { onSelect(option.path) },
                                )
                            }
                            item(
                                key = "header_all",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = "section_header",
                            ) {
                                LogoSectionHeading(
                                    text = "Todas as instituições",
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(
                                items = OpenMonetisLogoCatalog.remainingEntries,
                                key = { it.path },
                                contentType = { "logo_tile" },
                            ) { option ->
                                LogoGridTile(
                                    label = option.label,
                                    logoPath = option.path,
                                    fallbackIcon = fallbackIcon,
                                    selected = selectedLogo == option.path,
                                    onClick = { onSelect(option.path) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogoSectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = modifier.padding(bottom = 2.dp),
    )
}

@Composable
private fun LogoGridTile(
    label: String,
    logoPath: String,
    fallbackIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val tileShape = RoundedCornerShape(OpenMonetisRadii.Control)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp)
            .clip(tileShape)
            .background(if (selected) colors.primary.copy(alpha = 0.12f) else colors.background)
            .then(
                if (selected) {
                    Modifier.border(width = 1.5.dp, color = colors.brandStrong, shape = tileShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        if (selected) {
            SelectedLogoCheckBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OpenMonetisBrandLogo(
                logo = logoPath,
                fallbackIcon = fallbackIcon,
                size = 44.dp,
                showBorder = false,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) colors.brandStrong else colors.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EmptyLogoGridTile(
    fallbackIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val tileShape = RoundedCornerShape(OpenMonetisRadii.Control)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp)
            .clip(tileShape)
            .background(if (selected) colors.primary.copy(alpha = 0.12f) else colors.background)
            .then(
                if (selected) {
                    Modifier.border(width = 1.5.dp, color = colors.brandStrong, shape = tileShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        if (selected) {
            SelectedLogoCheckBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = "Sem logo",
                    tint = if (selected) colors.brandStrong else colors.mutedForeground,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "Sem logo",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) colors.brandStrong else colors.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SelectedLogoCheckBadge(modifier: Modifier = Modifier) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = LucideIcons.Check,
            contentDescription = null,
            tint = colors.primaryForeground,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
private fun EditorOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(if (selected) colors.primary else colors.background)
            .border(
                width = 1.dp,
                color = if (selected) colors.primary else colors.border,
                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.primaryForeground else colors.foreground,
        )
    }
}

@Composable
private fun EditorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.primaryForeground,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.mutedForeground,
                uncheckedTrackColor = colors.secondary,
                uncheckedBorderColor = colors.border,
            ),
        )
    }
}
