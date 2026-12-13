package com.openmonetis.android.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.openmonetis.android.MainActivity
import com.openmonetis.core.data.preferences.ReminderPreferencesStore
import com.openmonetis.core.data.repository.FinancialRepository
import com.openmonetis.core.designsystem.R as DesignSystemR
import com.openmonetis.core.model.DashboardAttentionItem
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.YearMonthPeriod
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class DueDateReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val financialRepository: FinancialRepository by inject()
    private val reminderPreferencesStore: ReminderPreferencesStore by inject()

    override suspend fun doWork(): Result {
        val forceNotify = inputData.getBoolean(KEY_FORCE_NOTIFY, false)
        val settings = reminderPreferencesStore.current()
        val todayIso = LocalDate.now().toString()

        // Refresh dashboard when network is available
        val period = YearMonthPeriod.current().apiValue
        val dashboardResult = financialRepository.refreshDashboard(period)
        financialRepository.fetchInboxPendingCount()

        if (!settings.enabled && !forceNotify) {
            return Result.success()
        }
        if (!forceNotify && settings.lastNotifiedDateIso == todayIso) {
            return Result.success()
        }

        val bundle = dashboardResult.data ?: return Result.success()
        val dueItems = bundle.attention.filter { item ->
            item.kind in setOf("invoice", "bill") &&
                item.daysUntilDue != null &&
                item.daysUntilDue!! <= settings.daysBefore
        }

        if (dueItems.isNotEmpty()) {
            showReminderNotification(dueItems, hideValues = false)
            reminderPreferencesStore.markNotifiedOn(todayIso)
        } else if (forceNotify) {
            showAllClearTestNotification()
        }

        return Result.success()
    }

    private fun showReminderNotification(items: List<DashboardAttentionItem>, hideValues: Boolean) {
        if (!canPostNotifications()) return
        ensureNotificationChannel()

        val hasInvoice = items.any { it.kind == "invoice" }
        val targetTab = if (hasInvoice) "wallet" else "transactions"
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, targetTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (items.size == 1) {
            val single = items.first()
            val label = single.title?.takeIf { it.isNotBlank() }
                ?: if (single.kind == "invoice") "Fatura de cartão" else "Conta a pagar"
            when {
                (single.daysUntilDue ?: 0) < 0 -> "Vencido: $label"
                single.daysUntilDue == 0 -> "Vence hoje: $label"
                single.daysUntilDue == 1 -> "Vence amanhã: $label"
                else -> "Vence em ${single.daysUntilDue} dias: $label"
            }
        } else {
            "${items.size} vencimentos próximos"
        }

        val body = items.take(3).joinToString(" · ") { item ->
            val label = item.title?.takeIf { it.isNotBlank() }
                ?: if (item.kind == "invoice") "Fatura" else "Conta"
            val amountStr = if (!hideValues && item.amount != null) {
                " (${MoneyFormatter.formatBrl(item.amount!!)})"
            } else {
                ""
            }
            "$label$amountStr"
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(DesignSystemR.drawable.ic_stat_openmonetis)
            .setColor(0xFFF4A940.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        postNotification(notification)
    }

    private fun showAllClearTestNotification() {
        if (!canPostNotifications()) return
        ensureNotificationChannel()

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(DesignSystemR.drawable.ic_stat_openmonetis)
            .setColor(0xFFF4A940.toInt())
            .setContentTitle("Tudo em dia")
            .setContentText("Nenhuma conta ou fatura vencendo na janela configurada.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        postNotification(notification)
    }

    private fun postNotification(notification: android.app.Notification) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Lembretes de vencimento",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Avisos locais sobre contas a pagar e faturas próximas do vencimento."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "openmonetis_due_date_reminders_periodic"
        private const val IMMEDIATE_WORK_NAME = "openmonetis_due_date_reminders_now"
        private const val CHANNEL_ID = "openmonetis_due_reminders"
        private const val NOTIFICATION_ID = 4201
        private const val KEY_FORCE_NOTIFY = "force_notify"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DueDateReminderWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun runNow(context: Context, forceNotify: Boolean = true) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<DueDateReminderWorker>()
                .setConstraints(constraints)
                .setInputData(Data.Builder().putBoolean(KEY_FORCE_NOTIFY, forceNotify).build())
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
