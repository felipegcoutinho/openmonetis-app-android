package com.openmonetis.android

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.openmonetis.android.di.IMAGE_HTTP_CLIENT_QUALIFIER
import com.openmonetis.android.di.appModule
import com.openmonetis.android.work.DueDateReminderWorker
import com.openmonetis.core.data.repository.AuthRepository
import com.openmonetis.core.data.security.AppLockController
import com.openmonetis.core.data.work.OutboxSyncWorker
import com.openmonetis.feature.companion.CompanionSyncWorker
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class OpenMonetisApplication : Application(), SingletonImageLoader.Factory {

    private val imageHttpClient: HttpClient by inject(IMAGE_HTTP_CLIENT_QUALIFIER)

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { imageHttpClient }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val authRepository: AuthRepository by inject()
    private val appLockController: AppLockController by inject()

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@OpenMonetisApplication)
            modules(appModule)
        }
        OutboxSyncWorker.enqueue(this)
        CompanionSyncWorker.enqueue(this)
        DueDateReminderWorker.schedulePeriodic(this)

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    appScope.launch {
                        val snapshot = authRepository.sessionSnapshot.first()
                        appLockController.onAppForegrounded(
                            lockSettings = snapshot.lockSettings,
                            hasActiveSession = snapshot.isAuthenticated,
                        )
                    }
                }

                override fun onStop(owner: LifecycleOwner) {
                    appLockController.onAppBackgrounded()
                }
            },
        )
    }
}
