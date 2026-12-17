package com.openmonetis.android.di

import android.os.Build
import android.util.Log
import com.openmonetis.android.AppRootViewModel
import com.openmonetis.android.BuildConfig
import com.openmonetis.core.data.media.AttachmentMediaPreparer
import com.openmonetis.core.data.preferences.AppPreferencesStore
import com.openmonetis.core.data.preferences.CompanionPreferencesStore
import com.openmonetis.core.data.preferences.ReminderPreferencesStore
import com.openmonetis.core.data.preferences.WidgetSnapshotStore
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.repository.CompanionRepository
import com.openmonetis.core.data.repository.FinancialRepository
import com.openmonetis.core.data.repository.NotesRepository
import com.openmonetis.core.data.repository.OrganizationRepository
import com.openmonetis.core.data.repository.PlanningRepository
import com.openmonetis.core.data.repository.ReportsRepository
import com.openmonetis.core.data.repository.SettingsRepository
import com.openmonetis.core.data.repository.TransactionComposerRepository
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.data.security.TinkEncryptedTokenStore
import com.openmonetis.core.data.security.TokenStore
import com.openmonetis.core.data.security.TokenStoreCloudflareAccessProvider
import com.openmonetis.core.database.OpenMonetisDatabase
import com.openmonetis.core.network.CloudflareAccessCredentialsProvider
import com.openmonetis.core.network.OpenMonetisApiClient
import com.openmonetis.core.network.OpenMonetisHttpClientFactory
import com.openmonetis.feature.auth.connect.ConnectInstanceViewModel
import com.openmonetis.feature.auth.home.ConnectionHomeViewModel
import com.openmonetis.feature.auth.pairing.QrPairingViewModel
import com.openmonetis.feature.auth.signin.SignInViewModel
import com.openmonetis.feature.companion.CompanionSettingsViewModel
import com.openmonetis.feature.home.MainShellViewModel
import com.openmonetis.feature.home.composer.TransactionComposerViewModel
import com.openmonetis.feature.home.notes.NotesViewModel
import com.openmonetis.feature.home.organization.AttachmentsViewModel
import com.openmonetis.feature.home.organization.CategoriesViewModel
import com.openmonetis.feature.home.organization.PeopleViewModel
import com.openmonetis.feature.home.organization.TagsViewModel
import com.openmonetis.feature.home.planning.BudgetsViewModel
import com.openmonetis.feature.home.planning.DebtsViewModel
import com.openmonetis.feature.home.planning.GoalsViewModel
import com.openmonetis.feature.home.reports.CategoryTrendsReportViewModel
import com.openmonetis.feature.home.reports.CommitmentsReportViewModel
import com.openmonetis.feature.home.reports.InstallmentsReportViewModel
import com.openmonetis.feature.home.reports.RecurringTransactionsReportViewModel
import com.openmonetis.feature.home.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

internal val IMAGE_HTTP_CLIENT_QUALIFIER = named("imageHttpClient")

private fun buildUserAgent(): String {
    val model = Build.MODEL.orEmpty().ifBlank { "Android" }
    return "OpenMonetisAndroid/${BuildConfig.VERSION_NAME} ($model; Android ${Build.VERSION.RELEASE})"
}

val appModule = module {
    single<CloudflareAccessCredentialsProvider> {
        TokenStoreCloudflareAccessProvider(
            tokenStore = get(),
            preferencesStore = get(),
        )
    }

    single {
        OpenMonetisApiClient.create(
            userAgent = buildUserAgent(),
            enableSafeLogging = BuildConfig.DEBUG,
            logSink = { message -> Log.d("OpenMonetisHttp", message) },
            cloudflareAccessProvider = get(),
        )
    }

    single(IMAGE_HTTP_CLIENT_QUALIFIER) {
        OpenMonetisHttpClientFactory.createImageClient(
            userAgent = buildUserAgent(),
            cloudflareAccessProvider = get(),
        )
    }

    single { OpenMonetisDatabase.create(androidContext()) }
    single<TokenStore> { TinkEncryptedTokenStore(androidContext()) }
    single { AppPreferencesStore(androidContext()) }
    single { CompanionPreferencesStore(androidContext()) }
    single { ReminderPreferencesStore(androidContext()) }
    single { WidgetSnapshotStore(androidContext()) }
    single { AppLockController() }

    single {
        AuthRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
            appLockController = get(),
        )
    }

    single { AttachmentMediaPreparer(androidContext()) }
    single {
        FinancialRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
            appLockController = get(),
            widgetSnapshotStore = get(),
        )
    }

    single {
        NotesRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
        )
    }

    single {
        OrganizationRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
        )
    }

    single {
        PlanningRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
        )
    }

    single {
        ReportsRepository(
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
        )
    }

    single {
        TransactionComposerRepository(
            context = androidContext(),
            apiClient = get(),
            tokenStore = get(),
            preferencesStore = get(),
            database = get(),
            mediaPreparer = get(),
        )
    }

    single {
        CompanionRepository(
            apiClient = get(),
            tokenStore = get(),
            appPreferencesStore = get(),
            companionPreferencesStore = get(),
            database = get(),
        )
    }

    single {
        SettingsRepository(
            apiClient = get(),
            preferencesStore = get(),
            tokenStore = get(),
        )
    }

    viewModel { AppRootViewModel(authRepository = get(), appLockController = get()) }
    viewModel {
        ConnectInstanceViewModel(
            authRepository = get(),
            allowCleartextDebug = BuildConfig.DEBUG,
        )
    }
    viewModel { SignInViewModel(authRepository = get()) }
    viewModel {
        QrPairingViewModel(
            authRepository = get(),
            allowCleartextDebug = BuildConfig.DEBUG,
        )
    }
    viewModel {
        ConnectionHomeViewModel(
            authRepository = get(),
            appLockController = get(),
        )
    }
    viewModel {
        MainShellViewModel(
            authRepository = get(),
            financialRepository = get(),
            composerRepository = get(),
            companionRepository = get(),
            appLockController = get(),
            reminderPreferencesStore = get(),
            widgetSnapshotStore = get(),
        )
    }
    viewModel {
        NotesViewModel(notesRepository = get())
    }
    viewModel {
        PeopleViewModel(organizationRepository = get(), authRepository = get())
    }
    viewModel {
        CategoriesViewModel(organizationRepository = get())
    }
    viewModel {
        TagsViewModel(organizationRepository = get())
    }
    viewModel {
        AttachmentsViewModel(organizationRepository = get(), authRepository = get())
    }
    viewModel {
        BudgetsViewModel(planningRepository = get())
    }
    viewModel {
        GoalsViewModel(planningRepository = get())
    }
    viewModel {
        DebtsViewModel(planningRepository = get())
    }
    viewModel {
        InstallmentsReportViewModel(reportsRepository = get())
    }
    viewModel {
        RecurringTransactionsReportViewModel(reportsRepository = get())
    }
    viewModel {
        CommitmentsReportViewModel(reportsRepository = get())
    }
    viewModel {
        CategoryTrendsReportViewModel(reportsRepository = get())
    }
    viewModel {
        SettingsViewModel(
            authRepository = get(),
            financialRepository = get(),
            settingsRepository = get(),
            companionRepository = get(),
            appLockController = get(),
            reminderPreferencesStore = get(),
            widgetSnapshotStore = get(),
        )
    }
    viewModel {
        TransactionComposerViewModel(
            composerRepository = get(),
            financialRepository = get(),
            mediaPreparer = get(),
        )
    }
    viewModel {
        CompanionSettingsViewModel(
            context = androidContext(),
            companionRepository = get(),
        )
    }
}
