package com.openmonetis.feature.companion

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisMoneyText
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.model.CompanionCaptureStatus
import com.openmonetis.core.model.KnownBrazilianBankApps
import com.openmonetis.core.model.OpenMonetisLogoCatalog
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CompanionSettingsScreen(
    viewModel: CompanionSettingsViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hazeState = remember { HazeState() }

    val postNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onToggleLocalAlert(granted)
    }

    // Refresh Android notification access permission whenever returning from System Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var installedApps by remember { mutableStateOf<List<MonitoredAppEntry>>(emptyList()) }
    var showAllInstalledApps by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        installedApps = withContext(Dispatchers.IO) {
            loadMonitoredAppEntries(context)
        }
    }

    val filteredApps = remember(installedApps, uiState.searchQuery, showAllInstalledApps, uiState.settings.monitoredPackages) {
        val q = uiState.searchQuery.trim()
        val base = if (installedApps.isNotEmpty()) {
            installedApps
        } else {
            KnownBrazilianBankApps.catalog.map { bank ->
                MonitoredAppEntry(
                    packageName = bank.packageName,
                    displayName = bank.displayName,
                    isInstalled = false,
                    isKnownBank = true,
                    iconBitmap = null,
                    fallbackLogoPath = resolveBankLogoPath(bank.displayName),
                )
            }
        }
        val scoped = if (showAllInstalledApps || q.isNotEmpty()) {
            base
        } else {
            base.filter { it.isKnownBank || it.packageName in uiState.settings.monitoredPackages }
        }
        val searched = if (q.isEmpty()) {
            scoped
        } else {
            scoped.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
        searched.sortedWith(
            compareByDescending<MonitoredAppEntry> { it.packageName in uiState.settings.monitoredPackages }
                .thenByDescending { it.isInstalled && it.isKnownBank }
                .thenByDescending { it.isInstalled }
                .thenBy { it.displayName.lowercase() },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
            contentPadding = PaddingValues(
                top = statusTop + 76.dp,
                start = 18.dp,
                end = 18.dp,
                bottom = navBottom + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "companion_feedback") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
                        OpenMonetisStatusBanner(
                            message = uiState.errorMessage.orEmpty(),
                            tone = BannerTone.ERROR,
                        )
                    }
                    AnimatedVisibility(visible = !uiState.feedbackMessage.isNullOrBlank()) {
                        OpenMonetisStatusBanner(
                            message = uiState.feedbackMessage.orEmpty(),
                            tone = BannerTone.SUCCESS,
                        )
                    }
                }
            }

            // Master control & Notification Access permission
            item(key = "companion_master_card") {
                OpenMonetisSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = colors.brandStrong,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Captura automática",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.foreground,
                            )
                            Text(
                                text = when {
                                    uiState.settings.captureEnabled && uiState.isListenerGranted -> "Ativa"
                                    uiState.settings.captureEnabled -> "Aguardando permissão"
                                    else -> "Desativada"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.settings.captureEnabled && uiState.isListenerGranted) {
                                    colors.success
                                } else {
                                    colors.mutedForeground
                                },
                            )
                        }
                        Switch(
                            checked = uiState.settings.captureEnabled,
                            enabled = !uiState.isBusy,
                            onCheckedChange = viewModel::onToggleCapture,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.primaryForeground,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }

                    if (!uiState.isListenerGranted) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OpenMonetisStatusBanner(
                            message = "Libere o acesso às notificações do Android para o OpenMonetis capturar compras.",
                            tone = BannerTone.WARNING,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OpenMonetisPrimaryButton(
                            text = "Liberar acesso às notificações",
                            onClick = { CompanionAccessHelper.openNotificationListenerSettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avisar ao capturar",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                            )
                            Text(
                                text = "Atalho direto para o Inbox",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        Switch(
                            checked = uiState.settings.localAlertEnabled,
                            onCheckedChange = { enable ->
                                if (
                                    enable &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !CompanionAccessHelper.hasPostNotificationsPermission(context)
                                ) {
                                    postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.onToggleLocalAlert(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.primaryForeground,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }
                }
            }

            // Device Token & Queue status
            item(key = "companion_queue_card") {
                OpenMonetisSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (uiState.settings.tokenInvalidated) {
                                    Icons.Outlined.WarningAmber
                                } else {
                                    Icons.Outlined.Key
                                },
                                contentDescription = null,
                                tint = if (uiState.settings.tokenInvalidated) colors.destructive else colors.info,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Credencial Companion",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = uiState.settings.deviceTokenInfo?.let {
                                        "${it.tokenPrefix}..."
                                    } ?: "Será gerada automaticamente",
                                    style = MaterialTheme.typography.bodySmall.asTabularMono(),
                                    color = colors.mutedForeground,
                                )
                            }
                        }

                        if (uiState.settings.deviceTokenInfo != null) {
                            IconButton(
                                onClick = {
                                    if (uiState.settings.tokenInvalidated) {
                                        viewModel.onRegenerateCredential()
                                    } else {
                                        viewModel.onVerifyCredential()
                                    }
                                },
                                enabled = !uiState.isBusy,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Verificar credencial",
                                    tint = colors.foreground,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QueueMetricPill(
                            label = "Na fila",
                            value = uiState.pendingCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        QueueMetricPill(
                            label = "Enviadas",
                            value = uiState.sentCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpenMonetisSecondaryButton(
                            text = "Sincronizar",
                            onClick = viewModel::onSyncNow,
                            enabled = !uiState.isBusy,
                            leadingIcon = Icons.Outlined.Sync,
                            modifier = Modifier.weight(1f),
                        )
                        OpenMonetisSecondaryButton(
                            text = "Testar",
                            onClick = viewModel::onSendTestCapture,
                            enabled = !uiState.isBusy,
                            leadingIcon = Icons.Outlined.Science,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Recent captures
            if (uiState.recentCaptures.isNotEmpty()) {
                item(key = "recent_captures_header") {
                    Text(
                        text = "Últimas capturas",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                item(key = "recent_captures_list") {
                    OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                        uiState.recentCaptures.take(8).forEachIndexed { idx, cap ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cap.parsedName ?: cap.originalText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            cap.sourceAppName,
                                            when (cap.status) {
                                                CompanionCaptureStatus.SENT -> "Enviada"
                                                CompanionCaptureStatus.PENDING -> "Na fila"
                                                CompanionCaptureStatus.FAILED -> cap.lastError ?: "Erro"
                                            },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (cap.status) {
                                            CompanionCaptureStatus.SENT -> colors.success
                                            CompanionCaptureStatus.PENDING -> colors.warning
                                            CompanionCaptureStatus.FAILED -> colors.destructive
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (cap.parsedAmount != null) {
                                    OpenMonetisMoneyText(
                                        amount = cap.parsedAmount!!,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        animateChanges = false,
                                    )
                                } else if (cap.status == CompanionCaptureStatus.SENT) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Enviada",
                                        tint = colors.success,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (idx < uiState.recentCaptures.take(8).lastIndex) {
                                HorizontalDivider(color = colors.border)
                            }
                        }
                    }
                }
            }

            // Monitored apps section (Companion-style installed apps with real logos)
            item(key = "monitored_apps_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Apps monitorados (${uiState.settings.monitoredPackages.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                .background(colors.secondary)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(false to "Bancos", true to "Todos").forEach { (allMode, label) ->
                                val selected = showAllInstalledApps == allMode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(if (selected) colors.card else colors.secondary)
                                        .then(
                                            if (selected) Modifier.border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                            else Modifier,
                                        )
                                        .clickable { showAllInstalledApps = allMode }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.foreground else colors.mutedForeground,
                                    )
                                }
                            }
                        }
                    }
                    OpenMonetisTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        label = "",
                        placeholder = "Buscar apps instalados ou bancos...",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.mutedForeground,
                            )
                        },
                    )
                }
            }

            item(key = "monitored_apps_card") {
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    if (filteredApps.isEmpty()) {
                        Text(
                            text = "Nenhum app encontrado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        filteredApps.forEachIndexed { idx, app ->
                            val checked = app.packageName in uiState.settings.monitoredPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.onToggleMonitoredApp(app.packageName, !checked)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap,
                                        contentDescription = app.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                } else {
                                    OpenMonetisBrandLogo(
                                        logo = app.fallbackLogoPath,
                                        fallbackIcon = if (app.isKnownBank) Icons.Outlined.AccountBalance else Icons.Outlined.Apps,
                                        size = 38.dp,
                                        cornerRadius = 10.dp,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (app.isInstalled) {
                                            "Instalado · ${app.packageName}"
                                        } else {
                                            app.packageName
                                        },
                                        style = MaterialTheme.typography.labelSmall.asTabularMono(),
                                        color = colors.mutedForeground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        viewModel.onToggleMonitoredApp(app.packageName, isChecked)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.primary,
                                        checkmarkColor = colors.primaryForeground,
                                    ),
                                )
                            }
                            if (idx < filteredApps.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 66.dp),
                                    color = colors.border,
                                )
                            }
                        }
                    }
                }
            }
        }

        OpenMonetisGlassTopBar(
            title = "Companion",
            hazeState = hazeState,
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Voltar",
                        tint = colors.foreground,
                    )
                }
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun QueueMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.secondary)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.asTabularMono(),
            color = colors.foreground,
        )
    }
}

