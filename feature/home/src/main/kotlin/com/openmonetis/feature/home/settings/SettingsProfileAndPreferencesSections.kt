package com.openmonetis.feature.home.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.ThemeMode
import com.openmonetis.core.model.UpdateUserPreferencesPayload

private val PAYMENT_METHOD_OPTIONS = listOf(
    "credit_card" to "Cartão de crédito",
    "debit_card" to "Cartão de débito",
    "pix" to "Pix",
    "cash" to "Dinheiro",
    "boleto" to "Boleto",
    "benefits" to "Benefício",
    "bank_transfer" to "Transferência",
)

private val MOBILE_SHORTCUT_OPTIONS = listOf(
    "accounts" to "Contas",
    "cards" to "Cartões",
    "budgets" to "Orçamentos",
    "goals" to "Metas",
    "people" to "Pessoas",
    "categories" to "Categorias",
    "notes" to "Anotações",
    "attachments" to "Anexos",
    "inbox" to "Caixa de entrada",
)

// ==================== PROFILE SECTION ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsProfileSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onRetry: () -> Unit,
    onSaveProfile: (String, String, () -> Unit) -> Unit,
    onOpenSecurity: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var showEditSheet by remember { mutableStateOf(false) }

    val profile = uiState.adminProfile
    val sessionUser = uiState.sessionSnapshot.session?.user
    val displayName = profile?.name ?: sessionUser?.name ?: "Conta conectada"
    val displayEmail = profile?.email ?: sessionUser?.email.orEmpty()
    val displayAvatar = profile?.effectiveAvatarUrl ?: sessionUser?.image

    val accessMethods = remember(uiState.securityInfo, uiState.passkeys) {
        buildList {
            uiState.securityInfo?.let { info ->
                add(if (info.passwordChangeAvailable) "Senha" else "Google")
            }
            if (uiState.passkeys.isNotEmpty()) {
                add(
                    if (uiState.passkeys.size == 1) {
                        "1 chave de acesso"
                    } else {
                        "${uiState.passkeys.size} chaves de acesso"
                    },
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.isLoadingProfile && profile == null) {
            item(key = "profile_loading") {
                SettingsLoadingCard("Carregando perfil...")
            }
        } else if (uiState.profileError != null && profile == null) {
            item(key = "profile_error") {
                SettingsErrorRetryCard(
                    message = uiState.profileError,
                    onRetry = onRetry,
                )
            }
        }

        item(key = "profile_data") {
            SettingsSectionBlock(
                icon = LucideIcons.UserRound,
                title = "Seus dados",
                description = "Você é a pessoa principal da conta e aparece em Pessoas com seus lançamentos e o resumo do mês.",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OpenMonetisPersonAvatar(
                        name = displayName,
                        avatarUrl = displayAvatar,
                        size = 56.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (displayEmail.isNotBlank()) {
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Text(
                    text = "O e-mail exibido é o mesmo usado para entrar. Ao alterá-lo, use o novo endereço no próximo acesso.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )

                OpenMonetisSecondaryButton(
                    text = "Editar perfil",
                    onClick = { showEditSheet = true },
                    enabled = profile != null && !uiState.isSavingProfile,
                    leadingIcon = LucideIcons.Pencil,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "profile_access") {
            SettingsSectionBlock(
                icon = LucideIcons.KeyRound,
                title = "Acesso",
                description = "Resumo de como você entra no OpenMonetis.",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Formas de entrar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.foreground,
                            )
                            Text(
                                text = when {
                                    uiState.isLoadingProfile && accessMethods.isEmpty() -> "Carregando..."
                                    accessMethods.isNotEmpty() -> accessMethods.joinToString(" · ")
                                    else -> "Sessão ativa"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onOpenSecurity)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Gerenciar em Segurança",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.brandStrong,
                        )
                        Icon(
                            imageVector = LucideIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.brandStrong,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }

    if (showEditSheet && profile != null) {
        var name by remember(profile.id, profile.name) { mutableStateOf(profile.name) }
        var email by remember(profile.id, profile.email) { mutableStateOf(profile.email.orEmpty()) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSavingProfile) showEditSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.foreground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Editar perfil",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                )
                OpenMonetisTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nome",
                    placeholder = "Seu nome",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                OpenMonetisTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "E-mail",
                    placeholder = "voce@exemplo.com",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                OpenMonetisPrimaryButton(
                    text = "Salvar perfil",
                    loading = uiState.isSavingProfile,
                    onClick = {
                        onSaveProfile(name, email) { showEditSheet = false }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

// ==================== PREFERENCES SECTION ====================

private enum class PreferencePickerKind {
    PAYMENT_METHOD,
    DEFAULT_ACCOUNT,
    DEFAULT_CARD,
    MOBILE_SHORTCUT,
}

@Composable
internal fun SettingsPreferencesSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onRetry: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAmoledBlack: (Boolean) -> Unit,
    onSavePreferences: (UpdateUserPreferencesPayload) -> Unit,
    onResetPreferences: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val prefs = uiState.userPreferences

    var defaultPaymentMethod by remember { mutableStateOf("credit_card") }
    var defaultAccountId by remember { mutableStateOf<String?>(null) }
    var defaultCardId by remember { mutableStateOf<String?>(null) }
    var mobileShortcut by remember { mutableStateOf("accounts") }

    LaunchedEffect(prefs) {
        if (prefs != null) {
            defaultPaymentMethod = prefs.defaultPaymentMethod
            defaultAccountId = prefs.defaultAccountId
            defaultCardId = prefs.defaultCardId
            mobileShortcut = prefs.mobileShortcut
        }
    }

    val hasFormChanges = prefs != null && (
        defaultPaymentMethod != prefs.defaultPaymentMethod ||
            defaultAccountId != prefs.defaultAccountId ||
            defaultCardId != prefs.defaultCardId ||
            mobileShortcut != prefs.mobileShortcut
        )

    var activePicker by remember { mutableStateOf<PreferencePickerKind?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val selectedAccount = remember(uiState.accounts, defaultAccountId) {
        uiState.accounts.firstOrNull { it.id == defaultAccountId }
    }
    val selectedCard = remember(uiState.cards, defaultCardId) {
        uiState.cards.firstOrNull { it.id == defaultCardId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.isLoadingPreferences && prefs == null) {
            item(key = "prefs_loading") {
                SettingsLoadingCard("Carregando preferências...")
            }
        } else if (uiState.preferencesError != null && prefs == null) {
            item(key = "prefs_error") {
                SettingsErrorRetryCard(
                    message = uiState.preferencesError,
                    onRetry = onRetry,
                )
            }
        }

        // 1. Modo do aplicativo (salva na hora)
        item(key = "prefs_appearance") {
            SettingsSectionBlock(
                icon = LucideIcons.Contrast,
                title = "Aparência",
                description = "Escolha o modo de exibição do aplicativo. A alteração é aplicada na hora.",
            ) {
                SettingsSegmentedControl(
                    options = listOf(
                        ThemeMode.SYSTEM to "Sistema",
                        ThemeMode.LIGHT to "Claro",
                        ThemeMode.DARK to "Escuro",
                    ),
                    selected = uiState.sessionSnapshot.themeMode,
                    enabled = !uiState.isSavingPreferences,
                    onSelected = onSetThemeMode,
                )
                HorizontalDivider(color = colors.border)
                SettingsSwitchRow(
                    title = "Preto AMOLED",
                    subtitle = "No modo escuro, usa fundo preto puro. Economiza bateria em telas OLED. Vale só neste aparelho.",
                    checked = uiState.sessionSnapshot.amoledBlack,
                    onCheckedChange = onSetAmoledBlack,
                )
            }
        }

        // 2. Padrões de lançamento
        item(key = "prefs_transactions") {
            SettingsSectionBlock(
                icon = LucideIcons.ReceiptText,
                title = "Padrões de lançamento",
                description = "Defina o que já vem selecionado ao criar um lançamento.",
            ) {
                SettingsPickerField(
                    label = "Forma de pagamento",
                    valueText = PAYMENT_METHOD_OPTIONS.firstOrNull { it.first == defaultPaymentMethod }?.second
                        ?: defaultPaymentMethod,
                    description = "Você ainda poderá alterar em cada lançamento.",
                    enabled = !uiState.isSavingPreferences,
                    onClick = { activePicker = PreferencePickerKind.PAYMENT_METHOD },
                )
                HorizontalDivider(color = colors.border)
                SettingsPickerField(
                    label = "Conta padrão",
                    valueText = selectedAccount?.name ?: "Automático (primeira conta ativa)",
                    description = "No modo automático, usa a primeira conta ativa da lista.",
                    logoPath = selectedAccount?.logo,
                    fallbackIcon = LucideIcons.Landmark,
                    enabled = !uiState.isSavingPreferences,
                    onClick = { activePicker = PreferencePickerKind.DEFAULT_ACCOUNT },
                )
                HorizontalDivider(color = colors.border)
                SettingsPickerField(
                    label = "Cartão padrão",
                    valueText = selectedCard?.name ?: "Automático (primeiro cartão ativo)",
                    description = "Usado em lançamentos no crédito. No modo automático, usa o primeiro cartão ativo.",
                    logoPath = selectedCard?.logo,
                    fallbackIcon = LucideIcons.CreditCard,
                    enabled = !uiState.isSavingPreferences,
                    onClick = { activePicker = PreferencePickerKind.DEFAULT_CARD },
                )
            }
        }

        // 3. Barra inferior
        item(key = "prefs_dock") {
            SettingsSectionBlock(
                icon = LucideIcons.Smartphone,
                title = "Barra inferior",
                description = "Personalize o atalho central exibido na barra inferior do aplicativo.",
            ) {
                SettingsPickerField(
                    label = "Atalho da barra inferior",
                    valueText = MOBILE_SHORTCUT_OPTIONS.firstOrNull { it.first == mobileShortcut }?.second
                        ?: mobileShortcut,
                    description = "Você também pode trocar segurando o botão central na barra.",
                    enabled = !uiState.isSavingPreferences,
                    onClick = { activePicker = PreferencePickerKind.MOBILE_SHORTCUT },
                )
            }
        }

        // 4. Actions: Save + Restore Defaults
        item(key = "prefs_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OpenMonetisPrimaryButton(
                    text = "Salvar preferências",
                    enabled = hasFormChanges && !uiState.isSavingPreferences,
                    loading = uiState.isSavingPreferences,
                    onClick = {
                        onSavePreferences(
                            UpdateUserPreferencesPayload(
                                defaultPaymentMethod = defaultPaymentMethod,
                                includeDefaultAccountId = true,
                                defaultAccountId = defaultAccountId,
                                includeDefaultCardId = true,
                                defaultCardId = defaultCardId,
                                mobileShortcut = mobileShortcut,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OpenMonetisSecondaryButton(
                    text = "Restaurar padrões",
                    enabled = !uiState.isSavingPreferences,
                    leadingIcon = LucideIcons.RotateCcw,
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Choice modal sheets
    when (activePicker) {
        PreferencePickerKind.PAYMENT_METHOD -> {
            SettingsChoiceModalSheet(
                title = "Forma de pagamento",
                options = PAYMENT_METHOD_OPTIONS.map { SettingsChoiceOption(it.first, it.second) },
                selectedValue = defaultPaymentMethod,
                onSelect = { defaultPaymentMethod = it },
                onDismiss = { activePicker = null },
            )
        }
        PreferencePickerKind.DEFAULT_ACCOUNT -> {
            val accountOptions = buildList {
                add(
                    SettingsChoiceOption<String?>(
                        value = null,
                        label = "Automático (primeira conta ativa)",
                        fallbackIcon = LucideIcons.Landmark,
                    ),
                )
                uiState.accounts.forEach { acc ->
                    add(
                        SettingsChoiceOption(
                            value = acc.id,
                            label = acc.name,
                            logoPath = acc.logo,
                            fallbackIcon = LucideIcons.Landmark,
                        ),
                    )
                }
            }
            SettingsChoiceModalSheet(
                title = "Conta padrão",
                options = accountOptions,
                selectedValue = defaultAccountId,
                onSelect = { defaultAccountId = it },
                onDismiss = { activePicker = null },
            )
        }
        PreferencePickerKind.DEFAULT_CARD -> {
            val cardOptions = buildList {
                add(
                    SettingsChoiceOption<String?>(
                        value = null,
                        label = "Automático (primeiro cartão ativo)",
                        fallbackIcon = LucideIcons.CreditCard,
                    ),
                )
                uiState.cards.forEach { card ->
                    add(
                        SettingsChoiceOption(
                            value = card.id,
                            label = card.name,
                            logoPath = card.logo,
                            fallbackIcon = LucideIcons.CreditCard,
                        ),
                    )
                }
            }
            SettingsChoiceModalSheet(
                title = "Cartão padrão",
                options = cardOptions,
                selectedValue = defaultCardId,
                onSelect = { defaultCardId = it },
                onDismiss = { activePicker = null },
            )
        }
        PreferencePickerKind.MOBILE_SHORTCUT -> {
            SettingsChoiceModalSheet(
                title = "Atalho da barra inferior",
                options = MOBILE_SHORTCUT_OPTIONS.map { SettingsChoiceOption(it.first, it.second) },
                selectedValue = mobileShortcut,
                onSelect = { mobileShortcut = it },
                onDismiss = { activePicker = null },
            )
        }
        null -> Unit
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Restaurar padrões?") },
            text = {
                Text("As preferências de aparência, padrões de lançamento e atalho voltarão aos valores padrão.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetPreferences()
                    },
                ) {
                    Text("Restaurar", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}
