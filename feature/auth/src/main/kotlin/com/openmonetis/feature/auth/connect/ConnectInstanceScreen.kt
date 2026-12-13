package com.openmonetis.feature.auth.connect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisLogoMark
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme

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
            }
        }
    }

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
            style = MaterialTheme.typography.displaySmall,
            color = colors.foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Conecte sua instância.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.height(36.dp))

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

        AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                OpenMonetisStatusBanner(
                    message = uiState.errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(28.dp))

        OpenMonetisPrimaryButton(
            text = if (uiState.isLoading) "Conectando..." else "Continuar",
            onClick = viewModel::onConnectClicked,
            loading = uiState.isLoading,
            enabled = uiState.urlInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
            Text(
                text = "ou",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
        }

        Spacer(modifier = Modifier.height(18.dp))

        OpenMonetisSecondaryButton(
            text = "Escanear QR Code",
            onClick = onOpenQrScanner,
            leadingIcon = Icons.Outlined.QrCodeScanner,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
