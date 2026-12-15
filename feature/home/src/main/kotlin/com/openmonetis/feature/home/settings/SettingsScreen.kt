package com.openmonetis.feature.home.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.LocalInstanceBaseUrl
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenCompanion: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenNotes: () -> Unit,
    onTestDueReminderNow: () -> Unit,
    onSessionExpired: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    val activeSection = uiState.activeSection

    BackHandler(enabled = activeSection != null) {
        viewModel.navigateBackToHub()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.SessionExpired -> onSessionExpired()
                SettingsEvent.SignedOut -> onSignedOut()
            }
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(
        top = statusTop + 76.dp,
        start = 16.dp,
        end = 16.dp,
        bottom = navBottom + 28.dp,
    )

    CompositionLocalProvider(
        LocalInstanceBaseUrl provides uiState.sessionSnapshot.instanceConfig?.baseUrl,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
            ) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        val enteringSection = targetState != null && initialState == null
                        val direction = if (enteringSection) 1 else -1
                        (slideInHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> (fullWidth * 0.14f * direction).toInt() },
                        ) + fadeIn(tween(180))) togetherWith (slideOutHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> -(fullWidth * 0.08f * direction).toInt() },
                        ) + fadeOut(tween(150)))
                    },
                    label = "settings_section_transition",
                ) { section ->
                    when (section) {
                        null -> SettingsHubContent(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onOpenSection = viewModel::openSection,
                            onValidateSession = viewModel::validateSessionNow,
                            onSaveCloudflareAccess = viewModel::saveCloudflareAccessCredentials,
                            onClearCloudflareAccess = viewModel::clearCloudflareAccessCredentials,
                            onSignOut = viewModel::signOut,
                        )
                        SettingsSection.PROFILE -> SettingsProfileSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onRetry = viewModel::loadProfile,
                            onSaveProfile = viewModel::saveProfile,
                            onOpenSecurity = { viewModel.openSection(SettingsSection.SECURITY) },
                        )
                        SettingsSection.PREFERENCES -> SettingsPreferencesSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onRetry = viewModel::loadPreferences,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetAmoledBlack = viewModel::setAmoledBlack,
                            onSavePreferences = viewModel::savePreferences,
                            onResetPreferences = viewModel::resetPreferencesToDefaults,
                        )
                        SettingsSection.DUE_DATE_RULES -> SettingsDueDateRulesSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onRetry = viewModel::loadDueDateRules,
                            onUpdateDraft = viewModel::updateDueDateRulesDraft,
                            onPreview = viewModel::previewDueDateRules,
                            onSave = viewModel::saveDueDateRules,
                            onDiscard = viewModel::discardDueDateRulesChanges,
                        )
                        SettingsSection.SECURITY -> SettingsSecuritySection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onRetry = viewModel::loadSecurity,
                            onSetBiometricEnabled = viewModel::setBiometricLockEnabled,
                            onSetBiometricTimeout = viewModel::setBiometricTimeout,
                            onTestLockNow = viewModel::triggerLockTestNow,
                            onChangePassword = viewModel::changePassword,
                            onRenamePasskey = viewModel::renamePasskey,
                            onDeletePasskey = viewModel::deletePasskey,
                        )
                        SettingsSection.INTEGRATIONS -> SettingsIntegrationsSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onRetry = viewModel::loadIntegrations,
                            onOpenCompanion = onOpenCompanion,
                            onCreatePairingCode = viewModel::createMobilePairingCode,
                            onDismissPairingCode = viewModel::dismissCreatedPairingCode,
                            onRevokePairedSession = viewModel::revokeMobilePairedSession,
                            onCreateDeviceToken = viewModel::createDeviceToken,
                            onRotateDeviceToken = viewModel::rotateDeviceToken,
                            onRevokeDeviceToken = viewModel::revokeDeviceToken,
                            onDismissCreatedToken = viewModel::dismissCreatedDeviceToken,
                        )
                        SettingsSection.REMINDERS -> SettingsRemindersSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onSetEnabled = viewModel::setDueRemindersEnabled,
                            onSetDaysBefore = viewModel::setDueRemindersDaysBefore,
                            onTestNow = onTestDueReminderNow,
                        )
                        SettingsSection.CHANGELOG -> SettingsChangelogSection(
                            contentPadding = contentPadding,
                        )
                        SettingsSection.ACCOUNT_DATA -> SettingsAccountDataSection(
                            uiState = uiState,
                            contentPadding = contentPadding,
                            onResetData = viewModel::resetFinancialData,
                            onDeleteAccount = viewModel::deleteAccount,
                        )
                    }
                }
            }

            OpenMonetisGlassTopBar(
                title = activeSection?.title ?: "Ajustes",
                hazeState = hazeState,
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeSection != null) {
                                viewModel.navigateBackToHub()
                            } else {
                                onBack()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = LucideIcons.ArrowLeft,
                            contentDescription = "Voltar",
                            tint = colors.foreground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 16.dp),
            )
        }
    }
}