private data class MonitoredAppEntry(
    val packageName: String,
    val displayName: String,
    val isInstalled: Boolean,
    val isKnownBank: Boolean,
    val iconBitmap: ImageBitmap?,
    val fallbackLogoPath: String?,
)

private fun resolveBankLogoPath(displayName: String): String? {
    val norm = displayName.lowercase().trim()
    return OpenMonetisLogoCatalog.entries.firstOrNull { entry ->
        val entryNorm = entry.label.lowercase()
        norm.contains(entryNorm) || entryNorm.contains(norm)
    }?.path
}

private fun loadMonitoredAppEntries(context: android.content.Context): List<MonitoredAppEntry> {
    val pm = context.packageManager
    val selfPackage = context.packageName
    val knownByPkg = KnownBrazilianBankApps.catalog.associateBy { it.packageName }
    val installedMap = linkedMapOf<String, MonitoredAppEntry>()

    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
    for (info in resolved) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == selfPackage || pkg in installedMap) continue
        val label = runCatching { info.loadLabel(pm).toString().trim() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: knownByPkg[pkg]?.displayName
            ?: pkg
        val bitmap = runCatching {
            info.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
        }.getOrNull()
        val known = knownByPkg[pkg]
        installedMap[pkg] = MonitoredAppEntry(
            packageName = pkg,
            displayName = label,
            isInstalled = true,
            isKnownBank = known != null,
            iconBitmap = bitmap,
            fallbackLogoPath = resolveBankLogoPath(known?.displayName ?: label),
        )
    }

    // Also include known Brazilian banks not installed on this device
    for (bank in KnownBrazilianBankApps.catalog) {
        if (bank.packageName !in installedMap) {
            installedMap[bank.packageName] = MonitoredAppEntry(
                packageName = bank.packageName,
                displayName = bank.displayName,
                isInstalled = false,
                isKnownBank = true,
                iconBitmap = null,
                fallbackLogoPath = resolveBankLogoPath(bank.displayName),
            )
        }
    }

    return installedMap.values.toList()
}
