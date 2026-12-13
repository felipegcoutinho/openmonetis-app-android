package com.openmonetis.feature.auth.home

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.data.security.BiometricCapability
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisLogoMark
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.AppLockTimeout
import com.openmonetis.core.model.AuthMethod
import com.openmonetis.core.model.SessionValidationStatus
import com.openmonetis.core.model.ThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun ConnectionHomeScreen(
    viewModel: ConnectionHomeViewModel,
    onSessionExpired: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val hazeState = remember { HazeState() }
    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }

    var showSignOutDialog by remember { mutableStateOf(false) }
    var biometricMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ConnectionHomeEvent.SessionExpired -> onSessionExpired()
                ConnectionHomeEvent.SignedOut -> onSignedOut()
            }
        }
    }

    val snapshot = uiState.snapshot
    val user = snapshot.session?.user
    val instance = snapshot.instanceConfig

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(top = 80.dp, start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Native profile hero
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val initials = user?.name
                    ?.trim()
                    ?.split(' ')
                    ?.filter { it.isNotBlank() }
                    ?.take(2)
                    ?.joinToString("") { it.first().uppercase() }
                    ?.ifBlank { "OM" }
                    ?: "OM"

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .border(1.dp, colors.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.brandStrong,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = user?.name ?: "Conta conectada",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = user?.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                SessionStatusBadge(status = uiState.validationStatus)
            }

            AnimatedVisibility(visible = uiState.validationStatus == SessionValidationStatus.OFFLINE_CACHED) {
                OpenMonetisStatusBanner(
                    message = uiState.statusDetail ?: "Sem conexão com o servidor.",
                    tone = BannerTone.WARNING,
                )
            }

            // Grouped Connection Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Conexão")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    NativeListRow(
                        icon = Icons.Outlined.Dns,
                        iconTint = colors.brandStrong,
                        title = instance?.displayHost ?: "Servidor",
                        subtitle = instance?.serverVersion?.let { "OpenMonetis v$it" } ?: "—",
                        subtitleMono = true,
                        trailing = {
                            IconButton(
                                onClick = viewModel::validateSessionNow,
                                enabled = uiState.validationStatus != SessionValidationStatus.VALIDATING,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Validar sessão",
                                    tint = colors.foreground,
                                )
                            }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 72.dp),
                        color = colors.border,
                    )
                    NativeListRow(
                        icon = Icons.Outlined.Key,
                        iconTint = colors.info,
                        title = "Sessão",
                        subtitle = when (snapshot.session?.authMethod) {
                            AuthMethod.QR_PAIRING -> "Pareamento QR"
                            AuthMethod.EMAIL_PASSWORD -> "E-mail e senha"
                            null -> "Ativa"
                        },
                    )
                }
            }

            // Grouped Security Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Segurança")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    NativeListRow(
                        icon = Icons.Outlined.Fingerprint,
                        iconTint = colors.success,
                        title = "Biometria",
                        subtitle = when (biometricCapability) {
                            BiometricCapability.AVAILABLE ->
                                if (snapshot.lockSettings.enabled) "Ativo" else "Desativado"
                            BiometricCapability.NOT_ENROLLED -> "Cadastre nos ajustes"
                            BiometricCapability.UNAVAILABLE -> "Indisponível"
                        },
                        trailing = {
                            Switch(
                                checked = snapshot.lockSettings.enabled,
                                enabled = biometricCapability == BiometricCapability.AVAILABLE,
                                onCheckedChange = { shouldEnable ->
                                    biometricMessage = null
                                    if (!shouldEnable) {
                                        viewModel.setBiometricLockEnabled(false)
                                        return@Switch
                                    }
                                    val activity = context as? FragmentActivity
                                    if (activity == null) {
                                        viewModel.setBiometricLockEnabled(true)
                                        return@Switch
                                    }
                                    BiometricLockHelper.authenticate(
                                        activity = activity,
                                        title = "Ativar biometria",
                                        subtitle = "Confirme sua biometria ou PIN",
                                        onSuccess = { viewModel.setBiometricLockEnabled(true) },
                                        onError = { message -> biometricMessage = message },
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.primaryForeground,
                                    checkedTrackColor = colors.primary,
                                ),
                            )
                        },
                    )

                    AnimatedVisibility(visible = !biometricMessage.isNullOrBlank()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            OpenMonetisStatusBanner(
                                message = biometricMessage.orEmpty(),
                                tone = BannerTone.ERROR,
                            )
                        }
                    }

                    AnimatedVisibility(visible = snapshot.lockSettings.enabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HorizontalDivider(color = colors.border)
                            SegmentedOptionRow(
                                options = listOf(
                                    AppLockTimeout.IMMEDIATE to "Imediato",
                                    AppLockTimeout.ONE_MINUTE to "1 min",
                                    AppLockTimeout.FIVE_MINUTES to "5 min",
                                ),
                                selected = snapshot.lockSettings.timeout,
                                onSelected = viewModel::setBiometricTimeout,
                            )
                            OpenMonetisSecondaryButton(
                                text = "Testar bloqueio",
                                onClick = viewModel::triggerLockTestNow,
                                leadingIcon = Icons.Outlined.Lock,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Theme Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Tema")
                SegmentedOptionRow(
                    options = listOf(
                        ThemeMode.SYSTEM to "Sistema",
                        ThemeMode.LIGHT to "Claro",
                        ThemeMode.DARK to "Escuro",
                    ),
                    selected = snapshot.themeMode,
                    onSelected = viewModel::setThemeMode,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            OpenMonetisSecondaryButton(
                text = if (uiState.isSigningOut) "Saindo..." else "Sair da conta",
                onClick = { showSignOutDialog = true },
                enabled = !uiState.isSigningOut,
                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                contentColor = colors.destructive,
                borderColor = colors.destructive.copy(alpha = 0.36f),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OpenMonetisGlassTopBar(
            title = "OpenMonetis",
            hazeState = hazeState,
            navigationIcon = {
                Box(modifier = Modifier.padding(start = 6.dp, end = 4.dp)) {
                    OpenMonetisLogoMark(size = 34.dp)
                }
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )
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
                        viewModel.signOut(keepInstanceUrl = true)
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
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun NativeListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    subtitleMono: Boolean = false,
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
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = if (subtitleMono) {
                    MaterialTheme.typography.bodySmall.asTabularMono()
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun SessionStatusBadge(status: SessionValidationStatus) {
    val colors = OpenMonetisTheme.colors
    val (label, tint, icon) = when (status) {
        SessionValidationStatus.VALID -> Triple("Ativa", colors.success, Icons.Outlined.CheckCircle)
        SessionValidationStatus.OFFLINE_CACHED -> Triple("Offline", colors.warning, Icons.Outlined.CloudOff)
        SessionValidationStatus.VALIDATING -> Triple("Sync", colors.info, Icons.Outlined.VerifiedUser)
        SessionValidationStatus.EXPIRED -> Triple("Expirada", colors.destructive, Icons.Outlined.Lock)
        SessionValidationStatus.IDLE -> Triple("Pronta", colors.mutedForeground, Icons.Outlined.VerifiedUser)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}

@Composable
private fun <T> SegmentedOptionRow(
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
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.foreground else colors.mutedForeground,
                )
            }
        }
    }
}
