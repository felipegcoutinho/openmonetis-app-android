package com.openmonetis.feature.home.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.components.CloudflareGlyph
import com.openmonetis.core.designsystem.components.CloudflareLogo
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AppChangelogParser
import com.openmonetis.core.model.AppChangelogRelease
import com.openmonetis.core.model.AuthMethod
import com.openmonetis.core.model.SessionValidationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsHubContent(
    uiState: SettingsUiState,
    contentPadding: PaddingValues,
    onOpenSection: (SettingsSection) -> Unit,
    onValidateSession: () -> Unit,
    onSaveCloudflareAccess: (clientId: String, clientSecret: String) -> Unit,
    onClearCloudflareAccess: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val appVersion = remember(context) { readAppVersionInfo(context).displayVersion }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showCloudflareSheet by remember { mutableStateOf(false) }

    val user = uiState.sessionSnapshot.session?.user
    val instance = uiState.sessionSnapshot.instanceConfig
    val (statusLabel, statusColor) = when (uiState.sessionValidationStatus) {
        SessionValidationStatus.VALIDATING -> "Validando..." to colors.info
        SessionValidationStatus.OFFLINE_CACHED -> "Offline" to colors.warning
        SessionValidationStatus.EXPIRED -> "Expirada" to colors.destructive
        else -> "Conectado" to colors.success
    }

    val reminderSummary = if (uiState.reminderSettings.enabled) {
        when (uiState.reminderSettings.daysBefore) {
            0 -> "Ativo · avisar no dia"
            1 -> "Ativo · 1 dia antes"
            else -> "Ativo · ${uiState.reminderSettings.daysBefore} dias antes"
        }
    } else {
        "Desativado neste aparelho"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Account summary card (tapping opens Profile)
        item(key = "hub_account") {
            OpenMonetisSurfaceCard(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.clickable { onOpenSection(SettingsSection.PROFILE) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OpenMonetisPersonAvatar(
                        name = user?.name ?: "OpenMonetis",
                        avatarUrl = user?.image,
                        size = 52.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = user?.name ?: "Conta conectada",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!user?.email.isNullOrBlank()) {
                            Text(
                                text = user?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = statusColor,
                            )
                        }
                    }
                    IconButton(
                        onClick = onValidateSession,
                        enabled = uiState.sessionValidationStatus != SessionValidationStatus.VALIDATING,
                    ) {
                        Icon(
                            imageVector = LucideIcons.RefreshCw,
                            contentDescription = "Validar sessão",
                            tint = colors.mutedForeground,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Main web settings sections (organized hub matching web SettingsIndex)
        item(key = "hub_web_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupTitle("Conta e experiência")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsHubRow(
                        icon = LucideIcons.UserRound,
                        title = SettingsSection.PROFILE.title,
                        subtitle = SettingsSection.PROFILE.description,
                        onClick = { onOpenSection(SettingsSection.PROFILE) },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = LucideIcons.SlidersHorizontal,
                        title = SettingsSection.PREFERENCES.title,
                        subtitle = SettingsSection.PREFERENCES.description,
                        onClick = { onOpenSection(SettingsSection.PREFERENCES) },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = LucideIcons.CalendarClock,
                        title = SettingsSection.DUE_DATE_RULES.title,
                        subtitle = SettingsSection.DUE_DATE_RULES.description,
                        onClick = { onOpenSection(SettingsSection.DUE_DATE_RULES) },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = LucideIcons.ShieldCheck,
                        title = SettingsSection.SECURITY.title,
                        subtitle = SettingsSection.SECURITY.description,
                        onClick = { onOpenSection(SettingsSection.SECURITY) },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = LucideIcons.Plug,
                        title = SettingsSection.INTEGRATIONS.title,
                        subtitle = SettingsSection.INTEGRATIONS.description,
                        onClick = { onOpenSection(SettingsSection.INTEGRATIONS) },
                    )
                }
            }
        }

        // Device & Instance section
        item(key = "hub_device") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupTitle("Neste aparelho")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsHubRow(
                        icon = LucideIcons.Bell,
                        title = SettingsSection.REMINDERS.title,
                        subtitle = reminderSummary,
                        onClick = { onOpenSection(SettingsSection.REMINDERS) },
                    )
                    SettingsCardDivider()
                    SettingsStaticRow(
                        icon = LucideIcons.Server,
                        title = instance?.displayHost ?: "Servidor OpenMonetis",
                        subtitle = buildString {
                            append(instance?.serverVersion?.let { "OpenMonetis v$it" } ?: "Instância self-hosted")
                            val method = when (uiState.sessionSnapshot.session?.authMethod) {
                                AuthMethod.QR_PAIRING -> " · Pareado por QR"
                                AuthMethod.EMAIL_PASSWORD -> " · E-mail e senha"
                                null -> ""
                            }
                            append(method)
                        },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = CloudflareGlyph,
                        title = "Cloudflare Access",
                        subtitle = if (uiState.sessionSnapshot.cloudflareAccessConfigured) {
                            val preview = uiState.sessionSnapshot.cloudflareAccessClientIdPreview
                            if (!preview.isNullOrBlank()) {
                                "Service Token ativo · $preview"
                            } else {
                                "Service Token ativo"
                            }
                        } else {
                            "Não configurado · opcional para Zero Trust"
                        },
                        onClick = { showCloudflareSheet = true },
                    )
                    SettingsCardDivider()
                    SettingsHubRow(
                        icon = LucideIcons.Info,
                        title = "Versão do aplicativo",
                        subtitle = "v$appVersion · Ver novidades e changelog",
                        onClick = { onOpenSection(SettingsSection.CHANGELOG) },
                    )
                }
            }
        }

        // Destructive Account Data group (separated like web SettingsIndex)
        item(key = "hub_account_data") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupTitle("Zona de atenção")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsHubRow(
                        icon = LucideIcons.Database,
                        title = SettingsSection.ACCOUNT_DATA.title,
                        subtitle = SettingsSection.ACCOUNT_DATA.description,
                        destructive = true,
                        onClick = { onOpenSection(SettingsSection.ACCOUNT_DATA) },
                    )
                }
            }
        }

        // Sign out action
        item(key = "hub_signout") {
            OpenMonetisSecondaryButton(
                text = if (uiState.isSigningOut) "Saindo..." else "Sair da conta",
                onClick = { showSignOutDialog = true },
                enabled = !uiState.isSigningOut,
                leadingIcon = LucideIcons.LogOut,
                contentColor = colors.destructive,
                borderColor = colors.destructive.copy(alpha = 0.36f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showCloudflareSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var cfClientId by remember { mutableStateOf("") }
        var cfClientSecret by remember { mutableStateOf("") }
        var secretVisible by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showCloudflareSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CloudflareLogo(width = 44.dp)
                    Text(
                        text = "Cloudflare Access",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                }
                Text(
                    text = "Configure um Service Token do Cloudflare Zero Trust para enviar os headers CF-Access apenas para ${instance?.displayHost ?: "sua instância"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                if (uiState.sessionSnapshot.cloudflareAccessConfigured) {
                    OpenMonetisStatusBanner(
                        message = buildString {
                            append("Service Token ativo neste aparelho")
                            uiState.sessionSnapshot.cloudflareAccessClientIdPreview?.let {
                                append(" ($it)")
                            }
                            append(". Preencha abaixo para rotacionar as credenciais.")
                        },
                        tone = BannerTone.SUCCESS,
                    )
                }
                OpenMonetisTextField(
                    value = cfClientId,
                    onValueChange = { cfClientId = it },
                    label = "Client ID",
                    placeholder = "xxxxxxxxxxxxxxxx.access",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next,
                        autoCorrectEnabled = false,
                    ),
                )
                OpenMonetisTextField(
                    value = cfClientSecret,
                    onValueChange = { cfClientSecret = it },
                    label = "Client Secret",
                    placeholder = "Cole o Client Secret",
                    visualTransformation = if (secretVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { secretVisible = !secretVisible }) {
                            Icon(
                                imageVector = if (secretVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = if (secretVisible) "Ocultar segredo" else "Mostrar segredo",
                                tint = colors.mutedForeground,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false,
                    ),
                )
                OpenMonetisPrimaryButton(
                    text = if (uiState.sessionSnapshot.cloudflareAccessConfigured) {
                        "Atualizar Service Token"
                    } else {
                        "Salvar Service Token"
                    },
                    onClick = {
                        onSaveCloudflareAccess(cfClientId, cfClientSecret)
                        showCloudflareSheet = false
                    },
                    enabled = cfClientId.isNotBlank() && cfClientSecret.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (uiState.sessionSnapshot.cloudflareAccessConfigured) {
                    OpenMonetisSecondaryButton(
                        text = "Remover Service Token",
                        onClick = {
                            onClearCloudflareAccess()
                            showCloudflareSheet = false
                        },
                        contentColor = colors.destructive,
                        borderColor = colors.destructive.copy(alpha = 0.36f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text("Sair da conta?") },
            text = {
                Text("A sessão será encerrada neste dispositivo. O endereço do servidor será mantido.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                ) {
                    Text("Sair", color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

@Composable
internal fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (destructive) colors.destructive else colors.mutedForeground,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = if (destructive) colors.destructive else colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = LucideIcons.ChevronRight,
            contentDescription = null,
            tint = colors.mutedForeground.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun SettingsStaticRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

@Composable
internal fun SettingsGroupTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
internal fun SettingsCardDivider() {
    HorizontalDivider(
        color = OpenMonetisTheme.colors.border,
        modifier = Modifier.padding(start = 52.dp, end = 16.dp),
    )
}

@Composable
internal fun SettingsSectionBlock(
    icon: ImageVector,
    title: String,
    description: String? = null,
    tint: Color = OpenMonetisTheme.colors.mutedForeground,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                    if (!description.isNullOrBlank()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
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
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.primaryForeground,
                checkedTrackColor = colors.primary,
            ),
        )
    }
}

@Composable
internal fun <T> SettingsSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    enabled: Boolean = true,
    onSelected: (T) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.secondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) colors.card else Color.Transparent)
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clickable(enabled = enabled) { onSelected(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) colors.foreground else colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal data class SettingsChoiceOption<out T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val logoPath: String? = null,
    val fallbackIcon: ImageVector? = null,
)

@Composable
internal fun SettingsPickerField(
    label: String,
    valueText: String,
    description: String? = null,
    logoPath: String? = null,
    fallbackIcon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val shape = RoundedCornerShape(OpenMonetisRadii.Control)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.foreground,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.background)
                .border(1.dp, colors.border, shape)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!logoPath.isNullOrBlank() && fallbackIcon != null) {
                OpenMonetisBrandLogo(
                    logo = logoPath,
                    fallbackIcon = fallbackIcon,
                    size = 24.dp,
                    showBorder = false,
                )
            } else if (fallbackIcon != null) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = LucideIcons.ChevronsUpDown,
                contentDescription = null,
                tint = colors.mutedForeground,
                modifier = Modifier.size(16.dp),
            )
        }
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SettingsChoiceModalSheet(
    title: String,
    options: List<SettingsChoiceOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.foreground,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = "Fechar",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = options,
                    key = { it.label + "_" + it.value.toString() },
                ) { option ->
                    val isSelected = option.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .background(if (isSelected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                onSelect(option.value)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!option.logoPath.isNullOrBlank() && option.fallbackIcon != null) {
                            OpenMonetisBrandLogo(
                                logo = option.logoPath,
                                fallbackIcon = option.fallbackIcon,
                                size = 28.dp,
                                showBorder = false,
                            )
                        } else if (option.fallbackIcon != null) {
                            Icon(
                                imageVector = option.fallbackIcon,
                                contentDescription = null,
                                tint = if (isSelected) colors.brandStrong else colors.mutedForeground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) colors.brandStrong else colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = null,
                                tint = colors.brandStrong,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsLoadingCard(label: String) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(contentPadding = PaddingValues(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
internal fun SettingsErrorRetryCard(
    message: String,
    onRetry: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.destructive,
            )
            OpenMonetisSecondaryButton(
                text = "Tentar novamente",
                onClick = onRetry,
                leadingIcon = LucideIcons.RefreshCw,
            )
        }
    }
}

private data class AppVersionInfo(
    val versionName: String,
    val displayVersion: String,
    val versionCode: Long,
)

private fun readAppVersionInfo(context: android.content.Context): AppVersionInfo {
    return runCatching {
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val rawName = pkgInfo.versionName.orEmpty().ifBlank { "1.0.0" }
        val cleanName = rawName.removeSuffix("-debug")
        val code = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        AppVersionInfo(
            versionName = rawName,
            displayVersion = cleanName,
            versionCode = code,
        )
    }.getOrElse {
        AppVersionInfo(versionName = "1.0.0", displayVersion = "1.0.0", versionCode = 100L)
    }
}

private fun loadBundledChangelogReleases(context: android.content.Context): List<AppChangelogRelease> {
    return runCatching {
        context.assets.open("CHANGELOG.md").bufferedReader(Charsets.UTF_8).use { reader ->
            AppChangelogParser.parse(reader.readText())
        }
    }.getOrDefault(emptyList())
}

@Composable
internal fun SettingsChangelogSection(
    contentPadding: PaddingValues,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val versionInfo = remember(context) { readAppVersionInfo(context) }
    val releases = remember(context) { loadBundledChangelogReleases(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "changelog_header") {
            SettingsSectionBlock(
                icon = LucideIcons.Info,
                title = "OpenMonetis Android",
                description = "Cliente nativo conectado à sua instância OpenMonetis.",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Versão instalada",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                    Text(
                        text = "v${versionInfo.displayVersion} (build ${versionInfo.versionCode})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                    )
                }
            }
        }

        if (releases.isEmpty()) {
            item(key = "changelog_empty") {
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Nenhuma nota de versão disponível neste pacote.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
            }
        } else {
            items(
                items = releases,
                key = { it.version },
            ) { release ->
                val isCurrentVersion = release.version == versionInfo.displayVersion
                val badgeLabel = if (isCurrentVersion) {
                    "Versão atual"
                } else {
                    AppChangelogParser.formatDatePtBr(release.date)
                }

                OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Versão ${release.version}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.foreground,
                                )
                                if (isCurrentVersion && release.date.isNotBlank()) {
                                    Text(
                                        text = AppChangelogParser.formatDatePtBr(release.date),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.mutedForeground,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                    .background(
                                        if (isCurrentVersion) {
                                            colors.brand.copy(alpha = 0.12f)
                                        } else {
                                            colors.muted
                                        },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isCurrentVersion) colors.brandStrong else colors.mutedForeground,
                                )
                            }
                        }

                        release.summary?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }

                        if (release.sections.isNotEmpty() || release.upgradeNotes.isNotEmpty()) {
                            HorizontalDivider(color = colors.border)
                        }

                        release.sections.forEach { section ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.foreground,
                                )
                                section.items.forEach { entry ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(colors.brandStrong),
                                        )
                                        Text(
                                            text = entry,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.foreground,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        if (release.upgradeNotes.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                    .background(colors.warning.copy(alpha = 0.10f))
                                    .border(
                                        width = 1.dp,
                                        color = colors.warning.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(OpenMonetisRadii.Control),
                                    )
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Notas de atualização",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.warning,
                                )
                                release.upgradeNotes.forEach { note ->
                                    Text(
                                        text = "• $note",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.foreground,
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
