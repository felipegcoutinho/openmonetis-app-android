package com.openmonetis.feature.companion

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.openmonetis.core.designsystem.R as DesignSystemR
import com.openmonetis.core.model.MoneyFormatter

object CompanionAccessHelper {

    const val EXTRA_OPEN_TAB = "openmonetis_open_tab"
    const val TAB_INBOX_VALUE = "inbox"
    private const val CHANNEL_ID = "openmonetis_companion_captures"

    fun isNotificationListenerEnabled(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun hasPostNotificationsPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun showCapturedAlert(
        context: Context,
        appName: String?,
        parsedName: String?,
        parsedAmount: Double?,
        notificationId: Int,
    ) {
        if (!hasPostNotificationsPermission(context)) return

        ensureChannel(context)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            putExtra(EXTRA_OPEN_TAB, TAB_INBOX_VALUE)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        } ?: return

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = when {
            parsedAmount != null -> "Nova captura · ${MoneyFormatter.formatBrl(parsedAmount)}"
            else -> "Nova captura na Caixa de entrada"
        }
        val body = listOfNotNull(
            parsedName?.takeIf { it.isNotBlank() },
            appName?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "Toque para revisar no OpenMonetis" }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(DesignSystemR.drawable.ic_stat_openmonetis)
            .setColor(0xFFF4A940.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .build()

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Capturas do Companion",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Avisos rápidos quando uma compra bancária é enviada à Caixa de entrada."
            }
            manager.createNotificationChannel(channel)
        }
    }
}
