package com.openmonetis.feature.home.tabs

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.data.security.BiometricCapability
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.AuthMethod
import com.openmonetis.core.model.DueDateReminderSettings
import com.openmonetis.core.model.SessionValidationStatus
import com.openmonetis.core.model.ThemeMode

@Composable
fun SettingsTab(
    snapshot: AppSessionSnapshot,
    validationStatus: SessionValidationStatus,
    hideValues: Boolean,
    reminderSettings: DueDateReminderSettings,
    isSigningOut: Boolean,
    contentPadding: PaddingValues,
    onValidateSession: () -> Unit,
    onOpenCompanion: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenNotes: () -> Unit = {},
    onToggleHideValues: () -> Unit,
    onSetDueRemindersEnabled: (Boolean) -> Unit,
    onSetDueRemindersDaysBefore: (Int) -> Unit,
    onTestDueReminderNow: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetBiometricTimeout: (AppLockTimeout) -> Unit,
    onTestLockNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }

    var showSignOutDialog by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }

    val user = snapshot.session?.user
    val instance = snapshot.instanceConfig
    val (statusLabel, statusColor) = when (validationStatus) {
        SessionValidationStatus.VALIDATING -> "Validando..." to colors.info
        SessionValidationStatus.OFFLINE_CACHED -> "Offline" to colors.warning
        SessionValidationStatus.EXPIRED -> "Expirada" to colors.destructive
        else -> "Conectado" to colors.success
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Account summary card
        item(key = "settings_account") {
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OpenMonetisPersonAvatar(
                        name = user?.name ?: "OpenMonetis",
                        avatarUrl = user?.image,
                        size = 52.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        enabled = validationStatus != SessionValidationStatus.VALIDATING,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Validar sessão",
                            tint = colors.mutedForeground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Server & Integrations
        item(key = "settings_server") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionHeader("Servidor e integrações")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.Dns,
                        title = instance?.displayHost ?: "Servidor",
                        subtitle = instance?.serverVersion?.let { "OpenMonetis v$it" } ?: "Instância self-hosted",
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Outlined.Key,
                        title = "Autenticação",
                        subtitle = when (snapshot.session?.authMethod) {
                            AuthMethod.QR_PAIRING -> "Pareamento por QR Code"
                            AuthMethod.EMAIL_PASSWORD -> "E-mail e senha"
                            null -> "Sessão ativa"
                        },
                    )
                    SettingsDivider()
                    Box(modifier = Modifier.clickable(onClick = onOpenCompanion)) {
                        SettingsRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Companion",
                            subtitle = "Captura automática de notificações bancárias",
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.mutedForeground.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                    }
                }
            }
        }

        // Appearance & Privacy
        item(key = "settings_appearance_privacy") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionHeader("Aparência e privacidade")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = colors.mutedForeground,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Tema",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.foreground,
                                )
                                Text(
                                    text = when (snapshot.themeMode) {
                                        ThemeMode.SYSTEM -> "Acompanha o sistema"
                                        ThemeMode.LIGHT -> "Claro"
                                        ThemeMode.DARK -> "Escuro"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                        SettingsSegmentedRow(
                            options = listOf(
                                ThemeMode.SYSTEM to "Sistema",
                                ThemeMode.LIGHT to "Claro",
                                ThemeMode.DARK to "Escuro",
                            ),
                            selected = snapshot.themeMode,
                            onSelected = onSetThemeMode,
                        )
                    }

                    SettingsDivider()

                    SettingsRow(
                        icon = Icons.Outlined.VisibilityOff,
                        title = "Ocultar valores",
                        subtitle = if (hideValues) "Valores protegidos na tela" else "Valores exibidos normalmente",
                        trailing = {
                            Switch(
                                checked = hideValues,
                                onCheckedChange = { onToggleHideValues() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.primaryForeground,
                                    checkedTrackColor = colors.primary,
                                ),
                            )
                        },
                    )
                }
            }
        }

        // Local Due Date Reminders
        item(key = "settings_reminders") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionHeader("Lembretes locais")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.EventAvailable,
                        title = "Vencimentos e faturas",
                        subtitle = if (reminderSettings.enabled) {
                            when (reminderSettings.daysBefore) {
                                0 -> "Avisar no dia do vencimento"
                                1 -> "Avisar 1 dia antes"
                                else -> "Avisar ${reminderSettings.daysBefore} dias antes"
                            }
                        } else {
                            "Notificações desativadas"
                        },
                        trailing = {
                            Switch(
                                checked = reminderSettings.enabled,
                                onCheckedChange = onSetDueRemindersEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.primaryForeground,
                                    checkedTrackColor = colors.primary,
                                ),
                            )
                        },
                    )
                    AnimatedVisibility(visible = reminderSettings.enabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HorizontalDivider(color = colors.border)
                            SettingsSegmentedRow(
                                options = listOf(
                                    0 to "No dia",
                                    1 to "1 dia",
                                    3 to "3 dias",
                                ),
                                selected = when {
                                    reminderSettings.daysBefore <= 0 -> 0
                                    reminderSettings.daysBefore <= 1 -> 1
                                    else -> 3
                                },
                                onSelected = onSetDueRemindersDaysBefore,
                            )
                            OpenMonetisSecondaryButton(
                                text = "Verificar vencimentos agora",
                                onClick = onTestDueReminderNow,
                                leadingIcon = Icons.Outlined.NotificationsActive,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Security
        item(key = "settings_security") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionHeader("Segurança")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Bloqueio por biometria",
                        subtitle = when (biometricCapability) {
                            BiometricCapability.AVAILABLE ->
                                if (snapshot.lockSettings.enabled) "Exigir ao abrir o aplicativo" else "Desativado"
                            BiometricCapability.NOT_ENROLLED -> "Cadastre uma biometria no Android"
                            BiometricCapability.UNAVAILABLE -> "Indisponível neste aparelho"
                        },
                        trailing = {
                            Switch(
                                checked = snapshot.lockSettings.enabled,
                                enabled = biometricCapability == BiometricCapability.AVAILABLE,
                                onCheckedChange = { shouldEnable ->
                                    biometricError = null
                                    if (!shouldEnable) {
                                        onSetBiometricEnabled(false)
                                        return@Switch
                                    }
                                    val activity = context as? FragmentActivity
                                    if (activity == null) {
                                        onSetBiometricEnabled(true)
                                        return@Switch
                                    }
                                    BiometricLockHelper.authenticate(
                                        activity = activity,
                                        title = "Ativar biometria",
                                        subtitle = "Confirme sua biometria ou PIN",
                                        onSuccess = { onSetBiometricEnabled(true) },
                                        onError = { message -> biometricError = message },
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.primaryForeground,
                                    checkedTrackColor = colors.primary,
                                ),
                            )
                        },
                    )

                    AnimatedVisibility(visible = !biometricError.isNullOrBlank()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            OpenMonetisStatusBanner(
                                message = biometricError.orEmpty(),
                                tone = BannerTone.ERROR,
                            )
                        }
                    }

                    AnimatedVisibility(visible = snapshot.lockSettings.enabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HorizontalDivider(color = colors.border)
                            SettingsSegmentedRow(
                                options = listOf(
                                    AppLockTimeout.IMMEDIATE to "Imediato",
                                    AppLockTimeout.ONE_MINUTE to "1 min",
                                    AppLockTimeout.FIVE_MINUTES to "5 min",
                                ),
                                selected = snapshot.lockSettings.timeout,
                                onSelected = onSetBiometricTimeout,
                            )
                            OpenMonetisSecondaryButton(
                                text = "Testar bloqueio",
                                onClick = onTestLockNow,
                                leadingIcon = Icons.Outlined.Lock,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Sign out & app footer
        item(key = "settings_signout") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OpenMonetisSecondaryButton(
                    text = if (isSigningOut) "Saindo..." else "Sair da conta",
                    onClick = { showSignOutDialog = true },
                    enabled = !isSigningOut,
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                    contentColor = colors.destructive,
                    borderColor = colors.destructive.copy(alpha = 0.36f),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "OpenMonetis Android",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground.copy(alpha = 0.72f),
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sair da conta?") },
            text = {
                Text("A sessão neste aparelho será encerrada e o cache local será apagado.")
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
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp, end = 16.dp),
        color = OpenMonetisTheme.colors.border,
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun <T> SettingsSegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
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
        val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
        options.forEach { (value, label) ->
            val isSelected = value == selected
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
                    .clickable { onSelected(value) }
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
