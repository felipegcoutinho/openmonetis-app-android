package com.openmonetis.feature.auth.connect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisLogoMark
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.pageTitleLarge
import com.openmonetis.feature.auth.PAIRING_HINT

@Composable
fun ConnectInstanceScreen(
    viewModel: ConnectInstanceViewModel,
    initialUrl: String?,
    onConnected: () -> Unit,
    onOpenQrScanner: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.preloadUrl(initialUrl)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ConnectInstanceEvent.InstanceConnected -> onConnected()
                ConnectInstanceEvent.ReadyForQrScanner -> onOpenQrScanner()
            }
        }
    }

    val hasCfTokenDraft = uiState.cfClientIdInput.isNotBlank() && uiState.cfClientSecretInput.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        OpenMonetisLogoMark(size = 60.dp)

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "OpenMonetis",
            style = MaterialTheme.typography.pageTitleLarge,
            color = colors.foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Conecte o app à sua instância.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Pairing works for every account, including Google and passkey sign-ins, and already
        // carries the server address, so it is the main path.
        OpenMonetisPrimaryButton(
            text = "Escanear QR Code",
            onClick = viewModel::onOpenQrScannerClicked,
            leadingIcon = Icons.Outlined.QrCodeScanner,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = PAIRING_HINT,
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
            Text(
                text = "ou entre pelo endereço",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
        }

        Spacer(modifier = Modifier.height(20.dp))

        OpenMonetisTextField(
            value = uiState.urlInput,
            onValueChange = viewModel::onUrlChanged,
            label = "Servidor",
            placeholder = if (uiState.allowCleartextDebug) {
                "financas.exemplo.com"
            } else {
                "https://financas.exemplo.com"
            },
            enabled = !uiState.isLoading,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(
                onGo = { viewModel.onConnectClicked() },
            ),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Optional Cloudflare Access Service Token section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !uiState.isLoading) {
                        viewModel.onToggleCloudflareAccessSection()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = if (hasCfTokenDraft) colors.brandStrong else colors.mutedForeground,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cloudflare Access (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.foreground,
                    )
                    Text(
                        text = if (hasCfTokenDraft) {
                            "Service Token preenchido"
                        } else {
                            "Para instâncias atrás do Zero Trust"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
                if (hasCfTokenDraft) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.success.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Ativo",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.success,
                        )
                    }
                }
                Icon(
                    imageVector = if (uiState.cfAccessExpanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = if (uiState.cfAccessExpanded) "Recolher" else "Expandir",
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(20.dp),
                )
            }

            AnimatedVisibility(visible = uiState.cfAccessExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = colors.border)
                    Text(
                        text = "Os headers CF-Access-Client-Id e CF-Access-Client-Secret ficam criptografados no aparelho e são enviados apenas para o domínio da sua instância.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                    OpenMonetisTextField(
                        value = uiState.cfClientIdInput,
                        onValueChange = viewModel::onCloudflareClientIdChanged,
                        label = "Client ID",
                        placeholder = "xxxxxxxxxxxxxxxx.access",
                        enabled = !uiState.isLoading,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = colors.mutedForeground,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false,
                        ),
                    )
                    OpenMonetisTextField(
                        value = uiState.cfClientSecretInput,
                        onValueChange = viewModel::onCloudflareClientSecretChanged,
                        label = "Client Secret",
                        placeholder = "Cole o Client Secret",
                        enabled = !uiState.isLoading,
                        visualTransformation = if (uiState.cfSecretVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = viewModel::onToggleCloudflareSecretVisibility) {
                                Icon(
                                    imageVector = if (uiState.cfSecretVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (uiState.cfSecretVisible) {
                                        "Ocultar segredo"
                                    } else {
                                        "Mostrar segredo"
                                    },
                                    tint = colors.mutedForeground,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (uiState.urlInput.isNotBlank()) {
                                    viewModel.onConnectClicked()
                                }
                            },
                        ),
                    )
                    if (uiState.cfAccessConfigured || uiState.cfClientIdInput.isNotBlank() || uiState.cfClientSecretInput.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = viewModel::onClearCloudflareAccess,
                                enabled = !uiState.isLoading,
                            ) {
                                Text(
                                    text = "Limpar token",
                                    color = colors.destructive,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                OpenMonetisStatusBanner(
                    message = uiState.errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OpenMonetisSecondaryButton(
            text = if (uiState.isLoading) "Conectando..." else "Continuar",
            onClick = viewModel::onConnectClicked,
            loading = uiState.isLoading,
            enabled = uiState.urlInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
