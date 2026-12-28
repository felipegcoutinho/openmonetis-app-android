package com.openmonetis.feature.auth.signin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.data.security.BiometricCapability
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.pageTitleLarge
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.feature.auth.PAIRING_HINT

@Composable
fun SignInScreen(
    viewModel: SignInViewModel,
    sessionExpired: Boolean,
    onAuthenticated: () -> Unit,
    onChangeServer: () -> Unit,
    onOpenQrScanner: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val canOfferBiometric = remember(context) {
        BiometricLockHelper.checkCapability(context) == BiometricCapability.AVAILABLE
    }
    var biometricError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sessionExpired) {
        viewModel.setSessionExpiredNotice(sessionExpired)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SignInEvent.Authenticated -> onAuthenticated()
                SignInEvent.InstanceCleared -> onChangeServer()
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
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = viewModel::onChangeServerClicked) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colors.foreground,
                )
            }

            uiState.instanceConfig?.let { instance ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                        .clickable(onClick = viewModel::onChangeServerClicked)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = instance.displayHost,
                        style = MaterialTheme.typography.labelMedium.asTabularMono(),
                        color = colors.foreground,
                    )
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = "Trocar servidor",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Entrar",
            style = MaterialTheme.typography.pageTitleLarge,
            color = colors.foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Use o e-mail e a senha da sua conta OpenMonetis.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.mutedForeground,
        )

        AnimatedVisibility(visible = uiState.sessionExpiredNotice) {
            Column {
                Spacer(modifier = Modifier.height(18.dp))
                OpenMonetisStatusBanner(
                    message = "Sessão expirada. Entre novamente.",
                    tone = BannerTone.WARNING,
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        OpenMonetisTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChanged,
            label = "E-mail",
            placeholder = "voce@exemplo.com",
            enabled = !uiState.isLoading,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Email,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        OpenMonetisTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChanged,
            label = "Senha",
            placeholder = "••••••••",
            enabled = !uiState.isLoading,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                )
            },
            trailingIcon = {
                IconButton(onClick = viewModel::onTogglePasswordVisibility) {
                    Icon(
                        imageVector = if (uiState.isPasswordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (uiState.isPasswordVisible) {
                            "Ocultar senha"
                        } else {
                            "Mostrar senha"
                        },
                        tint = colors.mutedForeground,
                    )
                }
            },
            visualTransformation = if (uiState.isPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    viewModel.onSignInClicked(canOfferBiometricLock = canOfferBiometric)
                },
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
            text = if (uiState.isLoading) "Entrando..." else "Entrar",
            onClick = {
                focusManager.clearFocus()
                viewModel.onSignInClicked(canOfferBiometricLock = canOfferBiometric)
            },
            loading = uiState.isLoading,
            enabled = uiState.email.isNotBlank() && uiState.password.isNotBlank(),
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
            text = "Entrar com QR Code",
            onClick = onOpenQrScanner,
            leadingIcon = Icons.Outlined.QrCodeScanner,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Entra com Google ou passkey? Use o QR Code. $PAIRING_HINT",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (uiState.showBiometricOffer) {
        AlertDialog(
            onDismissRequest = viewModel::onBiometricOfferDismissed,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = colors.brandStrong,
                )
            },
            title = { Text("Ativar biometria?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Exigir biometria ou PIN ao abrir o OpenMonetis.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!biometricError.isNullOrBlank()) {
                        Text(
                            text = biometricError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.destructive,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val activity = context as? FragmentActivity
                        if (activity == null) {
                            viewModel.onBiometricLockConfirmed()
                            return@TextButton
                        }
                        BiometricLockHelper.authenticate(
                            activity = activity,
                            title = "Ativar biometria",
                            subtitle = "Confirme sua biometria ou PIN",
                            onSuccess = {
                                biometricError = null
                                viewModel.onBiometricLockConfirmed()
                            },
                            onError = { message -> biometricError = message },
                        )
                    },
                ) {
                    Text("Ativar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onBiometricOfferDismissed) {
                    Text("Depois")
                }
            },
        )
    }
}
