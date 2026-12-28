package com.openmonetis.feature.auth.lock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisLogoMark
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.pageTitleLarge

@Composable
fun BiometricLockScreen(
    onUnlocked: () -> Unit,
    onSignOutRequested: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    fun triggerPrompt() {
        val activity = context as? FragmentActivity ?: return
        errorMessage = null
        BiometricLockHelper.authenticate(
            activity = activity,
            title = "Desbloquear OpenMonetis",
            subtitle = "Use sua biometria ou PIN",
            onSuccess = onUnlocked,
            onError = { message -> errorMessage = message },
        )
    }

    LaunchedEffect(Unit) {
        triggerPrompt()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        OpenMonetisLogoMark(size = 72.dp)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "OpenMonetis",
            style = MaterialTheme.typography.pageTitleLarge,
            color = colors.foreground,
            textAlign = TextAlign.Center,
        )

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Column {
                Spacer(modifier = Modifier.height(18.dp))
                OpenMonetisStatusBanner(
                    message = errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OpenMonetisPrimaryButton(
            text = "Desbloquear",
            onClick = ::triggerPrompt,
            leadingIcon = Icons.Outlined.Fingerprint,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(onClick = { showSignOutDialog = true }) {
            Text(
                text = "Sair da conta",
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedForeground,
            )
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sair da conta?") },
            text = {
                Text("A sessão e o cache local deste aparelho serão apagados.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutRequested()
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
