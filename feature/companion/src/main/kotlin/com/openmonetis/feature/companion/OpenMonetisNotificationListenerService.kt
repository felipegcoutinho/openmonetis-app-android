package com.openmonetis.feature.companion

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.openmonetis.core.data.repository.CompanionRepository
import com.openmonetis.core.model.BankNotificationParser
import com.openmonetis.core.model.CompanionInboxPayload
import com.openmonetis.core.model.KnownBrazilianBankApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.time.Instant

/**
 * Coupled OpenMonetis Companion listener:
 * - Captures notifications strictly from user-enabled banking apps.
 * - Never logs raw notification text or secrets.
 * - Persists to Room and syncs via WorkManager using the restricted `opm_...` device token.
 */
class OpenMonetisNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val bodyText = bigText?.takeIf { it.isNotEmpty() } ?: normalText.orEmpty()
        if (bodyText.isBlank()) return

        val postedAtMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val koin = GlobalContext.getOrNull() ?: return
        val repository = runCatching { koin.get<CompanionRepository>() }.getOrNull() ?: return

        serviceScope.launch {
            val settings = repository.currentSettings()
            if (!settings.captureEnabled || pkg !in settings.monitoredPackages) return@launch

            val parsed = BankNotificationParser.parse(
                packageName = pkg,
                title = title,
                text = bodyText,
                timestampEpochMs = postedAtMs,
            ) ?: return@launch

            val appName = KnownBrazilianBankApps.displayNameFor(pkg) ?: resolveInstalledAppLabel(pkg)
            val payload = CompanionInboxPayload(
                sourceApp = pkg,
                sourceAppName = appName,
                originalTitle = title?.takeIf { it.isNotBlank() },
                originalText = bodyText.take(2000),
                notificationTimestamp = Instant.ofEpochMilli(postedAtMs).toString(),
                timestampFormatVersion = 2,
                parsedName = parsed.parsedName,
                parsedAmount = parsed.parsedAmount,
                clientId = parsed.clientId,
            )

            val inserted = repository.enqueueCapture(payload)
            if (inserted) {
                CompanionSyncWorker.enqueue(applicationContext)
                if (settings.localAlertEnabled) {
                    CompanionAccessHelper.showCapturedAlert(
                        context = applicationContext,
                        appName = appName,
                        parsedName = parsed.parsedName,
                        parsedAmount = parsed.parsedAmount,
                        notificationId = parsed.clientId.hashCode(),
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolveInstalledAppLabel(packageName: String): String? = runCatching {
        val appInfo = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(appInfo).toString()
    }.getOrNull()
}
