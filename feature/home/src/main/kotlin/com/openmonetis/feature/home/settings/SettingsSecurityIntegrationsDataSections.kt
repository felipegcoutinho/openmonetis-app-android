package com.openmonetis.feature.home.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.openmonetis.core.data.security.BiometricCapability
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AiProviderItem
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.PasskeySummary

private fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun formatIsoTimestampShort(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val datePart = raw.substringBefore('T')
    val parts = datePart.split('-')
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else datePart
}

// ==================== SECURITY SECTION ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSecuritySection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onRetry: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetBiometricTimeout: (AppLockTimeout) -> Unit,
    onTestLockNow: () -> Unit,
    onChangePassword: (current: String, next: String, onSuccess: () -> Unit) -> Unit,
    onRenamePasskey: (id: String, name: String, onSuccess: () -> Unit) -> Unit,
    onDeletePasskey: (id: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }

    var biometricError by remember { mutableStateOf<String?>(null) }
    var showPasswordSheet by remember { mutableStateOf(false) }
    var renamingPasskey by remember { mutableStateOf<PasskeySummary?>(null) }
    var deletingPasskey by remember { mutableStateOf<PasskeySummary?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Native Android Biometric Lock
        item(key = "sec_biometric") {
            SettingsSectionBlock(
                icon = LucideIcons.LockKeyhole,
                title = "Bloqueio neste aparelho",
                description = "Proteja a abertura do OpenMonetis Android com sua biometria ou PIN.",
            ) {
                SettingsSwitchRow(
                    title = "Bloqueio por biometria",
                    subtitle = when (biometricCapability) {
                        BiometricCapability.AVAILABLE ->
                            if (uiState.sessionSnapshot.lockSettings.enabled) "Exigir ao abrir o aplicativo" else "Desativado"
                        BiometricCapability.NOT_ENROLLED -> "Cadastre uma biometria nas configurações do Android"
                        BiometricCapability.UNAVAILABLE -> "Indisponível neste aparelho"
                    },
                    checked = uiState.sessionSnapshot.lockSettings.enabled,
                    enabled = biometricCapability == BiometricCapability.AVAILABLE,
                    onCheckedChange = { shouldEnable ->
                        biometricError = null
                        if (!shouldEnable) {
                            onSetBiometricEnabled(false)
                            return@SettingsSwitchRow
                        }
                        val activity = context as? FragmentActivity
                        if (activity == null) {
                            onSetBiometricEnabled(true)
                            return@SettingsSwitchRow
                        }
                        BiometricLockHelper.authenticate(
                            activity = activity,
                            title = "Ativar biometria",
                            subtitle = "Confirme sua biometria ou PIN",
                            onSuccess = { onSetBiometricEnabled(true) },
                            onError = { message -> biometricError = message },
                        )
                    },
                )

                if (!biometricError.isNullOrBlank()) {
                    OpenMonetisStatusBanner(message = biometricError.orEmpty(), tone = BannerTone.ERROR)
                }

                AnimatedVisibility(visible = uiState.sessionSnapshot.lockSettings.enabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = colors.border)
                        SettingsSegmentedControl(
                            options = listOf(
                                AppLockTimeout.IMMEDIATE to "Imediato",
                                AppLockTimeout.ONE_MINUTE to "1 min",
                                AppLockTimeout.FIVE_MINUTES to "5 min",
                            ),
                            selected = uiState.sessionSnapshot.lockSettings.timeout,
                            onSelected = onSetBiometricTimeout,
                        )
                        OpenMonetisSecondaryButton(
                            text = "Testar bloqueio",
                            onClick = onTestLockNow,
                            leadingIcon = LucideIcons.LockKeyhole,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // 2. Senha de acesso (Web parity)
        item(key = "sec_password") {
            SettingsSectionBlock(
                icon = LucideIcons.KeyRound,
                title = "Senha de acesso",
                description = "Gerencie a senha usada para entrar com seu e-mail.",
            ) {
                when {
                    uiState.isLoadingSecurity && uiState.securityInfo == null -> {
                        Text(
                            text = "Verificando opções de senha...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    uiState.securityError != null && uiState.securityInfo == null -> {
                        OpenMonetisStatusBanner(message = uiState.securityError, tone = BannerTone.ERROR)
                        OpenMonetisSecondaryButton(
                            text = "Tentar novamente",
                            onClick = onRetry,
                            leadingIcon = LucideIcons.RefreshCw,
                        )
                    }
                    uiState.securityInfo?.passwordChangeAvailable == false -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                .background(colors.background)
                                .padding(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Esta conta não possui senha",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.foreground,
                                )
                                Text(
                                    text = "Seu acesso foi criado com o Google. Para alterar a senha da conta Google, use as configurações do próprio Google.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "Senha cadastrada. Ao alterá-la, as outras sessões da sua conta serão encerradas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                        OpenMonetisSecondaryButton(
                            text = "Alterar senha",
                            onClick = { showPasswordSheet = true },
                            leadingIcon = LucideIcons.KeyRound,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // 3. Chaves de acesso (Passkeys)
        item(key = "sec_passkeys") {
            SettingsSectionBlock(
                icon = LucideIcons.Fingerprint,
                title = "Chaves de acesso",
                description = "Uma alternativa à senha. Seus dados biométricos não são enviados ao OpenMonetis.",
            ) {
                if (uiState.passkeys.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "Nenhuma chave de acesso cadastrada. Para adicionar novas chaves WebAuthn, use Ajustes > Segurança na web.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.passkeys.forEach { passkey ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(colors.background)
                                    .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = passkey.name?.takeIf { it.isNotBlank() } ?: "Chave de acesso",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildList {
                                        if (passkey.backedUp) add("Sincronizada")
                                        formatIsoTimestampShort(passkey.createdAt).takeIf { it.isNotBlank() }?.let {
                                            add("Criada em $it")
                                        }
                                    }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { renamingPasskey = passkey },
                                    enabled = !uiState.isMutatingPasskey,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Pencil,
                                        contentDescription = "Renomear",
                                        tint = colors.mutedForeground,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { deletingPasskey = passkey },
                                    enabled = !uiState.isMutatingPasskey,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = "Remover",
                                        tint = colors.destructive,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasswordSheet) {
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isChangingPassword) showPasswordSheet = false },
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
                    text = "Alterar senha",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                )
                Text(
                    text = "Ao salvar, as outras sessões da sua conta serão encerradas. Este acesso continuará ativo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                if (!localError.isNullOrBlank()) {
                    OpenMonetisStatusBanner(message = localError.orEmpty(), tone = BannerTone.ERROR)
                }
                OpenMonetisTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; localError = null },
                    label = "Senha atual",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                OpenMonetisTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = "Nova senha",
                    supportingText = "Use entre 8 e 128 caracteres.",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                OpenMonetisTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = "Confirmar nova senha",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                OpenMonetisPrimaryButton(
                    text = "Alterar senha",
                    loading = uiState.isChangingPassword,
                    onClick = {
                        when {
                            currentPassword.isEmpty() -> localError = "Informe sua senha atual."
                            newPassword.length !in 8..128 -> localError = "Use uma senha entre 8 e 128 caracteres."
                            newPassword == currentPassword -> localError = "A nova senha deve ser diferente da atual."
                            newPassword != confirmPassword -> localError = "As senhas não coincidem."
                            else -> onChangePassword(currentPassword, newPassword) { showPasswordSheet = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    val passkeyToRename = renamingPasskey
    if (passkeyToRename != null) {
        var newName by remember(passkeyToRename.id) { mutableStateOf(passkeyToRename.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutatingPasskey) renamingPasskey = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Renomear chave") },
            text = {
                OpenMonetisTextField(
                    value = newName,
                    onValueChange = { newName = it.take(80) },
                    label = "Nome da chave",
                    placeholder = "Ex.: MacBook ou Celular",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.trim().isNotEmpty() && !uiState.isMutatingPasskey,
                    onClick = {
                        onRenamePasskey(passkeyToRename.id, newName) { renamingPasskey = null }
                    },
                ) {
                    Text("Salvar", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isMutatingPasskey,
                    onClick = { renamingPasskey = null },
                ) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    val passkeyToDelete = deletingPasskey
    if (passkeyToDelete != null) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutatingPasskey) deletingPasskey = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Remover chave de acesso?") },
            text = {
                Text("Você não poderá mais usar \"${passkeyToDelete.name ?: "Chave de acesso"}\" para entrar.")
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isMutatingPasskey,
                    onClick = {
                        onDeletePasskey(passkeyToDelete.id)
                        deletingPasskey = null
                    },
                ) {
                    Text("Remover", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isMutatingPasskey,
                    onClick = { deletingPasskey = null },
                ) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

// ==================== INTEGRATIONS SECTION ====================

@Composable
internal fun SettingsIntegrationsSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onRetry: () -> Unit,
    onOpenCompanion: () -> Unit,
    onCreatePairingCode: (String) -> Unit,
    onDismissPairingCode: () -> Unit,
    onRevokePairedSession: (String) -> Unit,
    onCreateDeviceToken: (String) -> Unit,
    onRotateDeviceToken: (String) -> Unit,
    onRevokeDeviceToken: (String) -> Unit,
    onDismissCreatedToken: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current

    var showCreatePairingDialog by remember { mutableStateOf(false) }
    var showCreateTokenDialog by remember { mutableStateOf(false) }
    var revokeSessionId by remember { mutableStateOf<String?>(null) }
    var revokeTokenId by remember { mutableStateOf<String?>(null) }
    var rotateTokenId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Companion neste aparelho (native Android)
        item(key = "int_native_companion") {
            SettingsSectionBlock(
                icon = LucideIcons.Bell,
                title = "Companion neste aparelho",
                description = "Configure a captura automática de notificações bancárias e escolha os aplicativos monitorados.",
            ) {
                OpenMonetisPrimaryButton(
                    text = "Configurar Companion",
                    onClick = onOpenCompanion,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (uiState.isLoadingIntegrations && uiState.pairedSessions.isEmpty() && uiState.deviceTokens.isEmpty()) {
            item(key = "int_loading") {
                SettingsLoadingCard("Carregando integrações...")
            }
        } else if (uiState.integrationsError != null) {
            item(key = "int_error") {
                SettingsErrorRetryCard(
                    message = uiState.integrationsError,
                    onRetry = onRetry,
                )
            }
        }

        // 2. Aplicativo Android (Sessões pareadas)
        item(key = "int_mobile_pairing") {
            SettingsSectionBlock(
                icon = LucideIcons.QrCode,
                title = "Aplicativo Android",
                description = "Sessões conectadas por pareamento e códigos para conectar outros aparelhos.",
            ) {
                if (uiState.pairedSessions.isEmpty()) {
                    Text(
                        text = "Nenhuma sessão pareada ativa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.pairedSessions.forEach { session ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(colors.background)
                                    .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = session.deviceName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Criada em ${formatIsoTimestampShort(session.createdAt)} · Expira em ${formatIsoTimestampShort(session.expiresAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.mutedForeground,
                                    )
                                }
                                IconButton(
                                    onClick = { revokeSessionId = session.id },
                                    enabled = !uiState.isMutatingIntegration,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = "Encerrar sessão",
                                        tint = colors.destructive,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                OpenMonetisSecondaryButton(
                    text = "Gerar código de pareamento",
                    enabled = !uiState.isMutatingIntegration,
                    leadingIcon = LucideIcons.QrCode,
                    onClick = { showCreatePairingDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 3. Aparelhos Companion autorizados (Device Tokens)
        item(key = "int_device_tokens") {
            SettingsSectionBlock(
                icon = LucideIcons.Smartphone,
                title = "Aparelhos Companion autorizados",
                description = "Tokens usados por aparelhos Android para enviar notificações bancárias para a Caixa de entrada.",
            ) {
                if (uiState.deviceTokens.isEmpty()) {
                    Text(
                        text = "Nenhum aparelho autorizado no servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.deviceTokens.forEach { token ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(colors.background)
                                    .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = token.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            append("${token.tokenPrefix}…")
                                            if (token.recentCaptureCount > 0) {
                                                append(" · ${token.recentCaptureCount} capturas")
                                            }
                                            append(" · Expira ${formatIsoTimestampShort(token.expiresAt)}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (token.expiresSoon) colors.warning else colors.mutedForeground,
                                    )
                                }
                                IconButton(
                                    onClick = { rotateTokenId = token.id },
                                    enabled = !uiState.isMutatingIntegration,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.RefreshCw,
                                        contentDescription = "Renovar token",
                                        tint = colors.mutedForeground,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { revokeTokenId = token.id },
                                    enabled = !uiState.isMutatingIntegration,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = "Revogar acesso",
                                        tint = colors.destructive,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                OpenMonetisSecondaryButton(
                    text = "Conectar novo aparelho",
                    enabled = !uiState.isMutatingIntegration,
                    leadingIcon = LucideIcons.Plus,
                    onClick = { showCreateTokenDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Dialogs & Sheets for Integrations
    if (showCreatePairingDialog) {
        var deviceName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutatingIntegration) showCreatePairingDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Parear celular") },
            text = {
                OpenMonetisTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it.take(80) },
                    label = "Nome do aparelho",
                    placeholder = "Ex.: Galaxy S24",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = deviceName.trim().isNotEmpty() && !uiState.isMutatingIntegration,
                    onClick = {
                        showCreatePairingDialog = false
                        onCreatePairingCode(deviceName.trim())
                    },
                ) {
                    Text("Gerar código", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePairingDialog = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    val createdPairing = uiState.createdPairingCode
    if (createdPairing != null) {
        AlertDialog(
            onDismissRequest = onDismissPairingCode,
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Código de pareamento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Use este código em \"${createdPairing.deviceName}\". Ele expira em breve.")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(colors.background)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = createdPairing.code,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.foreground,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        copyToClipboard(context, "Código de pareamento", createdPairing.code)
                        onDismissPairingCode()
                    },
                ) {
                    Text("Copiar e fechar", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPairingCode) {
                    Text("Fechar", color = colors.mutedForeground)
                }
            },
        )
    }

    if (showCreateTokenDialog) {
        var tokenName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutatingIntegration) showCreateTokenDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Conectar aparelho Companion") },
            text = {
                OpenMonetisTextField(
                    value = tokenName,
                    onValueChange = { tokenName = it.take(80) },
                    label = "Nome do aparelho",
                    placeholder = "Ex.: Pixel pessoal",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = tokenName.trim().isNotEmpty() && !uiState.isMutatingIntegration,
                    onClick = {
                        showCreateTokenDialog = false
                        onCreateDeviceToken(tokenName.trim())
                    },
                ) {
                    Text("Criar token", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTokenDialog = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    val createdToken = uiState.createdDeviceToken
    if (createdToken != null) {
        AlertDialog(
            onDismissRequest = onDismissCreatedToken,
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Token do aparelho") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Copie agora. O token não será exibido novamente após fechar esta janela.")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(colors.background)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = createdToken.rawToken,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.foreground,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        copyToClipboard(context, "Token Companion", createdToken.rawToken)
                        onDismissCreatedToken()
                    },
                ) {
                    Text("Copiar e fechar", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCreatedToken) {
                    Text("Fechar", color = colors.mutedForeground)
                }
            },
        )
    }

    revokeSessionId?.let { id ->
        AlertDialog(
            onDismissRequest = { revokeSessionId = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Encerrar sessão pareada?") },
            text = { Text("O aparelho conectado precisará fazer um novo pareamento para acessar sua conta.") },
            confirmButton = {
                TextButton(onClick = { onRevokePairedSession(id); revokeSessionId = null }) {
                    Text("Encerrar", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { revokeSessionId = null }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    rotateTokenId?.let { id ->
        AlertDialog(
            onDismissRequest = { rotateTokenId = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Renovar token do aparelho?") },
            text = { Text("O token atual deixará de funcionar imediatamente e um novo será gerado.") },
            confirmButton = {
                TextButton(onClick = { onRotateDeviceToken(id); rotateTokenId = null }) {
                    Text("Renovar", color = colors.brandStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { rotateTokenId = null }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }

    revokeTokenId?.let { id ->
        AlertDialog(
            onDismissRequest = { revokeTokenId = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Revogar acesso do aparelho?") },
            text = { Text("Este aparelho não poderá mais enviar notificações bancárias para sua Caixa de entrada.") },
            confirmButton = {
                TextButton(onClick = { onRevokeDeviceToken(id); revokeTokenId = null }) {
                    Text("Revogar", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { revokeTokenId = null }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

// ==================== LOCAL REMINDERS SECTION (ANDROID) ====================

@Composable
internal fun SettingsRemindersSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onSetEnabled: (Boolean) -> Unit,
    onSetDaysBefore: (Int) -> Unit,
    onTestNow: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val settings = uiState.reminderSettings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "rem_card") {
            SettingsSectionBlock(
                icon = LucideIcons.Bell,
                title = "Vencimentos e faturas",
                description = "Receba notificações locais neste aparelho antes de contas a pagar e faturas vencerem.",
            ) {
                SettingsSwitchRow(
                    title = "Ativar lembretes locais",
                    subtitle = if (settings.enabled) {
                        when (settings.daysBefore) {
                            0 -> "Avisar no dia do vencimento"
                            1 -> "Avisar 1 dia antes"
                            else -> "Avisar ${settings.daysBefore} dias antes"
                        }
                    } else {
                        "Notificações desativadas"
                    },
                    checked = settings.enabled,
                    onCheckedChange = onSetEnabled,
                )

                AnimatedVisibility(visible = settings.enabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = colors.border)
                        SettingsSegmentedControl(
                            options = listOf(0 to "No dia", 1 to "1 dia", 3 to "3 dias"),
                            selected = when {
                                settings.daysBefore <= 0 -> 0
                                settings.daysBefore <= 1 -> 1
                                else -> 3
                            },
                            onSelected = onSetDaysBefore,
                        )
                        OpenMonetisSecondaryButton(
                            text = "Verificar vencimentos agora",
                            onClick = onTestNow,
                            leadingIcon = LucideIcons.Bell,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

// ==================== ACCOUNT DATA SECTION ====================

private enum class DangerousAccountAction(
    val confirmationWord: String,
    val title: String,
    val dialogTitle: String,
    val description: String,
    val dialogDescription: String,
    val submitLabel: String,
) {
    RESET(
        confirmationWord = "ZERAR",
        title = "Apagar dados financeiros",
        dialogTitle = "Apagar todos os dados financeiros?",
        description = "Recomece seu controle financeiro mantendo o acesso. A exclusão dos dados é permanente.",
        dialogDescription = "Lançamentos, contas, cartões, anexos, pendências externas e demais dados financeiros serão removidos de forma permanente. Lançamentos já importados por outra pessoa permanecem na conta dela, e conexões ativas serão encerradas.",
        submitLabel = "Apagar dados financeiros",
    ),
    DELETE(
        confirmationWord = "EXCLUIR",
        title = "Excluir minha conta de acesso",
        dialogTitle = "Excluir sua conta de acesso?",
        description = "Encerre seu acesso ao OpenMonetis de forma permanente. Para voltar, será necessário um novo cadastro.",
        dialogDescription = "Seu acesso, credenciais, lançamentos, pendências externas e arquivos serão removidos permanentemente. Lançamentos já importados por outra pessoa permanecem na conta dela.",
        submitLabel = "Excluir meu acesso",
    ),
}

@Composable
internal fun SettingsAccountDataSection(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onResetData: (confirmation: String, onSuccess: () -> Unit) -> Unit,
    onDeleteAccount: (confirmation: String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var activeAction by remember { mutableStateOf<DangerousAccountAction?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "ad_reset") {
            SettingsSectionBlock(
                icon = LucideIcons.RotateCcw,
                title = DangerousAccountAction.RESET.title,
                description = DangerousAccountAction.RESET.description,
                tint = colors.warning,
            ) {
                BulletDetailGroup(
                    title = "O que será apagado",
                    items = listOf(
                        "Lançamentos, recorrências, contas, cartões e orçamentos",
                        "Anexos e pendências externas; conexões ativas são encerradas",
                    ),
                )
                BulletDetailGroup(
                    title = "O que será mantido",
                    items = listOf(
                        "Nome, e-mail, senha e sessão",
                        "Histórico já importado por outras pessoas nas contas delas",
                    ),
                )
                Text(
                    text = "A pessoa principal e as categorias padrão serão recriadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                OpenMonetisSecondaryButton(
                    text = DangerousAccountAction.RESET.submitLabel,
                    enabled = !uiState.isMutatingAccountData,
                    leadingIcon = LucideIcons.RotateCcw,
                    contentColor = colors.warning,
                    borderColor = colors.warning.copy(alpha = 0.45f),
                    onClick = { activeAction = DangerousAccountAction.RESET },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "ad_delete") {
            SettingsSectionBlock(
                icon = LucideIcons.UserX,
                title = DangerousAccountAction.DELETE.title,
                description = DangerousAccountAction.DELETE.description,
                tint = colors.destructive,
            ) {
                BulletDetailGroup(
                    title = "O que será apagado",
                    items = listOf(
                        "Todos os seus dados financeiros, anexos e configurações",
                        "Seu perfil e as credenciais de acesso",
                    ),
                )
                BulletDetailGroup(
                    title = "O que será mantido",
                    items = listOf(
                        "Histórico já importado por outras pessoas, de forma anonimizada nas contas delas",
                    ),
                )
                OpenMonetisSecondaryButton(
                    text = DangerousAccountAction.DELETE.submitLabel,
                    enabled = !uiState.isMutatingAccountData,
                    leadingIcon = LucideIcons.UserX,
                    contentColor = colors.destructive,
                    borderColor = colors.destructive.copy(alpha = 0.45f),
                    onClick = { activeAction = DangerousAccountAction.DELETE },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    val pending = activeAction
    if (pending != null) {
        var confirmation by remember(pending) { mutableStateOf("") }
        val matches = confirmation == pending.confirmationWord
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutatingAccountData) activeAction = null },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            icon = {
                Icon(
                    imageVector = LucideIcons.TriangleAlert,
                    contentDescription = null,
                    tint = colors.destructive,
                    modifier = Modifier.size(24.dp),
                )
            },
            title = { Text(pending.dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pending.dialogDescription)
                    OpenMonetisTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it },
                        label = "Digite ${pending.confirmationWord} para confirmar",
                        placeholder = pending.confirmationWord,
                        supportingText = "A confirmação diferencia maiúsculas de minúsculas.",
                        enabled = !uiState.isMutatingAccountData,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = matches && !uiState.isMutatingAccountData,
                    onClick = {
                        when (pending) {
                            DangerousAccountAction.RESET -> onResetData(confirmation) { activeAction = null }
                            DangerousAccountAction.DELETE -> onDeleteAccount(confirmation)
                        }
                    },
                ) {
                    Text(
                        text = if (uiState.isMutatingAccountData) "Processando..." else pending.submitLabel,
                        color = if (matches) colors.destructive else colors.mutedForeground,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isMutatingAccountData,
                    onClick = { activeAction = null },
                ) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

@Composable
private fun BulletDetailGroup(
    title: String,
    items: List<String>,
) {
    val colors = OpenMonetisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.foreground,
        )
        items.forEach { detail ->
            Text(
                text = "• $detail",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}
