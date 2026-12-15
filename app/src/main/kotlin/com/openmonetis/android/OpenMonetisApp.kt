package com.openmonetis.android

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.openmonetis.android.navigation.AppRoute
import com.openmonetis.android.work.DueDateReminderWorker
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import com.openmonetis.feature.auth.connect.ConnectInstanceScreen
import com.openmonetis.feature.auth.connect.ConnectInstanceViewModel
import com.openmonetis.feature.auth.lock.BiometricLockScreen
import com.openmonetis.feature.auth.pairing.QrPairingScannerScreen
import com.openmonetis.feature.auth.pairing.QrPairingViewModel
import com.openmonetis.feature.auth.signin.SignInScreen
import com.openmonetis.feature.auth.signin.SignInViewModel
import com.openmonetis.feature.companion.CompanionSettingsScreen
import com.openmonetis.feature.companion.CompanionSettingsViewModel
import com.openmonetis.feature.home.MainShellScreen
import com.openmonetis.feature.home.MainShellViewModel
import com.openmonetis.feature.home.notes.NotesScreen
import com.openmonetis.feature.home.notes.NotesViewModel
import com.openmonetis.feature.home.organization.AttachmentsScreen
import com.openmonetis.feature.home.organization.AttachmentsViewModel
import com.openmonetis.feature.home.organization.CategoriesScreen
import com.openmonetis.feature.home.organization.CategoriesViewModel
import com.openmonetis.feature.home.organization.PeopleScreen
import com.openmonetis.feature.home.organization.PeopleViewModel
import com.openmonetis.feature.home.organization.TagsScreen
import com.openmonetis.feature.home.organization.TagsViewModel
import com.openmonetis.feature.home.settings.SettingsScreen
import com.openmonetis.feature.home.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun OpenMonetisApp(
    pendingPairingDeepLink: String?,
    onDeepLinkConsumed: () -> Unit,
    pendingSharedUris: List<Uri> = emptyList(),
    onSharedUrisConsumed: () -> Unit = {},
    pendingOpenTab: String? = null,
    onOpenTabConsumed: () -> Unit = {},
    pendingOpenNewTransaction: Boolean = false,
    onOpenNewTransactionConsumed: () -> Unit = {},
) {
    val rootViewModel: AppRootViewModel = koinViewModel()
    val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()

    OpenMonetisTheme(
        themeMode = rootState.snapshot.themeMode,
        amoledBlack = rootState.snapshot.amoledBlack,
    ) {
        val colors = OpenMonetisTheme.colors
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val activity = view.context as? Activity ?: return@SideEffect
                val window = activity.window ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !colors.isDark
                controller.isAppearanceLightNavigationBars = !colors.isDark

                val shouldProtectPreview = rootState.snapshot.isAuthenticated &&
                    (rootState.snapshot.lockSettings.enabled || rootState.isBiometricLocked)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    activity.setRecentsScreenshotEnabled(!shouldProtectPreview)
                }
                if (rootState.isBiometricLocked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        val reducedMotion = rememberPrefersReducedMotion()
        var splashMinDurationElapsed by remember { mutableStateOf(reducedMotion) }

        LaunchedEffect(reducedMotion) {
            if (reducedMotion) {
                splashMinDurationElapsed = true
            } else {
                delay(460L)
                splashMinDurationElapsed = true
            }
        }

        val showSplash = !rootState.isReady || !splashMinDurationElapsed

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            if (rootState.isReady) {
                val navController = rememberNavController()

                val startDestination: AppRoute = remember {
                    when {
                        rootState.snapshot.isAuthenticated -> AppRoute.ConnectionHome
                        rootState.snapshot.instanceConfig != null -> AppRoute.SignIn(sessionExpired = false)
                        else -> AppRoute.ConnectInstance
                    }
                }

                LaunchedEffect(pendingPairingDeepLink, rootState.snapshot.isAuthenticated) {
                    if (!pendingPairingDeepLink.isNullOrBlank() && !rootState.snapshot.isAuthenticated) {
                        navController.navigate(AppRoute.QrPairing(deepLinkUri = pendingPairingDeepLink)) {
                            launchSingleTop = true
                        }
                        onDeepLinkConsumed()
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                enterTransition = {
                    if (reducedMotion) {
                        fadeIn(tween(OpenMonetisMotion.DurationFastMs))
                    } else {
                        fadeIn(tween(OpenMonetisMotion.DurationBaseMs)) +
                            slideInHorizontally(tween(OpenMonetisMotion.DurationBaseMs)) { it / 14 }
                    }
                },
                exitTransition = {
                    fadeOut(tween(OpenMonetisMotion.DurationFastMs))
                },
                popEnterTransition = {
                    if (reducedMotion) {
                        fadeIn(tween(OpenMonetisMotion.DurationFastMs))
                    } else {
                        fadeIn(tween(OpenMonetisMotion.DurationBaseMs)) +
                            slideInHorizontally(tween(OpenMonetisMotion.DurationBaseMs)) { -it / 16 }
                    }
                },
                popExitTransition = {
                    if (reducedMotion) {
                        fadeOut(tween(OpenMonetisMotion.DurationFastMs))
                    } else {
                        fadeOut(tween(OpenMonetisMotion.DurationFastMs)) +
                            slideOutHorizontally(tween(OpenMonetisMotion.DurationFastMs)) { it / 14 }
                    }
                },
            ) {
                composable<AppRoute.ConnectInstance> {
                    val viewModel: ConnectInstanceViewModel = koinViewModel()
                    ConnectInstanceScreen(
                        viewModel = viewModel,
                        initialUrl = rootState.snapshot.instanceConfig?.baseUrl,
                        onConnected = {
                            navController.navigate(AppRoute.SignIn(sessionExpired = false))
                        },
                        onOpenQrScanner = {
                            navController.navigate(AppRoute.QrPairing())
                        },
                    )
                }

                composable<AppRoute.SignIn> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.SignIn>()
                    val viewModel: SignInViewModel = koinViewModel()
                    SignInScreen(
                        viewModel = viewModel,
                        sessionExpired = route.sessionExpired,
                        onAuthenticated = {
                            navController.navigate(AppRoute.ConnectionHome) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onChangeServer = {
                            navController.navigate(AppRoute.ConnectInstance) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenQrScanner = {
                            navController.navigate(AppRoute.QrPairing())
                        },
                    )
                }

                composable<AppRoute.QrPairing> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.QrPairing>()
                    val viewModel: QrPairingViewModel = koinViewModel()
                    QrPairingScannerScreen(
                        viewModel = viewModel,
                        initialDeepLinkUri = route.deepLinkUri,
                        onBack = { navController.popBackStack() },
                        onPaired = {
                            navController.navigate(AppRoute.ConnectionHome) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable<AppRoute.ConnectionHome> {
                    val viewModel: MainShellViewModel = koinViewModel()
                    MainShellScreen(
                        viewModel = viewModel,
                        pendingSharedUris = pendingSharedUris,
                        onSharedUrisConsumed = onSharedUrisConsumed,
                        pendingOpenTab = pendingOpenTab,
                        onOpenTabConsumed = onOpenTabConsumed,
                        pendingOpenNewTransaction = pendingOpenNewTransaction,
                        onOpenNewTransactionConsumed = onOpenNewTransactionConsumed,
                        onOpenCompanionSettings = {
                            navController.navigate(AppRoute.CompanionSettings)
                        },
                        onOpenPeople = {
                            navController.navigate(AppRoute.People)
                        },
                        onOpenCategories = {
                            navController.navigate(AppRoute.Categories)
                        },
                        onOpenTags = {
                            navController.navigate(AppRoute.Tags)
                        },
                        onOpenNotes = {
                            navController.navigate(AppRoute.Notes)
                        },
                        onOpenAttachments = {
                            navController.navigate(AppRoute.Attachments)
                        },
                        onOpenSettings = {
                            navController.navigate(AppRoute.Settings)
                        },
                        onSessionExpired = {
                            navController.navigate(AppRoute.SignIn(sessionExpired = true)) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onSignedOut = {
                            val target: AppRoute = if (rootState.snapshot.instanceConfig != null) {
                                AppRoute.SignIn(sessionExpired = false)
                            } else {
                                AppRoute.ConnectInstance
                            }
                            navController.navigate(target) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable<AppRoute.CompanionSettings> {
                    val viewModel: CompanionSettingsViewModel = koinViewModel()
                    CompanionSettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.Notes> {
                    val viewModel: NotesViewModel = koinViewModel()
                    NotesScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.People> {
                    val viewModel: PeopleViewModel = koinViewModel()
                    PeopleScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.Categories> {
                    val viewModel: CategoriesViewModel = koinViewModel()
                    CategoriesScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.Tags> {
                    val viewModel: TagsViewModel = koinViewModel()
                    TagsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.Attachments> {
                    val viewModel: AttachmentsViewModel = koinViewModel()
                    AttachmentsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AppRoute.Settings> {
                    val viewModel: SettingsViewModel = koinViewModel()
                    val context = LocalContext.current
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenCompanion = {
                            navController.navigate(AppRoute.CompanionSettings)
                        },
                        onOpenNotes = {
                            navController.navigate(AppRoute.Notes)
                        },
                        onTestDueReminderNow = {
                            DueDateReminderWorker.runNow(context, forceNotify = true)
                        },
                        onSessionExpired = {
                            navController.navigate(AppRoute.SignIn(sessionExpired = true)) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onSignedOut = {
                            val target: AppRoute = if (rootState.snapshot.instanceConfig != null) {
                                AppRoute.SignIn(sessionExpired = false)
                            } else {
                                AppRoute.ConnectInstance
                            }
                            navController.navigate(target) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }

                AnimatedVisibility(
                    visible = rootState.isBiometricLocked,
                    enter = fadeIn(tween(OpenMonetisMotion.DurationFastMs)),
                    exit = fadeOut(tween(OpenMonetisMotion.DurationFastMs)),
                ) {
                    BiometricLockScreen(
                        onUnlocked = rootViewModel::onBiometricUnlocked,
                        onSignOutRequested = {
                            rootViewModel.onSignOutFromLock()
                            navController.navigate(AppRoute.SignIn(sessionExpired = false)) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }

            AnimatedVisibility(
                visible = showSplash,
                exit = if (reducedMotion) {
                    fadeOut(tween(OpenMonetisMotion.DurationFastMs))
                } else {
                    fadeOut(tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            targetScale = 1.03f,
                        )
                },
            ) {
                OpenMonetisSplashScreen()
            }
        }
    }
}
